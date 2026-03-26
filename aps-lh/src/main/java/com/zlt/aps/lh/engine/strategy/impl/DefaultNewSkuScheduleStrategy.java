package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.MachineScheduleInfo;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.engine.context.ShiftDefinition;
import com.zlt.aps.lh.engine.context.SkuOnMachineInfo;
import com.zlt.aps.lh.engine.context.SkuScheduleInfo;
import com.zlt.aps.lh.engine.strategy.CapacityCalculateStrategy;
import com.zlt.aps.lh.engine.strategy.InspectionBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.MachineMatchStrategy;
import com.zlt.aps.lh.engine.strategy.MouldChangeBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.NewSkuScheduleStrategy;
import lombok.extern.slf4j.Slf4j;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：DefaultNewSkuScheduleStrategy.java
 * 描 述：默认新增规格排产策略
 *        在续作排产完成后，将有余量但未被分配的SKU按优先级进行排产：
 *        1. 先执行机台匹配（为每个新增SKU找到最优机台）
 *        2. 根据换模/换活字块时间，计算上机时间
 *        3. 根据上机时间确定首班和后续班次的计划量
 *        4. 换模均衡控制（每日/每班换模上限）
 *        5. 首检均衡控制（每班首检上限）
 *        6. 收尾时间在20:00到次日06:00之间的不换模
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class DefaultNewSkuScheduleStrategy implements NewSkuScheduleStrategy {

    private static final SimpleDateFormat DATE_FORMAT = new SimpleDateFormat("yyyy-MM-dd");

    @Override
    public void schedule(LhScheduleContext context,
                         MachineMatchStrategy machineMatchStrategy,
                         MouldChangeBalanceStrategy mouldChangeBalanceStrategy,
                         InspectionBalanceStrategy inspectionBalanceStrategy,
                         CapacityCalculateStrategy capacityCalculateStrategy) {
        if (context == null || context.getShiftConfig() == null) {
            return;
        }

        // 第一步：机台匹配 - 为所有新增SKU找到最优硫化机台
        if (machineMatchStrategy != null) {
            machineMatchStrategy.match(context);
        }

        ScheduleShiftConfig config = context.getShiftConfig();
        List<SkuScheduleInfo> newSkuList = context.getNewSkuList();
        Map<String, MachineScheduleInfo> machineMap = context.getMachineInfoMap();
        List<ShiftDefinition> shifts = config.getShiftDefinitions();

        if (newSkuList == null || newSkuList.isEmpty()) {
            log.info("无新增SKU需要排产");
            return;
        }

        int shiftDuration = config.getShiftDurationSeconds();
        int nonProdTime = config.getNonProductionTimeSeconds();
        double mouldChangeHours = config.getMouldChangeTotalHours();
        double inspectionHours = config.getInspectionTimeHours();
        double preheatingHours = config.getMouldChangePreheatingHours();
        int noChangeStartHour = config.getNoChangeStartHour();
        int noChangeEndHour = config.getNoChangeEndHour();

        int scheduledCount = 0;

        for (SkuScheduleInfo sku : newSkuList) {
            String machineCode = sku.getAssignedMachineCode();
            if (machineCode == null || machineCode.isEmpty()) {
                continue;
            }

            MachineScheduleInfo machine = machineMap.get(machineCode);
            if (machine == null) {
                continue;
            }

            int remainingQty = sku.getSurplusQty() - sku.getAllocatedTotalQty();
            if (remainingQty <= 0) {
                continue;
            }

            // 计算上机时间
            Date baseEndTime = machine.getSpecEndTime();
            if (baseEndTime == null) {
                baseEndTime = (shifts != null && !shifts.isEmpty()) ? shifts.get(0).getStartTime() : new Date();
            }

            // 判断收尾时间是否落在不换模时段（20:00-06:00）
            if (isInNoChangeWindow(baseEndTime, noChangeStartHour, noChangeEndHour)) {
                // 将上机时间推到下一个早班开始
                baseEndTime = getNextMorningShiftStart(baseEndTime, shifts);
                if (baseEndTime == null) {
                    log.warn("物料[{}]收尾时间在不换模时段，且无法推算下一早班时间", sku.getMaterialCode());
                    context.getUnscheduledSkuList().add(sku);
                    continue;
                }
            }

            // 计算真实上机时间 = 前SKU收尾时间 + 换模含预热 + 首检/等待
            Date onMachineTime;
            if (sku.isNeedMouldChange()) {
                onMachineTime = addHours(baseEndTime, mouldChangeHours);
            } else if (sku.isNeedTypeBlockChange()) {
                // 换活字块时间较短，按首检时间计算
                onMachineTime = addHours(baseEndTime, inspectionHours);
            } else {
                onMachineTime = baseEndTime;
            }

            // 确定上机班次
            int startShiftIdx = findShiftForTime(onMachineTime, shifts);
            if (startShiftIdx < 0) {
                log.warn("物料[{}]上机时间[{}]超出排程范围", sku.getMaterialCode(), onMachineTime);
                context.getUnscheduledSkuList().add(sku);
                continue;
            }

            // 换模次数均衡检查
            if (sku.isNeedMouldChange()) {
                ShiftDefinition startShift = shifts.get(startShiftIdx);
                String dateKey = formatDate(startShift.getShiftDate());

                if (!canAddMouldChange(context, config, dateKey, startShift.getShiftType())) {
                    log.warn("物料[{}]因换模次数已达上限，无法安排在{}{}",
                            sku.getMaterialCode(), dateKey, startShift.getShiftName());
                    context.getUnscheduledSkuList().add(sku);
                    continue;
                }

                recordMouldChange(context, dateKey, startShift.getShiftType());
            }

            // 分配各班次计划量
            int mouldQty = Math.max(sku.getMouldQty(), 1);
            int lhTimeSeconds = sku.getLhTimeSeconds();
            int allocatedInThisRound = 0;

            for (int i = startShiftIdx; i < shifts.size() && remainingQty > 0; i++) {
                ShiftDefinition shift = shifts.get(i);
                int shiftQty;

                if (i == startShiftIdx) {
                    // 首班计划量 = floor((班次结束时间 - 上机时间) / 硫化时间) * 模数
                    shiftQty = DefaultCapacityCalculateStrategy.calculateFirstShiftQty(
                            onMachineTime, shift.getEndTime(), lhTimeSeconds, mouldQty);
                } else {
                    // 标准班产
                    shiftQty = DefaultCapacityCalculateStrategy.calculateStandardShiftQty(
                            shiftDuration, nonProdTime, lhTimeSeconds, mouldQty);
                }

                if (shiftQty > remainingQty) {
                    shiftQty = remainingQty;
                }

                if (shiftQty > 0) {
                    sku.getShiftPlanQtyArray()[i] += shiftQty;
                    remainingQty -= shiftQty;
                    allocatedInThisRound += shiftQty;

                    addMachineShiftQty(machine, i, sku.getMaterialCode(), shiftQty);
                }
            }

            sku.setAllocatedTotalQty(sku.getAllocatedTotalQty() + allocatedInThisRound);

            // 构建机台上的SKU信息
            SkuOnMachineInfo onMachine = buildSkuOnMachineInfo(sku, onMachineTime, startShiftIdx, shifts);
            machine.getScheduledSkuList().add(onMachine);

            // 更新机台预计结束时间
            Date specEndTime = calculateSpecEndTime(sku, startShiftIdx, shifts, config);
            machine.setSpecEndTime(specEndTime);
            onMachine.setExpectedEndTime(specEndTime);

            scheduledCount++;
            log.info("新增排产：机台[{}]，物料[{}]，首班次={}，分配量={}，换模={}, 换活字块={}",
                    machineCode, sku.getMaterialCode(),
                    shifts.get(startShiftIdx).getShiftName(),
                    allocatedInThisRound, sku.isNeedMouldChange(), sku.isNeedTypeBlockChange());
        }

        // 第四步：换模均衡
        if (mouldChangeBalanceStrategy != null) {
            mouldChangeBalanceStrategy.balance(context);
        }

        // 第五步：首检均衡
        if (inspectionBalanceStrategy != null) {
            inspectionBalanceStrategy.balance(context);
        }

        log.info("新增规格排产完成，共排产{}个SKU", scheduledCount);
    }

    /**
     * 判断时间是否落在不换模时段（如20:00-06:00）
     */
    private boolean isInNoChangeWindow(Date time, int noChangeStartHour, int noChangeEndHour) {
        if (time == null) {
            return false;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(time);
        int hour = cal.get(Calendar.HOUR_OF_DAY);

        if (noChangeStartHour > noChangeEndHour) {
            // 跨天：如20:00-06:00
            return hour >= noChangeStartHour || hour < noChangeEndHour;
        } else {
            return hour >= noChangeStartHour && hour < noChangeEndHour;
        }
    }

    /**
     * 获取下一个早班的开始时间
     */
    private Date getNextMorningShiftStart(Date currentTime, List<ShiftDefinition> shifts) {
        for (ShiftDefinition shift : shifts) {
            if (shift.isMorningShift() && shift.getStartTime().after(currentTime)) {
                return shift.getStartTime();
            }
        }
        return null;
    }

    /**
     * 在指定时间上增加小时数
     */
    private Date addHours(Date time, double hours) {
        Calendar cal = Calendar.getInstance();
        cal.setTime(time);
        cal.add(Calendar.MINUTE, (int) (hours * 60));
        return cal.getTime();
    }

    /**
     * 查找时间点所属的班次索引
     */
    private int findShiftForTime(Date time, List<ShiftDefinition> shifts) {
        if (time == null || shifts == null) {
            return -1;
        }
        for (int i = 0; i < shifts.size(); i++) {
            ShiftDefinition shift = shifts.get(i);
            if (shift.contains(time)) {
                return i;
            }
            // 若上机时间刚好等于班次结束时间，归入下一班次
            if (time.equals(shift.getEndTime()) && i + 1 < shifts.size()) {
                return i + 1;
            }
        }
        // 若超出所有班次，返回-1
        return -1;
    }

    /**
     * 判断是否可以新增换模（检查每日/每班上限）
     * 夜班默认不允许换模（nightMouldChangeLimit=0）
     */
    private boolean canAddMouldChange(LhScheduleContext context, ScheduleShiftConfig config,
                                      String dateKey, String shiftType) {
        Map<String, Integer> dailyMap = context.getDailyMouldChangeCountMap();
        Map<String, int[]> shiftMap = context.getDailyShiftMouldChangeMap();

        int dailyCount = dailyMap.getOrDefault(dateKey, 0);
        int dailyLimit = config.getDailyMouldChangeLimit();

        if (dailyCount >= dailyLimit) {
            return false;
        }

        // 数组结构：[早班次数, 中班次数, 夜班次数]
        int[] shiftCounts = shiftMap.getOrDefault(dateKey, new int[]{0, 0, 0});
        if (ShiftDefinition.TYPE_MORNING.equals(shiftType)) {
            return shiftCounts[0] < config.getMorningMouldChangeLimit();
        } else if (ShiftDefinition.TYPE_AFTERNOON.equals(shiftType)) {
            return shiftCounts[1] < config.getAfternoonMouldChangeLimit();
        } else if (ShiftDefinition.TYPE_NIGHT.equals(shiftType)) {
            return config.getNightMouldChangeLimit() > 0
                    && shiftCounts[2] < config.getNightMouldChangeLimit();
        }

        return false;
    }

    /**
     * 记录换模次数（早/中/夜班分别计数）
     */
    private void recordMouldChange(LhScheduleContext context, String dateKey, String shiftType) {
        Map<String, Integer> dailyMap = context.getDailyMouldChangeCountMap();
        Map<String, int[]> shiftMap = context.getDailyShiftMouldChangeMap();

        dailyMap.put(dateKey, dailyMap.getOrDefault(dateKey, 0) + 1);

        // 数组结构：[早班次数, 中班次数, 夜班次数]
        int[] shiftCounts = shiftMap.getOrDefault(dateKey, new int[]{0, 0, 0});
        if (ShiftDefinition.TYPE_MORNING.equals(shiftType)) {
            shiftCounts[0]++;
        } else if (ShiftDefinition.TYPE_AFTERNOON.equals(shiftType)) {
            shiftCounts[1]++;
        } else if (ShiftDefinition.TYPE_NIGHT.equals(shiftType)) {
            shiftCounts[2]++;
        }
        shiftMap.put(dateKey, shiftCounts);
    }

    /**
     * 向机台的班次分配中增加SKU和计划量
     */
    private void addMachineShiftQty(MachineScheduleInfo machine, int shiftIndex,
                                    String materialCode, int qty) {
        List<String> skuList = machine.getShiftSkuMap().get(shiftIndex);
        if (skuList == null) {
            skuList = new ArrayList<>();
            machine.getShiftSkuMap().put(shiftIndex, skuList);
        }
        if (!skuList.contains(materialCode)) {
            skuList.add(materialCode);
        }
        Integer existQty = machine.getShiftPlanQtyMap().getOrDefault(shiftIndex, 0);
        machine.getShiftPlanQtyMap().put(shiftIndex, existQty + qty);
    }

    /**
     * 构建SkuOnMachineInfo
     */
    private SkuOnMachineInfo buildSkuOnMachineInfo(SkuScheduleInfo sku, Date onMachineTime,
                                                   int startShiftIdx, List<ShiftDefinition> shifts) {
        SkuOnMachineInfo info = new SkuOnMachineInfo();
        info.setMaterialCode(sku.getMaterialCode());
        info.setMaterialDesc(sku.getMaterialDesc());
        info.setSpecCode(sku.getSpecCode());
        info.setScheduleType("02");
        info.setEnd(false);
        info.setMouldChange(sku.isNeedMouldChange());
        info.setTypeBlockChange(sku.isNeedTypeBlockChange());
        info.setOnMachineTime(onMachineTime);
        info.setStartShiftIndex(startShiftIdx);
        info.setMouldQty(sku.getMouldQty());
        info.setTotalPlanQty(sku.getAllocatedTotalQty());
        info.setShiftPlanQtyArray(sku.getShiftPlanQtyArray().clone());

        // 确定结束班次
        int endIdx = startShiftIdx;
        for (int i = sku.getShiftPlanQtyArray().length - 1; i >= 0; i--) {
            if (sku.getShiftPlanQtyArray()[i] > 0) {
                endIdx = i;
                break;
            }
        }
        info.setEndShiftIndex(endIdx);

        return info;
    }

    /**
     * 计算SKU的预计结束时间
     */
    private Date calculateSpecEndTime(SkuScheduleInfo sku, int startShiftIdx,
                                      List<ShiftDefinition> shifts, ScheduleShiftConfig config) {
        int[] shiftQtyArr = sku.getShiftPlanQtyArray();
        int mouldQty = Math.max(sku.getMouldQty(), 1);
        int lhTime = sku.getLhTimeSeconds();

        if (lhTime <= 0) {
            return null;
        }

        int lastShiftIdx = -1;
        for (int i = shiftQtyArr.length - 1; i >= 0; i--) {
            if (shiftQtyArr[i] > 0) {
                lastShiftIdx = i;
                break;
            }
        }

        if (lastShiftIdx < 0 || lastShiftIdx >= shifts.size()) {
            return null;
        }

        ShiftDefinition lastShift = shifts.get(lastShiftIdx);
        int singleMouldQty = (int) Math.ceil((double) shiftQtyArr[lastShiftIdx] / mouldQty);
        long productionSeconds = (long) singleMouldQty * lhTime;

        Calendar cal = Calendar.getInstance();
        cal.setTime(lastShift.getStartTime());
        cal.add(Calendar.SECOND, (int) productionSeconds);
        return cal.getTime();
    }

    /**
     * 格式化日期为yyyy-MM-dd字符串
     */
    private String formatDate(Date date) {
        if (date == null) {
            return "";
        }
        synchronized (DATE_FORMAT) {
            return DATE_FORMAT.format(date);
        }
    }
}
