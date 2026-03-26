package com.zlt.aps.lh.engine.strategy;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * 续作规格排产策略。
 */
public interface ContinuationScheduleStrategy {

    void schedule(LhScheduleContext context, CapacityCalculateStrategy capacityCalculateStrategy);
}

