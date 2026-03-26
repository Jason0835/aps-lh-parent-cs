package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.MachineScheduleInfo;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.engine.context.ShiftDefinition;
import com.zlt.aps.lh.engine.context.SkuOnMachineInfo;
import com.zlt.aps.lh.engine.context.SkuScheduleInfo;
import com.zlt.aps.lh.engine.strategy.CapacityCalculateStrategy;
import com.zlt.aps.lh.engine.strategy.ContinuationScheduleStrategy;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：DefaultContinuationScheduleStrategy.java
 * 描 述：默认续作规格排产策略
 *        根据MES在机信息，对已在机台上的SKU执行续作排产：
 *        1. 先计算产能
 *        2. 遍历每台在机机台，计算续作SKU在各班次的计划量
 *        3. 若硫化余量在3天内可收尾，标注收尾
 *        4. 多台同时收尾时，按胶囊已使用次数少的优先下机
 *        5. 收尾后，将机台标记为可分配给新SKU
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class DefaultContinuationScheduleStrategy implements ContinuationScheduleStrategy {

    @Override
    public void schedule(LhScheduleContext context, CapacityCalculateStrategy capacityCalculateStrategy) {
        if (context == null || context.getShiftConfig() == null) {
            return;
        }

        // 第一步：先执行产能计算
        if (capacityCalculateStrategy != null) {
            capacityCalculateStrategy.calculate(context);
        }

        ScheduleShiftConfig config = context.getShiftConfig();
        Map<String, MachineScheduleInfo> machineMap = context.getMachineInfoMap();
        Map<String, SkuScheduleInfo> skuMap = context.getSkuInfoMap();
        List<ShiftDefinition> shifts = config.getShiftDefinitions();

        if (machineMap == null || machineMap.isEmpty() || skuMap == null) {
            return;
        }

        int shiftDuration = config.getShiftDurationSeconds();
        int nonProdTime = config.getNonProductionTimeSeconds();
        int endJudgeDays = config.getEndJudgeDays();

        List<SkuScheduleInfo> continuationList = new ArrayList<>();
        int totalContinuationQty = 0;

        // 遍历所有有在机信息的机台
        for (MachineScheduleInfo machine : machineMap.values()) {
            String currentMaterial = machine.getCurrentMaterialCode();
            if (currentMaterial == null || currentMaterial.isEmpty()) {
                continue;
            }

            SkuScheduleInfo sku = skuMap.get(currentMaterial);
            if (sku == null) {
                log.warn("机台[{}]在产物料[{}]未找到对应SKU信息", machine.getMachineCode(), currentMaterial);
                continue;
            }

            int surplusQty = sku.getSurplusQty();
            if (surplusQty <= 0) {
                log.info("机台[{}]在产物料[{}]硫化余量为0，已完成，跳过续作", machine.getMachineCode(), currentMaterial);
                continue;
            }

            sku.setScheduleType("01");
            sku.setAssignedMachineCode(machine.getMachineCode());

            // 判断是否收尾：剩余量能在endJudgeDays天内完成
            int mouldQty = Math.max(sku.getMouldQty(), 1);
            int standardShiftQty = DefaultCapacityCalculateStrategy.calculateStandardShiftQty(
                    shiftDuration, nonProdTime, sku.getLhTimeSeconds(), mouldQty);
            int maxShiftsInDays = endJudgeDays * 3;
            int maxCanProduce = standardShiftQty * maxShiftsInDays;
            boolean isEnd = surplusQty <= maxCanProduce;
            sku.setEndTag(isEnd);
            if (isEnd && standardShiftQty > 0) {
                sku.setEndRemainingShifts((int) Math.ceil((double) surplusQty / standardShiftQty));
            }

            // 分配各班次计划量
            int remainingQty = surplusQty - sku.getAllocatedTotalQty();
            int allocatedInThisRound = 0;

            for (int i = 0; i < shifts.size() && remainingQty > 0; i++) {
                ShiftDefinition shift = shifts.get(i);
                int shiftQty = standardShiftQty;

                // 该班次分配量不超过剩余量
                if (shiftQty > remainingQty) {
                    shiftQty = remainingQty;
                }

                sku.getShiftPlanQtyArray()[i] += shiftQty;
                remainingQty -= shiftQty;
                allocatedInThisRound += shiftQty;

                // 记录到机台的班次分配信息
                addMachineShiftQty(machine, i, currentMaterial, shiftQty);
            }

            sku.setAllocatedTotalQty(sku.getAllocatedTotalQty() + allocatedInThisRound);
            totalContinuationQty += allocatedInThisRound;

            // 构建机台上的SKU信息
            SkuOnMachineInfo onMachine = buildSkuOnMachineInfo(sku, machine, shifts, isEnd);
            machine.getScheduledSkuList().add(onMachine);

            // 计算该SKU在本机台的预计结束时间
            Date specEndTime = calculateSpecEndTime(sku, machine, shifts, config);
            machine.setSpecEndTime(specEndTime);
            onMachine.setExpectedEndTime(specEndTime);

            continuationList.add(sku);
            log.info("续作排产：机台[{}]，物料[{}]，分配量={}，余量={}，收尾={}",
                    machine.getMachineCode(), currentMaterial, allocatedInThisRound,
                    surplusQty - sku.getAllocatedTotalQty(), isEnd);
        }

        // 多台同时收尾时，按胶囊已使用次数排序（次数少的优先下机）
        sortContinuationByEndPriority(continuationList, machineMap);

        context.setContinuationSkuList(continuationList);
        log.info("续作排产完成，续作SKU共{}个，分配总量={}", continuationList.size(), totalContinuationQty);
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
    private SkuOnMachineInfo buildSkuOnMachineInfo(SkuScheduleInfo sku, MachineScheduleInfo machine,
                                                   List<ShiftDefinition> shifts, boolean isEnd) {
        SkuOnMachineInfo info = new SkuOnMachineInfo();
        info.setMaterialCode(sku.getMaterialCode());
        info.setMaterialDesc(sku.getMaterialDesc());
        info.setSpecCode(sku.getSpecCode());
        info.setScheduleType("01");
        info.setEnd(isEnd);
        info.setMouldChange(false);
        info.setTypeBlockChange(false);
        info.setMouldQty(sku.getMouldQty());
        info.setTotalPlanQty(sku.getAllocatedTotalQty());
        info.setShiftPlanQtyArray(sku.getShiftPlanQtyArray().clone());

        // 确定开始和结束班次
        int startIdx = -1;
        int endIdx = -1;
        for (int i = 0; i < sku.getShiftPlanQtyArray().length; i++) {
            if (sku.getShiftPlanQtyArray()[i] > 0) {
                if (startIdx < 0) {
                    startIdx = i;
                }
                endIdx = i;
            }
        }
        info.setStartShiftIndex(Math.max(startIdx, 0));
        info.setEndShiftIndex(Math.max(endIdx, 0));

        if (!shifts.isEmpty() && startIdx >= 0) {
            info.setOnMachineTime(shifts.get(startIdx).getStartTime());
        }

        return info;
    }

    /**
     * 计算SKU在机台上的预计结束时间
     */
    private Date calculateSpecEndTime(SkuScheduleInfo sku, MachineScheduleInfo machine,
                                      List<ShiftDefinition> shifts, ScheduleShiftConfig config) {
        int[] shiftQtyArr = sku.getShiftPlanQtyArray();
        int mouldQty = Math.max(sku.getMouldQty(), 1);
        int lhTime = sku.getLhTimeSeconds();

        if (lhTime <= 0) {
            return null;
        }

        // 找到最后一个有计划量的班次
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
        // 最后一班的生产时间 = (计划量 / 模数) * 硫化时间
        int singleMouldQty = (int) Math.ceil((double) shiftQtyArr[lastShiftIdx] / mouldQty);
        long productionSeconds = (long) singleMouldQty * lhTime;

        Calendar cal = Calendar.getInstance();
        cal.setTime(lastShift.getStartTime());
        cal.add(Calendar.SECOND, (int) productionSeconds);
        return cal.getTime();
    }

    /**
     * 对续作SKU中需要收尾的进行排序：胶囊已使用次数少的优先下机
     * 排序完成后更新continuationList中的顺序
     */
    private void sortContinuationByEndPriority(List<SkuScheduleInfo> continuationList,
                                               Map<String, MachineScheduleInfo> machineMap) {
        if (continuationList == null || continuationList.size() <= 1) {
            return;
        }

        // 按收尾优先级排序整个续作列表：收尾标记 + 胶囊少的靠前
        continuationList.sort((a, b) -> {
            // 收尾标记的放前面
            if (a.isEndTag() && !b.isEndTag()) {
                return -1;
            }
            if (!a.isEndTag() && b.isEndTag()) {
                return 1;
            }
            // 都是收尾时，胶囊已使用次数少的优先下机
            if (a.isEndTag()) {
                MachineScheduleInfo machA = machineMap.get(a.getAssignedMachineCode());
                MachineScheduleInfo machB = machineMap.get(b.getAssignedMachineCode());
                int usageA = (machA != null) ? machA.getCapsuleUsageCount() : 0;
                int usageB = (machB != null) ? machB.getCapsuleUsageCount() : 0;
                return Integer.compare(usageA, usageB);
            }
            return 0;
        });
    }
}
