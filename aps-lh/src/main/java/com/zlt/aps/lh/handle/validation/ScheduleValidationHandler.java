package com.zlt.aps.lh.handle.validation;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * 责任链处理器：排程前置校验。
 */
public abstract class ScheduleValidationHandler {

    private ScheduleValidationHandler next;

    public ScheduleValidationHandler linkWith(ScheduleValidationHandler nextHandler) {
        this.next = nextHandler;
        return nextHandler;
    }

    public final void handle(LhScheduleContext context) {
        doHandle(context);
        if (next != null) {
            next.handle(context);
        }
    }

    protected abstract void doHandle(LhScheduleContext context);
}

