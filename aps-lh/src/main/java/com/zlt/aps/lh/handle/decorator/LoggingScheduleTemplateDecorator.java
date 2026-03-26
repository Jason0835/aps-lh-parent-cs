package com.zlt.aps.lh.handle.decorator;

import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;
import com.zlt.aps.lh.engine.template.LhScheduleExecutor;
import lombok.extern.slf4j.Slf4j;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LoggingScheduleTemplateDecorator.java
 * 描 述：排程执行日志装饰器
 *        在排程执行前后记录耗时和关键参数日志，
 *        不改变核心排程逻辑，仅增加横切关注点。
 *
 * @author zlt
 * @date 2026年3月25日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月26日
 * 修 改 人：zlt
 * 修改内容：增加耗时统计和结果摘要日志
 */
@Slf4j
public class LoggingScheduleTemplateDecorator extends ScheduleTemplateDecorator {

    public LoggingScheduleTemplateDecorator(LhScheduleExecutor delegate) {
        super(delegate);
    }

    @Override
    public LhScheduleResponse execute(LhScheduleRequest request) {
        String factoryCode = request != null ? request.getFactoryCode() : null;

        log.info(">>>>>>>>>>> 硫化排程流程启动，分厂={}, 排程日期={}",
                factoryCode,
                request != null ? request.getScheduleDate() : null);

        long startTime = System.currentTimeMillis();

        LhScheduleResponse response = super.execute(request);

        long elapsed = System.currentTimeMillis() - startTime;

        if (response != null && response.isSuccess()) {
            log.info("<<<<<<<<<< 硫化排程流程完成，批次号={}，耗时={}ms，排程结果={}条，未排产={}条，模具交替={}条",
                    response.getBatchNo(), elapsed,
                    response.getTotalScheduledCount(),
                    response.getTotalUnscheduledCount(),
                    response.getTotalMouldChangePlanCount());
        } else {
            log.warn("<<<<<<<<<< 硫化排程流程异常结束，批次号={}，耗时={}ms，消息={}",
                    response != null ? response.getBatchNo() : "null",
                    elapsed,
                    response != null ? response.getMessage() : "null");
        }

        return response;
    }
}
