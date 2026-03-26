package com.zlt.aps.lh.handle.decorator;

import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;
import com.zlt.aps.lh.engine.template.LhScheduleExecutor;

/**
 * 装饰器基类：对排程执行器进行增强。
 */
public abstract class ScheduleTemplateDecorator implements LhScheduleExecutor {

    protected final LhScheduleExecutor delegate;

    protected ScheduleTemplateDecorator(LhScheduleExecutor delegate) {
        this.delegate = delegate;
    }

    @Override
    public LhScheduleResponse execute(LhScheduleRequest request) {
        return delegate.execute(request);
    }
}

