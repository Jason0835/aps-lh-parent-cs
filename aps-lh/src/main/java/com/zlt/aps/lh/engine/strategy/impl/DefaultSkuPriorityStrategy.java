package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.strategy.SkuPriorityStrategy;

/**
 * 默认SKU排产优先级策略（骨架实现）。
 */
public class DefaultSkuPriorityStrategy implements SkuPriorityStrategy {

    @Override
    public void sort(LhScheduleContext context) {
        // 骨架阶段：不实现具体排序逻辑，预留扩展点
    }
}

