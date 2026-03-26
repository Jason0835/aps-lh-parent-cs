package com.zlt.aps.lh.handle.validation;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * 校验：基础数据完整性/一致性（骨架阶段仅留扩展点）。
 */
public class BaseDataValidationHandler extends ScheduleValidationHandler {

    @Override
    protected void doHandle(LhScheduleContext context) {
        // 骨架阶段：不做具体校验，预留扩展点
    }
}

