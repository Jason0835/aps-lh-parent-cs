package com.zlt.aps.lh.engine.strategy;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * 机台匹配策略。
 */
public interface MachineMatchStrategy {

    void match(LhScheduleContext context);
}

