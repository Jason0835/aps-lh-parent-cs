package com.zlt.aps.lh.service.impl;

import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;
import com.zlt.aps.lh.engine.factory.LhScheduleStrategyFactory;
import com.zlt.aps.lh.engine.template.DefaultLhScheduleTemplate;
import com.zlt.aps.lh.engine.template.LhScheduleExecutor;
import com.zlt.aps.lh.handle.decorator.LoggingScheduleTemplateDecorator;
import com.zlt.aps.lh.handle.publish.MesScheduleResultObserver;
import com.zlt.aps.lh.handle.publish.SchedulePublishSubject;
import com.zlt.aps.lh.handle.validation.ScheduleValidationChainFactory;
import com.zlt.aps.lh.handle.validation.ScheduleValidationHandler;
import com.zlt.aps.lh.service.ILhScheduleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleServiceImpl.java
 * 描 述：硫化排程服务实现（骨架）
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
@Service
public class LhScheduleServiceImpl implements ILhScheduleService {

    @Override
    public LhScheduleResponse generateSchedule(LhScheduleRequest request) {
        ScheduleValidationHandler validationChain = new ScheduleValidationChainFactory().createDefaultChain();
        LhScheduleStrategyFactory strategyFactory = new LhScheduleStrategyFactory();

        LhScheduleExecutor template = new DefaultLhScheduleTemplate(validationChain, strategyFactory);
        LhScheduleExecutor executor = new LoggingScheduleTemplateDecorator(template);

        LhScheduleResponse response = executor.execute(request);

        SchedulePublishSubject publishSubject = new SchedulePublishSubject();
        publishSubject.register(new MesScheduleResultObserver());

        // 骨架阶段：发布触发点后续调整为“排程保存完成并可下发”
        if (log.isInfoEnabled()) {
            log.info("lh schedule generated. batchNo={}", response == null ? null : response.getBatchNo());
        }

        return response;
    }
}

