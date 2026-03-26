package com.zlt.aps.lh.handle.publish;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

import java.util.ArrayList;
import java.util.List;

/**
 * 观察者主题：排程结果下发通知。
 */
public class SchedulePublishSubject {

    private final List<ScheduleResultObserver> observers = new ArrayList<>();

    public void register(ScheduleResultObserver observer) {
        if (observer == null) {
            return;
        }
        observers.add(observer);
    }

    public void unregister(ScheduleResultObserver observer) {
        observers.remove(observer);
    }

    public void notifyResultReady(LhScheduleContext context) {
        for (ScheduleResultObserver observer : observers) {
            observer.onScheduleResultReady(context);
        }
    }
}

