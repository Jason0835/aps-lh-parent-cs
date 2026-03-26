package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.MachineScheduleInfo;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.engine.context.ShiftDefinition;
import com.zlt.aps.lh.engine.context.SkuOnMachineInfo;
import com.zlt.aps.lh.engine.strategy.InspectionBalanceStrategy;
import lombok.extern.slf4j.Slf4j;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：DefaultInspectionBalanceStrategy.java
 * 描 述：默认首检均衡策略
 *        在换模排产完成后，对首检进行均衡控制：
 *        - 每个班次的首检不超过配置上限（默认5台）
 *        - 将换模后的首检分散到早班和中班
 *        - 20:00之后不允许换模，因此也不会有首检
 *        - 模具下机的情况（换模、喷砂清洗、机台保养、机台维修）需要首检
 *        - 干冰清洗不需要首检
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class DefaultInspectionBalanceStrategy implements InspectionBalanceStrategy {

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

        int inspectionLimitPerShift = config.getShiftInspectionLimit();

        // 统计各班次的首检次数
        // key格式："dateKey_shiftType"，如 "2026-03-26_MORNING"
        Map<String, Integer> shiftInspectionCountMap = new HashMap<>();

        // 收集需要首检的记录
        List<InspectionRecord> inspectionRecords = new ArrayList<>();

        for (MachineScheduleInfo machine : machineMap.values()) {
            for (SkuOnMachineInfo skuOnMachine : machine.getScheduledSkuList()) {
                // 需要首检的条件：换模（不含干冰清洗）
                if (!needsInspection(skuOnMachine, machine)) {
                    continue;
                }

                int startIdx = skuOnMachine.getStartShiftIndex();
                if (startIdx < 0 || startIdx >= shifts.size()) {
                    continue;
                }

                ShiftDefinition shift = shifts.get(startIdx);
                String dateKey = formatDate(shift.getShiftDate());
                String shiftKey = dateKey + "_" + shift.getShiftType();

                InspectionRecord record = new InspectionRecord();
                record.machineCode = machine.getMachineCode();
                record.skuOnMachine = skuOnMachine;
                record.shiftIndex = startIdx;
                record.shiftKey = shiftKey;
                record.dateKey = dateKey;
                record.shiftType = shift.getShiftType();
                record.onMachineTime = skuOnMachine.getOnMachineTime();
                inspectionRecords.add(record);
            }
        }

        // 按上机时间排序（早的优先）
        inspectionRecords.sort((a, b) -> {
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

        // 逐条检查首检上限
        List<InspectionRecord> overflowRecords = new ArrayList<>();

        for (InspectionRecord record : inspectionRecords) {
            int currentCount = shiftInspectionCountMap.getOrDefault(record.shiftKey, 0);

            if (currentCount >= inspectionLimitPerShift) {
                overflowRecords.add(record);
                log.info("首检均衡：机台[{}]在{}班次首检已达上限{}，需调整",
                        record.machineCode, record.shiftKey, inspectionLimitPerShift);
            } else {
                shiftInspectionCountMap.put(record.shiftKey, currentCount + 1);
            }
        }

        // 尝试将超限的首检延后到有余量的班次（早班或中班）
        for (InspectionRecord overflow : overflowRecords) {
            boolean rescheduled = false;
            for (int i = overflow.shiftIndex + 1; i < shifts.size(); i++) {
                ShiftDefinition targetShift = shifts.get(i);
                // 首检只能安排在早班或中班
                if (targetShift.isNightShift()) {
                    continue;
                }

                String targetDateKey = formatDate(targetShift.getShiftDate());
                String targetShiftKey = targetDateKey + "_" + targetShift.getShiftType();

                int targetCount = shiftInspectionCountMap.getOrDefault(targetShiftKey, 0);
                if (targetCount >= inspectionLimitPerShift) {
                    continue;
                }

                // 延后首检到此班次（同时需要调整上机时间）
                overflow.skuOnMachine.setStartShiftIndex(i);
                overflow.skuOnMachine.setOnMachineTime(targetShift.getStartTime());
                shiftInspectionCountMap.put(targetShiftKey, targetCount + 1);

                rescheduled = true;
                log.info("首检均衡：机台[{}]首检延后至{}{}",
                        overflow.machineCode, targetDateKey, targetShift.getShiftName());
                break;
            }

            if (!rescheduled) {
                log.warn("首检均衡：机台[{}]无法安排首检（所有班次首检均已满）", overflow.machineCode);
            }
        }

        log.info("首检均衡完成，总首检记录{}条，超限调整{}条",
                inspectionRecords.size(), overflowRecords.size());
    }

    /**
     * 判断是否需要首检
     * 模具下机的情况需要首检：换模、喷砂清洗、机台保养、机台维修
     * 干冰清洗不需要首检
     */
    private boolean needsInspection(SkuOnMachineInfo skuOnMachine, MachineScheduleInfo machine) {
        // 换模 → 需要首检
        if (skuOnMachine.isMouldChange()) {
            return true;
        }
        // 机台有保养计划且该SKU是保养后的首个 → 需要首检
        if (machine.isHasMaintenancePlan()) {
            return true;
        }
        // 机台有维修计划 → 需要首检
        if (machine.isHasRepairPlan()) {
            return true;
        }
        // 喷砂清洗 → 需要首检
        if (machine.isHasSandBlastCleanPlan()) {
            return true;
        }
        return false;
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
     * 首检记录内部类
     */
    private static class InspectionRecord {
        String machineCode;
        SkuOnMachineInfo skuOnMachine;
        int shiftIndex;
        String shiftKey;
        String dateKey;
        String shiftType;
        Date onMachineTime;
    }
}
