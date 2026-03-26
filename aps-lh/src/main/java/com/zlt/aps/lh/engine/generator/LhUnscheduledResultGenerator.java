package com.zlt.aps.lh.engine.generator;

import com.zlt.aps.lh.api.domain.entity.LhUnscheduledResult;
import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.SkuScheduleInfo;
import lombok.extern.slf4j.Slf4j;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhUnscheduledResultGenerator.java
 * 描 述：硫化未排产结果生成器
 *        将因硫化机台不足、换模能力限制等原因未能纳入排程的SKU，
 *        生成未排产结果记录（LhUnscheduledResult），便于计划员追踪排查分析。
 *        未排产原因包括：无可用机台、换模次数已满、首检次数已满、无可用模具等。
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class LhUnscheduledResultGenerator {

    private static final SimpleDateFormat ORDER_DATE_FORMAT = new SimpleDateFormat("yyyyMMdd");

    /**
     * 根据排程上下文生成未排产结果列表
     *
     * @param context 排程上下文
     * @return 未排产结果实体列表
     */
    public List<LhUnscheduledResult> generate(LhScheduleContext context) {
        List<LhUnscheduledResult> results = new ArrayList<>();

        if (context == null) {
            return results;
        }

        List<SkuScheduleInfo> unscheduledList = context.getUnscheduledSkuList();
        Map<String, SkuScheduleInfo> skuMap = context.getSkuInfoMap();

        String batchNo = context.getBatchNo();
        String factoryCode = context.getFactoryCode();
        Date scheduleDate = context.getScheduleDate();
        String dateStr = formatOrderDate(scheduleDate);

        AtomicInteger orderSeq = new AtomicInteger(1);

        // 处理显式标记为未排产的SKU
        if (unscheduledList != null) {
            for (SkuScheduleInfo sku : unscheduledList) {
                LhUnscheduledResult result = buildUnscheduledResult(
                        sku, batchNo, factoryCode, scheduleDate, dateStr,
                        orderSeq.getAndIncrement(), determineReason(sku));
                results.add(result);
            }
        }

        // 检查所有SKU中有余量但未完全分配的
        if (skuMap != null) {
            for (SkuScheduleInfo sku : skuMap.values()) {
                int remaining = sku.getSurplusQty() - sku.getAllocatedTotalQty();
                if (remaining <= 0) {
                    continue;
                }
                // 排除已在未排产列表中的
                boolean alreadyInList = false;
                if (unscheduledList != null) {
                    for (SkuScheduleInfo unSku : unscheduledList) {
                        if (unSku.getMaterialCode() != null
                                && unSku.getMaterialCode().equals(sku.getMaterialCode())) {
                            alreadyInList = true;
                            break;
                        }
                    }
                }
                if (alreadyInList) {
                    continue;
                }

                // 部分未排产
                LhUnscheduledResult result = buildUnscheduledResult(
                        sku, batchNo, factoryCode, scheduleDate, dateStr,
                        orderSeq.getAndIncrement(), "排程周期内产能不足，部分余量未排");
                result.setUnscheduledQty(remaining);
                results.add(result);
            }
        }

        log.info("未排产结果生成完成，共生成{}条记录", results.size());
        return results;
    }

    /**
     * 构建未排产结果实体
     */
    private LhUnscheduledResult buildUnscheduledResult(SkuScheduleInfo sku,
                                                       String batchNo,
                                                       String factoryCode,
                                                       Date scheduleDate,
                                                       String dateStr,
                                                       int seq,
                                                       String reason) {
        LhUnscheduledResult result = new LhUnscheduledResult();
        result.setFactoryCode(factoryCode);
        result.setBatchNo(batchNo);
        result.setOrderNo("LHWP" + dateStr + String.format("%03d", seq));
        result.setScheduleDate(scheduleDate);
        result.setMaterialCode(sku.getMaterialCode());
        result.setMaterialDesc(sku.getMaterialDesc());
        result.setStructureName(sku.getStructureName());
        result.setMainMaterialDesc(sku.getMainMaterialDesc());
        result.setSpecCode(sku.getSpecCode());
        result.setSpecDesc(sku.getMaterialDesc());
        result.setEmbryoCode(sku.getEmbryoCode());
        result.setMonthPlanVersion(sku.getMonthPlanVersion());
        result.setProductionVersion(sku.getProductionVersion());

        int unscheduledQty = sku.getSurplusQty() - sku.getAllocatedTotalQty();
        result.setUnscheduledQty(Math.max(unscheduledQty, 0));
        result.setUnscheduledReason(reason);
        result.setMouldQty(sku.getMouldQty());
        result.setDataSource("0");
        result.setProcessedTime(new Date());
        result.setIsDelete(0);

        return result;
    }

    /**
     * 推断未排产原因
     */
    private String determineReason(SkuScheduleInfo sku) {
        if (sku.getAssignedMachineCode() == null || sku.getAssignedMachineCode().isEmpty()) {
            if (sku.getAvailableMachineCodes() == null || sku.getAvailableMachineCodes().isEmpty()) {
                return "无可用硫化机台（英寸不匹配或机台状态异常）";
            }
            return "换模次数已达上限或首检次数已满，无法安排上机";
        }
        if (sku.getAllocatedTotalQty() <= 0) {
            return "排程周期内无可用班次";
        }
        return "排程周期内产能不足";
    }

    private String formatOrderDate(Date date) {
        if (date == null) {
            return "00000000";
        }
        synchronized (ORDER_DATE_FORMAT) {
            return ORDER_DATE_FORMAT.format(date);
        }
    }
}
