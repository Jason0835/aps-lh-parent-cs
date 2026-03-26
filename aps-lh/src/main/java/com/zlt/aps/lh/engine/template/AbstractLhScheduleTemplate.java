package com.zlt.aps.lh.engine.template;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;
import com.zlt.aps.lh.engine.factory.LhScheduleStrategyFactory;
import com.zlt.aps.lh.engine.generator.LhScheduleProcessLogHelper;
import com.zlt.aps.lh.handle.validation.ScheduleValidationException;
import com.zlt.aps.lh.handle.validation.ScheduleValidationHandler;
import lombok.extern.slf4j.Slf4j;

import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：AbstractLhScheduleTemplate.java
 * 描 述：硫化排程标准流程模板（S4.1~S4.6）
 *        定义排程的完整执行步骤，由子类实现各步骤的具体业务逻辑。
 *        模板方法模式确保步骤执行顺序固定、可扩展。
 *
 * @author zlt
 * @date 2026年3月25日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月26日
 * 修 改 人：zlt
 * 修改内容：完善模板方法，集成批次号生成、过程日志、异常处理
 */
@Slf4j
public abstract class AbstractLhScheduleTemplate implements LhScheduleExecutor {

    protected final ScheduleValidationHandler validationChain;
    protected final LhScheduleStrategyFactory strategyFactory;
    protected final LhScheduleProcessLogHelper logHelper;

    private static final SimpleDateFormat BATCH_DATE_FORMAT = new SimpleDateFormat("yyyyMMdd");

    protected AbstractLhScheduleTemplate(ScheduleValidationHandler validationChain,
                                         LhScheduleStrategyFactory strategyFactory) {
        this.validationChain = validationChain;
        this.strategyFactory = strategyFactory;
        this.logHelper = new LhScheduleProcessLogHelper();
    }

    /**
     * 执行硫化排程标准流程（模板方法）
     *
     * @param request 排程请求
     * @return 排程响应
     */
    @Override
    public final LhScheduleResponse execute(LhScheduleRequest request) {
        LhScheduleContext context = createContext(request);

        try {
            logHelper.init(context.getBatchNo());
            logHelper.logScheduleStart(context);

            validateAndCleanup(context);
            logHelper.logValidation(context);

            initBaseData(context);
            logHelper.logBaseDataInit(context);

            adjustAndAggregate(context);
            logHelper.logAdjustAndAggregate(context);

            scheduleContinuationSku(context);
            logHelper.logContinuationSchedule(context);

            scheduleNewSku(context);
            logHelper.logNewSkuSchedule(context);

            verifyAndPersist(context);

            context.setSuccess(true);
            context.setMessage("硫化排程生成成功");
            logHelper.logScheduleEnd(true, context.getMessage());

        } catch (ScheduleValidationException ve) {
            log.warn("硫化排程前置校验失败，批次号={}，原因={}", context.getBatchNo(), ve.getMessage());
            context.setSuccess(false);
            context.setMessage("排程校验失败：" + ve.getMessage());
            logHelper.logError("S4.VALIDATION", ve.getMessage());
            logHelper.logScheduleEnd(false, context.getMessage());
        } catch (Exception e) {
            log.error("硫化排程执行异常，批次号={}", context.getBatchNo(), e);
            context.setSuccess(false);
            context.setMessage("硫化排程执行异常：" + e.getMessage());
            logHelper.logError("S4.ERROR", e.getMessage());
            logHelper.logScheduleEnd(false, context.getMessage());
            // 将过程日志写入上下文后重新抛出，确保@Transactional可回滚
            context.setProcessLogs(logHelper.getLogs());
            throw new RuntimeException("硫化排程执行异常：" + e.getMessage(), e);
        }

        // 将过程日志写入上下文
        context.setProcessLogs(logHelper.getLogs());

        return buildResponse(context);
    }

    /**
     * 创建排程上下文并生成批次号
     */
    protected LhScheduleContext createContext(LhScheduleRequest request) {
        LhScheduleContext context = new LhScheduleContext();
        context.setFactoryCode(request.getFactoryCode());
        context.setScheduleDate(request.getScheduleDate());
        context.setBatchNo(generateBatchNo(request.getScheduleDate()));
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

    /**
     * 构建排程响应
     */
    protected LhScheduleResponse buildResponse(LhScheduleContext context) {
        LhScheduleResponse response = new LhScheduleResponse();
        response.setBatchNo(context.getBatchNo());
        response.setSuccess(context.isSuccess());
        response.setMessage(context.getMessage());
        response.setReadyToPublish(Boolean.FALSE);

        response.setTotalScheduledCount(
                context.getScheduleResults() != null ? context.getScheduleResults().size() : 0);
        response.setTotalUnscheduledCount(
                context.getUnscheduledResults() != null ? context.getUnscheduledResults().size() : 0);
        response.setTotalMouldChangePlanCount(
                context.getMouldChangePlans() != null ? context.getMouldChangePlans().size() : 0);

        return response;
    }

    /**
     * 生成批次号：LHPC+yyyyMMdd+3位流水号
     */
    private String generateBatchNo(Date scheduleDate) {
        String dateStr;
        synchronized (BATCH_DATE_FORMAT) {
            dateStr = BATCH_DATE_FORMAT.format(scheduleDate != null ? scheduleDate : new Date());
        }
        String seqStr = String.format("%03d", (int) (Math.random() * 999) + 1);
        return "LHPC" + dateStr + seqStr;
    }

    protected LhScheduleProcessLogHelper getLogHelper() {
        return logHelper;
    }
}
