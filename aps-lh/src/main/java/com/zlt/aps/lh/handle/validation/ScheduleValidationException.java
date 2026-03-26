package com.zlt.aps.lh.handle.validation;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：ScheduleValidationException.java
 * 描 述：排程校验异常
 *        当前置校验发现致命错误时抛出，中断排程流程。
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
public class ScheduleValidationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public ScheduleValidationException(String message) {
        super(message);
    }

    public ScheduleValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
