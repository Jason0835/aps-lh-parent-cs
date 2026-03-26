package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.strategy.MachineMatchStrategy;

/**
 * 默认机台匹配策略（骨架实现）。
 */
public class DefaultMachineMatchStrategy implements MachineMatchStrategy {

    @Override
    public void match(LhScheduleContext context) {
        // 骨架阶段：不实现机台匹配规则，预留扩展点
    }
}

