package com.zlt.aps.lh.engine.strategy;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * 产能计算策略。
 */
public interface CapacityCalculateStrategy {

    void calculate(LhScheduleContext context);
}

