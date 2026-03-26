package com.zlt.aps.lh.engine.generator;

import com.zlt.aps.lh.api.domain.entity.LhScheduleProcessLog;
import com.zlt.aps.lh.engine.context.LhScheduleContext;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleProcessLogHelper.java
 * 描 述：硫化排程过程日志辅助类
 *        在排程各个阶段中记录关键操作和结果信息，
 *        生成LhScheduleProcessLog实体列表用于持久化存储。
 *        包含排程各步骤的起止、关键参数、异常信息等。
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class LhScheduleProcessLogHelper {

    /** 日志集合（在排程流程中累积收集） */
    private final List<LhScheduleProcessLog> logs = new ArrayList<>();

    /** 当前批次号 */
    private String batchNo;

    /** 日志序号自增 */
    private int logSeq = 1;

    /**
     * 初始化日志助手
     *
     * @param batchNo 排程批次号
     */
    public void init(String batchNo) {
        this.batchNo = batchNo;
        this.logs.clear();
        this.logSeq = 1;
    }

    /**
     * 记录排程步骤日志
     *
     * @param stepCode 步骤编码（如S4.1、S4.2等）
     * @param title    步骤标题
     * @param detail   日志详细内容
     */
    public void logStep(String stepCode, String title, String detail) {
        LhScheduleProcessLog logEntry = new LhScheduleProcessLog();
        logEntry.setBatchNo(batchNo);
        logEntry.setOrderNo(String.format("LOG%05d", logSeq++));
        logEntry.setBusiCode(stepCode);
        logEntry.setTitle(title);
        logEntry.setLogDetail(detail);
        logEntry.setIsDelete(0);
        logs.add(logEntry);
    }

    /**
     * 记录排程开始日志
     *
     * @param context 排程上下文
     */
    public void logScheduleStart(LhScheduleContext context) {
        String detail = String.format("排程开始，分厂=%s，排程日期=%s",
                context.getFactoryCode(),
                context.getScheduleDate());
        logStep("S4.0", "排程初始化", detail);
    }

    /**
     * 记录前置校验结果
     *
     * @param context 排程上下文
     */
    public void logValidation(LhScheduleContext context) {
        List<String> errors = context.getValidationErrorCodes();
        if (errors == null || errors.isEmpty()) {
            logStep("S4.1", "前置校验与数据清理", "前置校验通过");
        } else {
            logStep("S4.1", "前置校验与数据清理",
                    "前置校验发现问题：" + String.join("；", errors));
        }
    }

    /**
     * 记录基础数据加载结果
     *
     * @param context 排程上下文
     */
    public void logBaseDataInit(LhScheduleContext context) {
        String detail = String.format(
                "基础数据加载完成：机台数=%d，SKU数=%d，月计划数=%d，模具关系数=%d",
                context.getMachineInfoMap() != null ? context.getMachineInfoMap().size() : 0,
                context.getSkuInfoMap() != null ? context.getSkuInfoMap().size() : 0,
                context.getMonthPlanList() != null ? context.getMonthPlanList().size() : 0,
                context.getSkuMouldRelList() != null ? context.getSkuMouldRelList().size() : 0
        );
        logStep("S4.2", "基础数据初始化", detail);
    }

    /**
     * 记录排程调整与SKU归集结果
     *
     * @param context 排程上下文
     */
    public void logAdjustAndAggregate(LhScheduleContext context) {
        String detail = String.format(
                "排程调整与SKU归集完成：结构分组数=%d，续作SKU数=%d，新增SKU数=%d",
                context.getStructureSkuMap() != null ? context.getStructureSkuMap().size() : 0,
                context.getContinuationSkuList() != null ? context.getContinuationSkuList().size() : 0,
                context.getNewSkuList() != null ? context.getNewSkuList().size() : 0
        );
        logStep("S4.3", "排程调整与SKU归集", detail);
    }

    /**
     * 记录续作排产结果
     *
     * @param context 排程上下文
     */
    public void logContinuationSchedule(LhScheduleContext context) {
        int count = context.getContinuationSkuList() != null ? context.getContinuationSkuList().size() : 0;
        logStep("S4.4", "续作规格排产", String.format("续作排产完成，续作SKU数=%d", count));
    }

    /**
     * 记录新增排产结果
     *
     * @param context 排程上下文
     */
    public void logNewSkuSchedule(LhScheduleContext context) {
        int newCount = context.getNewSkuList() != null ? context.getNewSkuList().size() : 0;
        int unscheduledCount = context.getUnscheduledSkuList() != null ? context.getUnscheduledSkuList().size() : 0;
        logStep("S4.5", "新增规格排产",
                String.format("新增排产完成，新增SKU数=%d，未排产SKU数=%d", newCount, unscheduledCount));
    }

    /**
     * 记录结果校验与保存
     *
     * @param scheduleResultCount     排程结果数
     * @param unscheduledResultCount  未排产数
     * @param mouldChangePlanCount    模具交替计划数
     */
    public void logVerifyAndPersist(int scheduleResultCount, int unscheduledResultCount,
                                    int mouldChangePlanCount) {
        String detail = String.format(
                "结果生成完成：排程结果=%d条，未排产结果=%d条，模具交替计划=%d条",
                scheduleResultCount, unscheduledResultCount, mouldChangePlanCount
        );
        logStep("S4.6", "结果校验与发布保存", detail);
    }

    /**
     * 记录排程完成
     *
     * @param success 是否成功
     * @param message 结果消息
     */
    public void logScheduleEnd(boolean success, String message) {
        logStep("S4.END", "排程完成",
                String.format("排程%s：%s", success ? "成功" : "失败", message));
    }

    /**
     * 记录异常日志
     *
     * @param stepCode 步骤编码
     * @param error    异常信息
     */
    public void logError(String stepCode, String error) {
        logStep(stepCode, "异常", error);
    }

    /**
     * 获取所有累积的日志
     *
     * @return 日志列表
     */
    public List<LhScheduleProcessLog> getLogs() {
        return new ArrayList<>(logs);
    }

    /**
     * 清空日志
     */
    public void clear() {
        logs.clear();
        logSeq = 1;
    }
}
