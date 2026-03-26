package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.MachineScheduleInfo;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.engine.context.ShiftDefinition;
import com.zlt.aps.lh.engine.context.SkuOnMachineInfo;
import com.zlt.aps.lh.engine.strategy.MouldChangeBalanceStrategy;
import lombok.extern.slf4j.Slf4j;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：DefaultMouldChangeBalanceStrategy.java
 * 描 述：默认换模均衡策略
 *        确保每日/每班的换模次数不超过上限约束：
 *        - 每日换模上限（默认15台，不含干冰清洗）
 *        - 早班最多8台，中班最多7台
 *        - 夜班不允许换模（20:00 - 次日6:00不换模）
 *        - 早班/中班换模次数要均衡
 *        超出上限的换模计划将被延后至有余量的班次
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class DefaultMouldChangeBalanceStrategy implements MouldChangeBalanceStrategy {

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd");

    @Override
    public void balance(LhScheduleContext context) {
        if (context == null || context.getShiftConfig() == null) {
            return;
        }

        ScheduleShiftConfig config = context.getShiftConfig();
        Map<String, MachineScheduleInfo> machineMap = context.getMachineInfoMap();
        List<ShiftDefinition> shifts = config.getShiftDefinitions();

        if (machineMap == null || machineMap.isEmpty()) {
            return;
        }

        int dailyLimit = config.getDailyMouldChangeLimit();
        int morningLimit = config.getMorningMouldChangeLimit();
        int afternoonLimit = config.getAfternoonMouldChangeLimit();

        // 统计各日期各班次的实际换模次数
        Map<String, Integer> dailyCountMap = new HashMap<>();
        Map<String, int[]> shiftCountMap = new HashMap<>();

        // 收集所有需要换模的SKU-机台记录
        List<MouldChangeRecord> changeRecords = new ArrayList<>();

        for (MachineScheduleInfo machine : machineMap.values()) {
            for (SkuOnMachineInfo skuOnMachine : machine.getScheduledSkuList()) {
                if (!skuOnMachine.isMouldChange()) {
                    continue;
                }
                int startIdx = skuOnMachine.getStartShiftIndex();
                if (startIdx < 0 || startIdx >= shifts.size()) {
                    continue;
                }

                ShiftDefinition shift = shifts.get(startIdx);
                String dateKey = formatDate(shift.getShiftDate());

                MouldChangeRecord record = new MouldChangeRecord();
                record.machineCode = machine.getMachineCode();
                record.skuOnMachine = skuOnMachine;
                record.shiftIndex = startIdx;
                record.shiftType = shift.getShiftType();
                record.dateKey = dateKey;
                record.onMachineTime = skuOnMachine.getOnMachineTime();
                changeRecords.add(record);
            }
        }

        // 按上机时间排序（早的优先保留）
        changeRecords.sort((a, b) -> {
            if (a.onMachineTime == null && b.onMachineTime == null) {
                return 0;
            }
            if (a.onMachineTime == null) {
                return 1;
            }
            if (b.onMachineTime == null) {
                return -1;
            }
            return a.onMachineTime.compareTo(b.onMachineTime);
        });

        // 逐条检查是否超限，超限的标记需要延后
        List<MouldChangeRecord> overflowRecords = new ArrayList<>();

        for (MouldChangeRecord record : changeRecords) {
            int dailyCount = dailyCountMap.getOrDefault(record.dateKey, 0);
            int[] shiftCounts = shiftCountMap.getOrDefault(record.dateKey, new int[]{0, 0});

            boolean overDaily = dailyCount >= dailyLimit;
            boolean overShift = false;

            if (ShiftDefinition.TYPE_MORNING.equals(record.shiftType)) {
                overShift = shiftCounts[0] >= morningLimit;
            } else if (ShiftDefinition.TYPE_AFTERNOON.equals(record.shiftType)) {
                overShift = shiftCounts[1] >= afternoonLimit;
            } else if (ShiftDefinition.TYPE_NIGHT.equals(record.shiftType)) {
                // 夜班不允许换模
                overShift = true;
            }

            if (overDaily || overShift) {
                overflowRecords.add(record);
                log.info("换模均衡：机台[{}]在{}班次{}超限，需延后",
                        record.machineCode, record.dateKey, record.shiftType);
            } else {
                // 正常计入
                dailyCountMap.put(record.dateKey, dailyCount + 1);
                if (ShiftDefinition.TYPE_MORNING.equals(record.shiftType)) {
                    shiftCounts[0]++;
                } else if (ShiftDefinition.TYPE_AFTERNOON.equals(record.shiftType)) {
                    shiftCounts[1]++;
                }
                shiftCountMap.put(record.dateKey, shiftCounts);
            }
        }

        // 尝试将超限的换模计划延后到有余量的班次
        for (MouldChangeRecord overflow : overflowRecords) {
            boolean rescheduled = false;
            for (int i = overflow.shiftIndex + 1; i < shifts.size(); i++) {
                ShiftDefinition targetShift = shifts.get(i);
                if (targetShift.isNightShift()) {
                    continue;
                }

                String targetDateKey = formatDate(targetShift.getShiftDate());
                int targetDailyCount = dailyCountMap.getOrDefault(targetDateKey, 0);
                if (targetDailyCount >= dailyLimit) {
                    continue;
                }

                int[] targetShiftCounts = shiftCountMap.getOrDefault(targetDateKey, new int[]{0, 0});
                boolean targetOverShift = false;
                if (targetShift.isMorningShift()) {
                    targetOverShift = targetShiftCounts[0] >= morningLimit;
                } else if (targetShift.isAfternoonShift()) {
                    targetOverShift = targetShiftCounts[1] >= afternoonLimit;
                }

                if (targetOverShift) {
                    continue;
                }

                // 延后到此班次
                overflow.skuOnMachine.setStartShiftIndex(i);
                overflow.skuOnMachine.setOnMachineTime(targetShift.getStartTime());

                dailyCountMap.put(targetDateKey, targetDailyCount + 1);
                if (targetShift.isMorningShift()) {
                    targetShiftCounts[0]++;
                } else if (targetShift.isAfternoonShift()) {
                    targetShiftCounts[1]++;
                }
                shiftCountMap.put(targetDateKey, targetShiftCounts);

                rescheduled = true;
                log.info("换模均衡：机台[{}]换模延后至{}{}",
                        overflow.machineCode, targetDateKey, targetShift.getShiftName());
                break;
            }

            if (!rescheduled) {
                log.warn("换模均衡：机台[{}]无法安排换模（所有班次均已满）", overflow.machineCode);
            }
        }

        // 更新上下文中的换模统计
        context.setDailyMouldChangeCountMap(dailyCountMap);
        context.setDailyShiftMouldChangeMap(shiftCountMap);

        log.info("换模均衡完成，总换模记录{}条，超限延后{}条",
                changeRecords.size(), overflowRecords.size());
    }

    private String formatDate(Date date) {
        if (date == null) {
            return "";
        }
        synchronized (DATE_FORMAT) {
            return DATE_FORMAT.format(date);
        }
    }

    /**
     * 换模记录内部类
     */
    private static class MouldChangeRecord {
        String machineCode;
        SkuOnMachineInfo skuOnMachine;
        int shiftIndex;
        String shiftType;
        String dateKey;
        Date onMachineTime;
    }
}
