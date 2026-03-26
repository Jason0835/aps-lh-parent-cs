package com.zlt.aps.lh.handle.decorator;

import com.zlt.aps.lh.api.domain.entity.LhScheduleProcessLog;
import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;
import com.zlt.aps.lh.engine.template.LhScheduleExecutor;
import lombok.extern.slf4j.Slf4j;

import java.util.Date;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LoggingScheduleTemplateDecorator.java
 * 描 述：排程执行日志装饰器（骨架实现）
 *
 * @author zlt
 * @date 2026年3月25日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月25日
 * 修 改 人：zlt
 * 修改内容：新增
 */
@Slf4j
public class LoggingScheduleTemplateDecorator extends ScheduleTemplateDecorator {

    public LoggingScheduleTemplateDecorator(LhScheduleExecutor delegate) {
        super(delegate);
    }

    @Override
    public LhScheduleResponse execute(LhScheduleRequest request) {
        if (log.isInfoEnabled()) {
            log.info("lh schedule execute start. factoryCode={}, scheduleDate={}",
                request == null ? null : request.getFactoryCode(),
                request == null ? null : request.getScheduleDate()
            );
        }

        LhScheduleResponse response = super.execute(request);

        // 骨架阶段：日志落库由后续Repository/Mapper承接，这里先组装对象示例
        LhScheduleProcessLog processLog = new LhScheduleProcessLog();
        processLog.setTitle("lh schedule execute");
        processLog.setBusiCode("LH_SCHEDULE_EXECUTE");
        processLog.setLogDetail("execute finished");
        processLog.setIsDelete(0);
        processLog.setCreateTime(new Date());

        if (log.isInfoEnabled()) {
            log.info("lh schedule execute finished. batchNo={}", response == null ? null : response.getBatchNo());
        }

        return response;
    }
}

