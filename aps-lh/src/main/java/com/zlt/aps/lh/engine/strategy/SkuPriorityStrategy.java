package com.zlt.aps.lh.engine.strategy;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * SKU排产优先级策略。
 */
public interface SkuPriorityStrategy {

    void sort(LhScheduleContext context);
}

