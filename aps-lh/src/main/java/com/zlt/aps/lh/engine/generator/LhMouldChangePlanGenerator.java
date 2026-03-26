package com.zlt.aps.lh.engine.generator;

import com.zlt.aps.lh.api.domain.entity.LhMouldChangePlan;
import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.MachineScheduleInfo;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.engine.context.ShiftDefinition;
import com.zlt.aps.lh.engine.context.SkuOnMachineInfo;
import com.zlt.aps.lh.engine.context.SkuScheduleInfo;
import lombok.extern.slf4j.Slf4j;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhMouldChangePlanGenerator.java
 * 描 述：模具交替计划生成器
 *        根据排程上下文中的换模/换活字块信息，生成模具交替计划（LhMouldChangePlan）：
 *        1. 收集所有需要换模/换活字块的机台与前后SKU（S4.12.1）
 *        2. 收集需要喷砂清洗的机台（S4.12.2，干冰清洗不纳入）
 *        3. 按后规格可上机时间升序排序（S4.12.3）
 *        4. 若与维保/维修重叠，按维保/维修结束时间作为交替开始时间
 *        5. 推算模具交替时间及落地班次（S4.12.4）
 *        6. 均衡早班/中班换模次数及总次数控制（S4.12.5）
 *        7. 生成最终模具交替计划（S4.12.6）
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class LhMouldChangePlanGenerator {

    private static final SimpleDateFormat ORDER_DATE_FORMAT = new SimpleDateFormat("yyyyMMdd");

    /** 交替类型常量 */
    private static final String CHANGE_TYPE_MOULD = "01";
    private static final String CHANGE_TYPE_TYPE_BLOCK = "02";
    private static final String CHANGE_TYPE_SANDBLAST = "03";

    /**
     * 生成模具交替计划
     *
     * @param context 排程上下文
     * @return 模具交替计划列表
     */
    public List<LhMouldChangePlan> generate(LhScheduleContext context) {
        List<LhMouldChangePlan> plans = new ArrayList<>();

        if (context == null || context.getMachineInfoMap() == null) {
            return plans;
        }

        ScheduleShiftConfig config = context.getShiftConfig();
        Map<String, MachineScheduleInfo> machineMap = context.getMachineInfoMap();
        Map<String, SkuScheduleInfo> skuMap = context.getSkuInfoMap();
        List<ShiftDefinition> shifts = (config != null) ? config.getShiftDefinitions() : new ArrayList<>();

        String batchNo = context.getBatchNo();
        String factoryCode = context.getFactoryCode();
        Date scheduleDate = context.getScheduleDate();

        int dailyLimit = (config != null) ? config.getDailyMouldChangeLimit() : 15;
        int morningLimit = (config != null) ? config.getMorningMouldChangeLimit() : 8;
        int afternoonLimit = (config != null) ? config.getAfternoonMouldChangeLimit() : 7;

        // S4.12.1 & S4.12.2：收集所有需要交替的记录
        List<ChangeCandidate> candidates = collectChangeCandidates(machineMap, skuMap, shifts);

        // S4.12.3：按后规格可上机时间升序排序
        candidates.sort(Comparator.comparing(c -> c.changeStartTime != null ? c.changeStartTime : new Date(Long.MAX_VALUE)));

        // S4.12.4 & S4.12.5：推算落地班次并均衡控制
        Map<String, Integer> dailyCountMap = new HashMap<>();
        Map<String, int[]> shiftCountMap = new HashMap<>();

        AtomicInteger orderSeq = new AtomicInteger(1);
        String dateStr = formatOrderDate(scheduleDate);
        int planOrder = 1;

        for (ChangeCandidate candidate : candidates) {
            // 确定交替开始时间（考虑维保/维修重叠）
            Date effectiveStartTime = resolveEffectiveStartTime(candidate, shifts, config);

            // 判断落地班次
            ShiftDefinition landingShift = findLandingShift(effectiveStartTime, shifts);
            if (landingShift == null) {
                log.warn("机台[{}]交替开始时间[{}]无法匹配到有效班次", candidate.machineCode, effectiveStartTime);
                continue;
            }

            // 夜班不允许换模 → 推到下一个早班
            if (landingShift.isNightShift()) {
                landingShift = findNextDayShift(landingShift, shifts);
                if (landingShift == null) {
                    continue;
                }
                effectiveStartTime = landingShift.getStartTime();
            }

            // S4.12.5：均衡控制
            String landingDateKey = formatPlanDate(landingShift.getShiftDate());
            int dailyCount = dailyCountMap.getOrDefault(landingDateKey, 0);
            int[] shiftCounts = shiftCountMap.getOrDefault(landingDateKey, new int[]{0, 0});

            boolean overLimit = (dailyCount >= dailyLimit);
            if (!overLimit && landingShift.isMorningShift()) {
                overLimit = (shiftCounts[0] >= morningLimit);
            } else if (!overLimit && landingShift.isAfternoonShift()) {
                overLimit = (shiftCounts[1] >= afternoonLimit);
            }

            if (overLimit) {
                // 尝试推到下一个有余量的班次
                ShiftDefinition alternative = findAvailableShift(landingShift, shifts,
                        dailyCountMap, shiftCountMap, dailyLimit, morningLimit, afternoonLimit);
                if (alternative != null) {
                    landingShift = alternative;
                    landingDateKey = formatPlanDate(landingShift.getShiftDate());
                    effectiveStartTime = landingShift.getStartTime();
                    dailyCount = dailyCountMap.getOrDefault(landingDateKey, 0);
                    shiftCounts = shiftCountMap.getOrDefault(landingDateKey, new int[]{0, 0});
                } else {
                    log.warn("机台[{}]模具交替无可用班次", candidate.machineCode);
                    continue;
                }
            }

            // 计入统计
            dailyCountMap.put(landingDateKey, dailyCount + 1);
            if (landingShift.isMorningShift()) {
                shiftCounts[0]++;
            } else if (landingShift.isAfternoonShift()) {
                shiftCounts[1]++;
            }
            shiftCountMap.put(landingDateKey, shiftCounts);

            // S4.12.6：生成计划记录
            LhMouldChangePlan plan = new LhMouldChangePlan();
            plan.setFactoryCode(factoryCode);
            plan.setLhResultBatchNo(batchNo);
            plan.setOrderNo(generateChangeOrderNo(dateStr, orderSeq.getAndIncrement()));
            plan.setPlanDate(landingShift.getShiftDate());
            plan.setScheduleDate(scheduleDate);
            plan.setPlanOrder(planOrder++);
            plan.setLhMachineCode(candidate.machineCode);
            plan.setLhMachineName(candidate.machineName);
            plan.setBeforeMaterialCode(candidate.beforeMaterialCode);
            plan.setBeforeMaterialDesc(candidate.beforeMaterialDesc);
            plan.setAfterMaterialCode(candidate.afterMaterialCode);
            plan.setAfterMaterialDesc(candidate.afterMaterialDesc);
            plan.setChangeMouldType(candidate.changeType);
            plan.setChangeTime(effectiveStartTime);
            plan.setMouldCode(candidate.mouldCode);
            plan.setLeftRightMould(candidate.leftRightMould);
            plan.setIsRelease("0");
            plan.setMouldStatus("0");
            plan.setIsDelete(0);

            plans.add(plan);
        }

        log.info("模具交替计划生成完成，共生成{}条记录", plans.size());
        return plans;
    }

    /**
     * 收集所有需要模具交替的候选记录
     */
    private List<ChangeCandidate> collectChangeCandidates(Map<String, MachineScheduleInfo> machineMap,
                                                          Map<String, SkuScheduleInfo> skuMap,
                                                          List<ShiftDefinition> shifts) {
        List<ChangeCandidate> candidates = new ArrayList<>();

        for (MachineScheduleInfo machine : machineMap.values()) {
            List<SkuOnMachineInfo> skuList = machine.getScheduledSkuList();
            if (skuList == null || skuList.size() < 2) {
                // 只有0或1个SKU在机台上，不需要交替
                // 但仍需检查第1个SKU是否需要换模（相对于当前在产）
                if (skuList != null && skuList.size() == 1) {
                    SkuOnMachineInfo skuOn = skuList.get(0);
                    if (skuOn.isMouldChange() || skuOn.isTypeBlockChange()) {
                        ChangeCandidate c = buildCandidate(machine, null, skuOn, skuMap);
                        candidates.add(c);
                    }
                }
                continue;
            }

            // 相邻SKU之间的交替
            for (int i = 0; i < skuList.size() - 1; i++) {
                SkuOnMachineInfo current = skuList.get(i);
                SkuOnMachineInfo next = skuList.get(i + 1);

                if (next.isMouldChange() || next.isTypeBlockChange()) {
                    ChangeCandidate c = buildCandidate(machine, current, next, skuMap);
                    candidates.add(c);
                }
            }

            // 首个SKU如果也需要换模（相对于当前在产物料）
            SkuOnMachineInfo first = skuList.get(0);
            if (first.isMouldChange() || first.isTypeBlockChange()) {
                boolean alreadyAdded = false;
                for (ChangeCandidate existing : candidates) {
                    if (existing.machineCode.equals(machine.getMachineCode())
                            && existing.afterMaterialCode != null
                            && existing.afterMaterialCode.equals(first.getMaterialCode())) {
                        alreadyAdded = true;
                        break;
                    }
                }
                if (!alreadyAdded) {
                    ChangeCandidate c = buildCandidate(machine, null, first, skuMap);
                    candidates.add(c);
                }
            }

            // 喷砂清洗（干冰清洗不纳入）
            if (machine.isHasSandBlastCleanPlan()) {
                ChangeCandidate sandblast = new ChangeCandidate();
                sandblast.machineCode = machine.getMachineCode();
                sandblast.machineName = machine.getMachineName();
                sandblast.beforeMaterialCode = machine.getCurrentMaterialCode();
                sandblast.beforeMaterialDesc = machine.getCurrentMaterialDesc();
                sandblast.afterMaterialCode = machine.getCurrentMaterialCode();
                sandblast.afterMaterialDesc = machine.getCurrentMaterialDesc();
                sandblast.changeType = CHANGE_TYPE_SANDBLAST;
                sandblast.changeStartTime = machine.getSandBlastCleanTime();
                sandblast.hasMaintenanceOverlap = machine.isHasMaintenancePlan();
                sandblast.hasRepairOverlap = machine.isHasRepairPlan();
                sandblast.maintenanceEndTime = machine.getMaintenanceEndTime();
                sandblast.repairEndTime = machine.getRepairEndTime();
                candidates.add(sandblast);
            }
        }

        return candidates;
    }

    /**
     * 构建交替候选记录
     */
    private ChangeCandidate buildCandidate(MachineScheduleInfo machine,
                                           SkuOnMachineInfo beforeSku,
                                           SkuOnMachineInfo afterSku,
                                           Map<String, SkuScheduleInfo> skuMap) {
        ChangeCandidate c = new ChangeCandidate();
        c.machineCode = machine.getMachineCode();
        c.machineName = machine.getMachineName();

        if (beforeSku != null) {
            c.beforeMaterialCode = beforeSku.getMaterialCode();
            c.beforeMaterialDesc = beforeSku.getMaterialDesc();
            c.changeStartTime = beforeSku.getExpectedEndTime();
        } else {
            c.beforeMaterialCode = machine.getCurrentMaterialCode();
            c.beforeMaterialDesc = machine.getCurrentMaterialDesc();
            c.changeStartTime = machine.getSpecEndTime();
        }

        c.afterMaterialCode = afterSku.getMaterialCode();
        c.afterMaterialDesc = afterSku.getMaterialDesc();
        c.mouldCode = afterSku.getMouldCode();
        c.leftRightMould = afterSku.getLeftRightMould();

        if (afterSku.isMouldChange()) {
            c.changeType = CHANGE_TYPE_MOULD;
        } else if (afterSku.isTypeBlockChange()) {
            c.changeType = CHANGE_TYPE_TYPE_BLOCK;
        }

        c.hasMaintenanceOverlap = machine.isHasMaintenancePlan();
        c.hasRepairOverlap = machine.isHasRepairPlan();
        c.maintenanceEndTime = machine.getMaintenanceEndTime();
        c.repairEndTime = machine.getRepairEndTime();

        return c;
    }

    /**
     * 确定有效的交替开始时间（考虑维保/维修重叠）
     * 若与维保/维修重叠，取维保/维修结束时间作为交替开始时间
     */
    private Date resolveEffectiveStartTime(ChangeCandidate candidate,
                                           List<ShiftDefinition> shifts,
                                           ScheduleShiftConfig config) {
        Date startTime = candidate.changeStartTime;

        // 与维保重叠
        if (candidate.hasMaintenanceOverlap && candidate.maintenanceEndTime != null) {
            if (startTime == null || candidate.maintenanceEndTime.after(startTime)) {
                startTime = candidate.maintenanceEndTime;
            }
        }
        // 与维修重叠
        if (candidate.hasRepairOverlap && candidate.repairEndTime != null) {
            if (startTime == null || candidate.repairEndTime.after(startTime)) {
                startTime = candidate.repairEndTime;
            }
        }

        if (startTime == null && !shifts.isEmpty()) {
            startTime = shifts.get(0).getStartTime();
        }

        // 若收尾时间落在20:00之后（不换模时段），推到次日早班6:00
        if (startTime != null && config != null) {
            Calendar cal = Calendar.getInstance();
            cal.setTime(startTime);
            int hour = cal.get(Calendar.HOUR_OF_DAY);
            if (hour >= config.getNoChangeStartHour() || hour < config.getNoChangeEndHour()) {
                for (ShiftDefinition shift : shifts) {
                    if (shift.isMorningShift() && shift.getStartTime().after(startTime)) {
                        startTime = shift.getStartTime();
                        break;
                    }
                }
            }
        }

        return startTime;
    }

    /**
     * 根据时间点查找所属班次
     */
    private ShiftDefinition findLandingShift(Date time, List<ShiftDefinition> shifts) {
        if (time == null) {
            return null;
        }
        for (ShiftDefinition shift : shifts) {
            if (shift.contains(time)) {
                return shift;
            }
        }
        return null;
    }

    /**
     * 从指定班次开始，寻找下一个早班或中班
     */
    private ShiftDefinition findNextDayShift(ShiftDefinition current, List<ShiftDefinition> shifts) {
        boolean found = false;
        for (ShiftDefinition shift : shifts) {
            if (found && !shift.isNightShift()) {
                return shift;
            }
            if (shift.getShiftIndex() == current.getShiftIndex()) {
                found = true;
            }
        }
        return null;
    }

    /**
     * 查找有余量的班次
     */
    private ShiftDefinition findAvailableShift(ShiftDefinition currentShift, List<ShiftDefinition> shifts,
                                               Map<String, Integer> dailyMap, Map<String, int[]> shiftMap,
                                               int dailyLimit, int morningLimit, int afternoonLimit) {
        boolean passed = false;
        for (ShiftDefinition shift : shifts) {
            if (shift.getShiftIndex() == currentShift.getShiftIndex()) {
                passed = true;
                continue;
            }
            if (!passed || shift.isNightShift()) {
                continue;
            }

            String dateKey = formatPlanDate(shift.getShiftDate());
            int dailyCount = dailyMap.getOrDefault(dateKey, 0);
            if (dailyCount >= dailyLimit) {
                continue;
            }

            int[] sc = shiftMap.getOrDefault(dateKey, new int[]{0, 0});
            if (shift.isMorningShift() && sc[0] < morningLimit) {
                return shift;
            }
            if (shift.isAfternoonShift() && sc[1] < afternoonLimit) {
                return shift;
            }
        }
        return null;
    }

    private String generateChangeOrderNo(String dateStr, int seq) {
        return "CHG" + dateStr + String.format("%03d", seq);
    }

    private String formatOrderDate(Date date) {
        if (date == null) {
            return "00000000";
        }
        synchronized (ORDER_DATE_FORMAT) {
            return ORDER_DATE_FORMAT.format(date);
        }
    }

    private String formatPlanDate(Date date) {
        if (date == null) {
            return "";
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
        return sdf.format(date);
    }

    /**
     * 交替候选内部类
     */
    private static class ChangeCandidate {
        String machineCode;
        String machineName;
        String beforeMaterialCode;
        String beforeMaterialDesc;
        String afterMaterialCode;
        String afterMaterialDesc;
        String changeType;
        String mouldCode;
        String leftRightMould;
        Date changeStartTime;
        boolean hasMaintenanceOverlap;
        boolean hasRepairOverlap;
        Date maintenanceEndTime;
        Date repairEndTime;
    }
}
