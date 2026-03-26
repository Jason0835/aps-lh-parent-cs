package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.strategy.MouldChangeBalanceStrategy;

/**
 * 默认换模均衡策略（骨架实现）。
 */
public class DefaultMouldChangeBalanceStrategy implements MouldChangeBalanceStrategy {

    @Override
    public void balance(LhScheduleContext context) {
        // 骨架阶段：不实现换模均衡算法，预留扩展点
    }
}

