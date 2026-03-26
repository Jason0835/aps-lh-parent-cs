package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.strategy.InspectionBalanceStrategy;

/**
 * 默认首检均衡策略（骨架实现）。
 */
public class DefaultInspectionBalanceStrategy implements InspectionBalanceStrategy {

    @Override
    public void balance(LhScheduleContext context) {
        // 骨架阶段：不实现首检均衡算法，预留扩展点
    }
}

