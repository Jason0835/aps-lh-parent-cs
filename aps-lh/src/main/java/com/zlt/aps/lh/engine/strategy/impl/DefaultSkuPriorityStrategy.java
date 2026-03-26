package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.engine.context.SkuScheduleInfo;
import com.zlt.aps.lh.engine.strategy.SkuPriorityStrategy;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：DefaultSkuPriorityStrategy.java
 * 描 述：默认SKU排产优先级策略
 *        排序规则（按以下顺序依次比较）：
 *        1. 有发货要求的优先（周程滚动调整有锁定上机日期）
 *        2. 延误上机的优先（延误越久越优先上机）
 *        3. 未来N天结构要收尾的，该结构下的SKU收尾日越晚的优先上机
 *        4. 供应链优先级（高优先级 → 周期排产 → 中优先级 → 搭配排产）
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class DefaultSkuPriorityStrategy implements SkuPriorityStrategy {

    @Override
    public void sort(LhScheduleContext context) {
        if (context == null || context.getSkuInfoMap() == null) {
            return;
        }

        Map<String, SkuScheduleInfo> skuInfoMap = context.getSkuInfoMap();
        ScheduleShiftConfig config = context.getShiftConfig();
        int structureEndDays = (config != null) ? config.getStructureEndJudgeDays() : 5;

        Date scheduleDate = context.getScheduleDate();
        Date structureEndDeadline = addDays(scheduleDate, structureEndDays);

        // 筛选出有余量、尚未被续作排完、且不是续作类型的SKU
        List<SkuScheduleInfo> candidateList = new ArrayList<>();
        for (SkuScheduleInfo sku : skuInfoMap.values()) {
            int remaining = sku.getSurplusQty() - sku.getAllocatedTotalQty();
            if (remaining <= 0) {
                continue;
            }
            // 排除已标记为续作的SKU（续作在S4.4中已处理）
            if ("01".equals(sku.getScheduleType())) {
                continue;
            }
            sku.setScheduleType("02");
            candidateList.add(sku);
        }

        // 多级排序
        candidateList.sort(buildComparator(structureEndDeadline));

        context.setNewSkuList(candidateList);
        log.info("SKU优先级排序完成，待排产SKU共{}个", candidateList.size());
    }

    /**
     * 构建多级比较器
     *
     * @param structureEndDeadline 结构收尾截止日期
     * @return 比较器
     */
    private Comparator<SkuScheduleInfo> buildComparator(Date structureEndDeadline) {
        // 规则1：有发货要求的优先
        Comparator<SkuScheduleInfo> comparator = Comparator.comparing(
                SkuScheduleInfo::isHasDeliveryRequirement, Comparator.reverseOrder()
        );

        // 规则2：延误天数降序（延误越久越优先）
        comparator = comparator.thenComparing(
                SkuScheduleInfo::getDelayDays, Comparator.reverseOrder()
        );

        // 规则3：未来N天内结构要收尾的SKU，收尾日越晚越优先
        comparator = comparator.thenComparing((sku1, sku2) -> {
            boolean sku1InRange = isStructureEndInRange(sku1, structureEndDeadline);
            boolean sku2InRange = isStructureEndInRange(sku2, structureEndDeadline);
            // 在截止日期范围内的优先
            if (sku1InRange && !sku2InRange) {
                return -1;
            }
            if (!sku1InRange && sku2InRange) {
                return 1;
            }
            // 都在范围内，收尾日越晚越优先
            if (sku1InRange) {
                Date end1 = sku1.getStructureEndDate();
                Date end2 = sku2.getStructureEndDate();
                if (end1 == null && end2 == null) {
                    return 0;
                }
                if (end1 == null) {
                    return 1;
                }
                if (end2 == null) {
                    return -1;
                }
                return end2.compareTo(end1);
            }
            return 0;
        });

        // 规则4：供应链优先级升序（1=高 > 2=周期 > 3=中 > 4=搭配）
        comparator = comparator.thenComparingInt(SkuScheduleInfo::getSupplyChainPriority);

        return comparator;
    }

    /**
     * 判断SKU的结构收尾日期是否在截止日期范围内
     */
    private boolean isStructureEndInRange(SkuScheduleInfo sku, Date deadline) {
        Date endDate = sku.getStructureEndDate();
        if (endDate == null || deadline == null) {
            return false;
        }
        return !endDate.after(deadline);
    }

    /**
     * 在指定日期上增加天数
     */
    private Date addDays(Date date, int days) {
        if (date == null) {
            return null;
        }
        Calendar cal = Calendar.getInstance();
        cal.setTime(date);
        cal.add(Calendar.DAY_OF_MONTH, days);
        return cal.getTime();
    }
}
