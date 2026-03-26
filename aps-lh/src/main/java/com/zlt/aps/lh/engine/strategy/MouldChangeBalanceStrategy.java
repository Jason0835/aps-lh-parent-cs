package com.zlt.aps.lh.engine.strategy;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * 换模均衡处理策略。
 */
public interface MouldChangeBalanceStrategy {

    void balance(LhScheduleContext context);
}

