package com.zlt.aps.lh.handle.publish;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * 观察者：监听排程结果事件。
 */
public interface ScheduleResultObserver {

    void onScheduleResultReady(LhScheduleContext context);
}

