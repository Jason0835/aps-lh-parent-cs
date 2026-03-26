package com.zlt.aps.lh.engine.template;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;
import com.zlt.aps.lh.engine.factory.LhScheduleStrategyFactory;
import com.zlt.aps.lh.handle.validation.ScheduleValidationHandler;
import lombok.RequiredArgsConstructor;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：AbstractLhScheduleTemplate.java
 * 描 述：硫化排程标准流程模板（S4.1~S4.6）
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
@RequiredArgsConstructor
public abstract class AbstractLhScheduleTemplate implements LhScheduleExecutor {

    protected final ScheduleValidationHandler validationChain;
    protected final LhScheduleStrategyFactory strategyFactory;

    /**
     * 执行硫化排程标准流程（模板方法）。
     *
     * @param request 排程请求
     * @return 排程响应
     */
    @Override
    public final LhScheduleResponse execute(LhScheduleRequest request) {
        LhScheduleContext context = createContext(request);

        validateAndCleanup(context);      // S4.1
        initBaseData(context);            // S4.2
        adjustAndAggregate(context);      // S4.3
        scheduleContinuationSku(context); // S4.4
        scheduleNewSku(context);          // S4.5
        verifyAndPersist(context);        // S4.6

        return buildResponse(context);
    }

    protected LhScheduleContext createContext(LhScheduleRequest request) {
        LhScheduleContext context = new LhScheduleContext();
        context.setFactoryCode(request.getFactoryCode());
        context.setScheduleDate(request.getScheduleDate());
        context.setValidated(Boolean.FALSE);
        return context;
    }

    /** S4.1 前置校验与数据清理 */
    protected void validateAndCleanup(LhScheduleContext context) {
        if (validationChain != null) {
            validationChain.handle(context);
        }
        context.setValidated(Boolean.TRUE);
    }

    /** S4.2 基础数据初始化 */
    protected abstract void initBaseData(LhScheduleContext context);

    /** S4.3 排程调整与SKU归集 */
    protected abstract void adjustAndAggregate(LhScheduleContext context);

    /** S4.4 续作规格排产 */
    protected abstract void scheduleContinuationSku(LhScheduleContext context);

    /** S4.5 新增规格排产 */
    protected abstract void scheduleNewSku(LhScheduleContext context);

    /** S4.6 结果校验与发布保存 */
    protected abstract void verifyAndPersist(LhScheduleContext context);

    protected LhScheduleResponse buildResponse(LhScheduleContext context) {
        LhScheduleResponse response = new LhScheduleResponse();
        response.setBatchNo(context.getBatchNo());
        response.setReadyToPublish(Boolean.FALSE);
        return response;
    }
}

