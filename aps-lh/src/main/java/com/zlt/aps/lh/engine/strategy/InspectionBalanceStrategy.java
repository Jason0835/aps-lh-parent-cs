package com.zlt.aps.lh.engine.strategy;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * 首检均衡处理策略。
 */
public interface InspectionBalanceStrategy {

    void balance(LhScheduleContext context);
}

