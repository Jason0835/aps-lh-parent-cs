package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.MachineScheduleInfo;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.engine.context.SkuScheduleInfo;
import com.zlt.aps.lh.engine.strategy.MachineMatchStrategy;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：DefaultMachineMatchStrategy.java
 * 描 述：默认机台匹配策略
 *        为新增SKU匹配最优硫化机台，匹配规则：
 *        1. 英寸（尺寸）兼容：机台可生产的英寸范围覆盖该SKU
 *        2. 定点机台约束：若SKU有定点机台限制，优先匹配
 *        3. 收尾时间排序：按机台收尾时间升序，越早收尾越优先
 *        4. 收尾时间+-20分钟内的多台机台进一步比较：
 *           相同规格优先 → 相同英寸优先 → 相近英寸优先 → 胶囊共用性好的优先
 *        5. 共用胎胚多的优先
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class DefaultMachineMatchStrategy implements MachineMatchStrategy {

    @Override
    public void match(LhScheduleContext context) {
        if (context == null) {
            return;
        }

        ScheduleShiftConfig config = context.getShiftConfig();
        Map<String, MachineScheduleInfo> machineMap = context.getMachineInfoMap();
        List<SkuScheduleInfo> newSkuList = context.getNewSkuList();

        if (machineMap == null || machineMap.isEmpty() || newSkuList == null || newSkuList.isEmpty()) {
            return;
        }

        int toleranceMinutes = (config != null) ? config.getEndTimeToleranceMinutes() : 20;
        long toleranceMs = toleranceMinutes * 60 * 1000L;

        for (SkuScheduleInfo sku : newSkuList) {
            // 已分配过机台的跳过
            if (sku.getAssignedMachineCode() != null && !sku.getAssignedMachineCode().isEmpty()) {
                continue;
            }

            // 剩余待排量
            int remainingQty = sku.getSurplusQty() - sku.getAllocatedTotalQty();
            if (remainingQty <= 0) {
                continue;
            }

            // 筛选可用机台
            List<MachineScheduleInfo> candidates = filterCandidateMachines(sku, machineMap, context);
            if (candidates.isEmpty()) {
                log.warn("物料[{}]未找到可匹配的硫化机台", sku.getMaterialCode());
                context.getUnscheduledSkuList().add(sku);
                continue;
            }

            // 按收尾时间升序排列
            candidates.sort(Comparator.comparing(
                    m -> m.getSpecEndTime() != null ? m.getSpecEndTime() : new Date(0)
            ));

            // 在收尾时间+-容差范围内的机台，做进一步优先级排序
            MachineScheduleInfo bestMachine = selectBestMachine(sku, candidates, toleranceMs);
            if (bestMachine == null) {
                log.warn("物料[{}]匹配机台失败", sku.getMaterialCode());
                context.getUnscheduledSkuList().add(sku);
                continue;
            }

            // 分配机台
            sku.setAssignedMachineCode(bestMachine.getMachineCode());
            sku.setScheduleType("02");

            // 判断是否需要换模或换活字块
            determineChangeType(sku, bestMachine);

            log.info("机台匹配：物料[{}] -> 机台[{}]，换模={}, 换活字块={}",
                    sku.getMaterialCode(), bestMachine.getMachineCode(),
                    sku.isNeedMouldChange(), sku.isNeedTypeBlockChange());
        }
    }

    /**
     * 筛选候选机台列表
     * 条件：英寸兼容、机台可用、定点机台约束
     */
    private List<MachineScheduleInfo> filterCandidateMachines(SkuScheduleInfo sku,
                                                              Map<String, MachineScheduleInfo> machineMap,
                                                              LhScheduleContext context) {
        List<MachineScheduleInfo> candidates = new ArrayList<>();
        List<String> specifyMachineCodes = sku.getAvailableMachineCodes();

        // 若有定点机台限制，优先使用
        if (specifyMachineCodes != null && !specifyMachineCodes.isEmpty()) {
            for (String code : specifyMachineCodes) {
                MachineScheduleInfo m = machineMap.get(code);
                if (m != null && m.isEnabled() && m.canProduceSize(sku.getProSize())) {
                    candidates.add(m);
                }
            }
            if (!candidates.isEmpty()) {
                return candidates;
            }
            log.warn("物料[{}]的定点机台均不可用，扩大范围匹配", sku.getMaterialCode());
        }

        // 全局匹配：遍历所有启用机台
        for (MachineScheduleInfo machine : machineMap.values()) {
            if (!machine.isEnabled()) {
                continue;
            }
            if (!machine.canProduceSize(sku.getProSize())) {
                continue;
            }
            candidates.add(machine);
        }

        return candidates;
    }

    /**
     * 从候选机台中选择最优机台
     * 在收尾时间+-容差范围内的机台之间，进行多级排序
     */
    private MachineScheduleInfo selectBestMachine(SkuScheduleInfo sku,
                                                  List<MachineScheduleInfo> sortedCandidates,
                                                  long toleranceMs) {
        if (sortedCandidates.isEmpty()) {
            return null;
        }

        // 取最早收尾时间的基准
        MachineScheduleInfo first = sortedCandidates.get(0);
        Date baseEndTime = first.getSpecEndTime();

        // 找出在容差范围内的机台
        List<MachineScheduleInfo> toleranceGroup = new ArrayList<>();
        for (MachineScheduleInfo m : sortedCandidates) {
            Date endTime = m.getSpecEndTime();
            if (baseEndTime == null || endTime == null) {
                toleranceGroup.add(m);
                continue;
            }
            long diff = Math.abs(endTime.getTime() - baseEndTime.getTime());
            if (diff <= toleranceMs) {
                toleranceGroup.add(m);
            } else {
                break;
            }
        }

        if (toleranceGroup.size() <= 1) {
            return toleranceGroup.isEmpty() ? first : toleranceGroup.get(0);
        }

        // 多级比较规则
        String skuSpecCode = sku.getSpecCode();
        String skuProSize = sku.getProSize();
        String skuMainPattern = sku.getMainPattern();
        String skuEmbryoCode = sku.getEmbryoCode();

        toleranceGroup.sort((m1, m2) -> {
            // 规则1：相同规格优先
            int score1 = calcSpecSimilarity(m1, skuSpecCode, skuProSize, skuMainPattern, skuEmbryoCode);
            int score2 = calcSpecSimilarity(m2, skuSpecCode, skuProSize, skuMainPattern, skuEmbryoCode);
            if (score1 != score2) {
                return Integer.compare(score2, score1);
            }

            // 规则2：胶囊共用性（共用次数差异少的优先）
            int capsule1 = m1.getCapsuleUsageCount() + m1.getCapsuleUsageCount2();
            int capsule2 = m2.getCapsuleUsageCount() + m2.getCapsuleUsageCount2();
            return Integer.compare(capsule1, capsule2);
        });

        return toleranceGroup.get(0);
    }

    /**
     * 计算机台与SKU的规格相似度得分
     * 返回值越高越相似：4=完全相同规格, 3=相同英寸, 2=相近英寸, 1=同胎胚, 0=无关
     */
    private int calcSpecSimilarity(MachineScheduleInfo machine,
                                   String skuSpecCode, String skuProSize,
                                   String skuMainPattern, String skuEmbryoCode) {
        // 相同规格代码
        if (skuSpecCode != null && skuSpecCode.equals(machine.getCurrentSpecCode())) {
            return 4;
        }
        // 相同英寸
        if (skuProSize != null && skuProSize.equals(machine.getCurrentProSize())) {
            return 3;
        }
        // 相近英寸
        if (skuProSize != null && machine.getCurrentProSize() != null) {
            try {
                double size1 = Double.parseDouble(skuProSize);
                double size2 = Double.parseDouble(machine.getCurrentProSize());
                if (Math.abs(size1 - size2) <= 2.0) {
                    return 2;
                }
            } catch (NumberFormatException e) {
                // 忽略解析异常
            }
        }
        // 同胎胚
        if (skuEmbryoCode != null && skuEmbryoCode.equals(machine.getCurrentEmbryoCode())) {
            return 1;
        }
        return 0;
    }

    /**
     * 确定换模类型：换活字块 or 换模具
     * 同胎胚同模具 = 换活字块；不同模具 = 换模
     */
    private void determineChangeType(SkuScheduleInfo sku, MachineScheduleInfo machine) {
        String currentEmbryo = machine.getCurrentEmbryoCode();
        String skuEmbryo = sku.getEmbryoCode();

        if (machine.isIdle()) {
            sku.setNeedMouldChange(true);
            sku.setNeedTypeBlockChange(false);
            return;
        }

        // 同胎胚代码 → 换活字块
        boolean sameEmbryo = (currentEmbryo != null && currentEmbryo.equals(skuEmbryo));
        if (sameEmbryo) {
            sku.setNeedTypeBlockChange(true);
            sku.setNeedMouldChange(false);
        } else {
            sku.setNeedMouldChange(true);
            sku.setNeedTypeBlockChange(false);
        }
    }
}
