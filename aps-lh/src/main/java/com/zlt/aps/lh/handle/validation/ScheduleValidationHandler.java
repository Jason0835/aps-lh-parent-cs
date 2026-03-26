package com.zlt.aps.lh.handle.validation;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：ScheduleValidationHandler.java
 * 描 述：排程前置校验责任链处理器
 *        采用责任链模式，将多个校验环节串联执行。
 *        当某个环节发现致命错误时，通过抛出异常中断后续校验。
 *
 * @author zlt
 * @date 2026年3月25日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月26日
 * 修 改 人：zlt
 * 修改内容：增加校验错误累积和致命错误中断机制
 */
public abstract class ScheduleValidationHandler {

    private ScheduleValidationHandler next;

    /**
     * 链接下一个校验处理器
     *
     * @param nextHandler 后续处理器
     * @return 后续处理器（支持链式调用）
     */
    public ScheduleValidationHandler linkWith(ScheduleValidationHandler nextHandler) {
        this.next = nextHandler;
        return nextHandler;
    }

    /**
     * 执行校验并传递给下一个处理器
     *
     * @param context 排程上下文
     * @throws ScheduleValidationException 致命校验错误时抛出
     */
    public final void handle(LhScheduleContext context) {
        doHandle(context);
        if (next != null) {
            next.handle(context);
        }
    }

    /**
     * 子类实现具体校验逻辑
     *
     * @param context 排程上下文
     * @throws ScheduleValidationException 致命校验错误时抛出
     */
    protected abstract void doHandle(LhScheduleContext context);
}
