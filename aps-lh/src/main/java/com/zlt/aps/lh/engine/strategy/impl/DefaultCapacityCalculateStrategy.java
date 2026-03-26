package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.strategy.CapacityCalculateStrategy;

/**
 * 默认产能计算策略（骨架实现）。
 */
public class DefaultCapacityCalculateStrategy implements CapacityCalculateStrategy {

    @Override
    public void calculate(LhScheduleContext context) {
        // 骨架阶段：不实现产能计算公式，预留扩展点
    }
}

