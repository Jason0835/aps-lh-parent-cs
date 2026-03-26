package com.zlt.aps.lh.handle.validation;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：BaseDataValidationHandler.java
 * 描 述：校验-基础数据完整性
 *        检查排程请求中的必要参数是否完整，
 *        包括：分厂编号、排程日期不可为空。
 *        若发现致命错误则抛出校验异常中断排程。
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class BaseDataValidationHandler extends ScheduleValidationHandler {

    @Override
    protected void doHandle(LhScheduleContext context) {
        List<String> errors = new ArrayList<>();

        if (context.getFactoryCode() == null || context.getFactoryCode().trim().isEmpty()) {
            errors.add("分厂编号不能为空");
        }

        if (context.getScheduleDate() == null) {
            errors.add("排程日期不能为空");
        }

        if (!errors.isEmpty()) {
            context.getValidationErrorCodes().addAll(errors);
            String msg = String.join("；", errors);
            log.warn("基础数据校验失败：{}", msg);
            throw new ScheduleValidationException(msg);
        }

        log.info("基础数据校验通过");
    }
}
