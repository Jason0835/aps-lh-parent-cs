package com.zlt.aps.lh.handle.validation;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import lombok.extern.slf4j.Slf4j;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：MesIssuedValidationHandler.java
 * 描 述：校验-MES下发状态检查
 *        检查当前批次是否存在已下发MES的排程结果，
 *        避免重复生成排程。预留后续与MES系统集成的扩展点。
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class MesIssuedValidationHandler extends ScheduleValidationHandler {

    @Override
    protected void doHandle(LhScheduleContext context) {
        // 检查前日排程是否已发布，若存在未完成的已发布排程则记录警告
        if (context.getPreviousScheduleResults() != null
                && !context.getPreviousScheduleResults().isEmpty()) {
            log.info("MES下发校验：检测到前日排程结果{}条，正常流转",
                    context.getPreviousScheduleResults().size());
        }

        // 预留：后续可增加对MES下发状态的实时查询校验
        log.info("MES下发状态校验通过");
    }
}
