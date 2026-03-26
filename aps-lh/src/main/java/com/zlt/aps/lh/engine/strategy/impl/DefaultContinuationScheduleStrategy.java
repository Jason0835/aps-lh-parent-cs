package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.strategy.CapacityCalculateStrategy;
import com.zlt.aps.lh.engine.strategy.ContinuationScheduleStrategy;

/**
 * 默认续作规格排产策略（骨架实现）。
 */
public class DefaultContinuationScheduleStrategy implements ContinuationScheduleStrategy {

    @Override
    public void schedule(LhScheduleContext context, CapacityCalculateStrategy capacityCalculateStrategy) {
        if (capacityCalculateStrategy != null) {
            capacityCalculateStrategy.calculate(context);
        }
        // 骨架阶段：不实现续作分配逻辑，预留扩展点
    }
}

