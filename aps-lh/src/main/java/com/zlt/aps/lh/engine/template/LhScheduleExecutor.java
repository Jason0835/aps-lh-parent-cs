package com.zlt.aps.lh.engine.template;

import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;

/**
 * 硫化排程执行器（装饰器/模板方法的统一入口）。
 */
public interface LhScheduleExecutor {

    LhScheduleResponse execute(LhScheduleRequest request);
}

