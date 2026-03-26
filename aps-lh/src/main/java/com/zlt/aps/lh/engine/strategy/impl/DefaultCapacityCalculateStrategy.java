package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.engine.context.SkuScheduleInfo;
import com.zlt.aps.lh.engine.strategy.CapacityCalculateStrategy;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：DefaultCapacityCalculateStrategy.java
 * 描 述：默认产能计算策略
 *        根据硫化时间、班次时长、非生产作业时间，计算每个SKU的班产能力；
 *        对于换模首班，需要扣除换模+首检时间后计算剩余产能。
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class DefaultCapacityCalculateStrategy implements CapacityCalculateStrategy {

    @Override
    public void calculate(LhScheduleContext context) {
        if (context == null || context.getShiftConfig() == null) {
            return;
        }
        ScheduleShiftConfig config = context.getShiftConfig();
        Map<String, SkuScheduleInfo> skuInfoMap = context.getSkuInfoMap();
        if (skuInfoMap == null || skuInfoMap.isEmpty()) {
            return;
        }

        int shiftDuration = config.getShiftDurationSeconds();
        int nonProdTime = config.getNonProductionTimeSeconds();

        for (SkuScheduleInfo sku : skuInfoMap.values()) {
            if (sku.getLhTimeSeconds() <= 0) {
                log.warn("物料[{}]硫化时间为0，跳过产能计算", sku.getMaterialCode());
                continue;
            }
            // 单模班产 = (班次时长 - 非生产时间) / 硫化时间 向下取整
            int singleMouldCapacity = sku.calculateShiftCapacity(shiftDuration, nonProdTime);
            sku.setSingleMouldShiftCapacity(singleMouldCapacity);

            // 日硫化量 = 单模班产 * 模数 * 3（一天最多3个班）
            int mouldQty = Math.max(sku.getMouldQty(), 1);
            sku.setDailyLhQty(singleMouldCapacity * mouldQty * 3);
        }

        log.info("产能计算完成，共处理{}个SKU", skuInfoMap.size());
    }

    /**
     * 计算首班计划量（换模后的首班，需要扣除换模+首检时间）
     * 公式：首班计划量 = floor((班次结束时间 - 上机时间) / 硫化时间) * 模数
     *
     * @param onMachineTime 上机时间
     * @param shiftEndTime  班次结束时间
     * @param lhTimeSeconds 硫化时间（秒）
     * @param mouldQty      模数
     * @return 首班计划量
     */
    public static int calculateFirstShiftQty(Date onMachineTime, Date shiftEndTime,
                                             int lhTimeSeconds, int mouldQty) {
        if (onMachineTime == null || shiftEndTime == null || lhTimeSeconds <= 0) {
            return 0;
        }
        // 上机时间已超过班次结束时间
        if (!onMachineTime.before(shiftEndTime)) {
            return 0;
        }
        long availableMs = shiftEndTime.getTime() - onMachineTime.getTime();
        int availableSeconds = (int) (availableMs / 1000);
        int singleMouldQty = availableSeconds / lhTimeSeconds;
        return singleMouldQty * Math.max(mouldQty, 1);
    }

    /**
     * 计算标准班次计划量（非首班）
     * 公式：标准班产 = floor((班次时长 - 非生产时间) / 硫化时间) * 模数
     *
     * @param shiftDurationSeconds 班次时长（秒）
     * @param nonProductionSeconds 非生产作业时间（秒）
     * @param lhTimeSeconds        硫化时间（秒）
     * @param mouldQty             模数
     * @return 标准班次计划量
     */
    public static int calculateStandardShiftQty(int shiftDurationSeconds, int nonProductionSeconds,
                                                int lhTimeSeconds, int mouldQty) {
        if (lhTimeSeconds <= 0) {
            return 0;
        }
        int available = shiftDurationSeconds - nonProductionSeconds;
        if (available <= 0) {
            return 0;
        }
        int singleMouldQty = available / lhTimeSeconds;
        return singleMouldQty * Math.max(mouldQty, 1);
    }

    /**
     * 根据剩余可用秒数计算产量
     *
     * @param availableSeconds 可用时间（秒）
     * @param lhTimeSeconds    硫化时间（秒）
     * @param mouldQty         模数
     * @return 计划量
     */
    public static int calculateQtyByAvailableTime(int availableSeconds, int lhTimeSeconds, int mouldQty) {
        if (lhTimeSeconds <= 0 || availableSeconds <= 0) {
            return 0;
        }
        return (availableSeconds / lhTimeSeconds) * Math.max(mouldQty, 1);
    }
}
