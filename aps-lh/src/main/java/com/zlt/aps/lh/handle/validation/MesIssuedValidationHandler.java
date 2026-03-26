package com.zlt.aps.lh.handle.validation;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * 校验：MES是否已下发（骨架阶段仅留扩展点）。
 */
public class MesIssuedValidationHandler extends ScheduleValidationHandler {

    @Override
    protected void doHandle(LhScheduleContext context) {
        // 骨架阶段：不查询真实下发状态，仅预留扩展点
    }
}

