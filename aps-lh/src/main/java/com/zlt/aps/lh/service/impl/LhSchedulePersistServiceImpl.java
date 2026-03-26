package com.zlt.aps.lh.service.impl;

import com.zlt.aps.lh.api.domain.entity.LhMouldChangePlan;
import com.zlt.aps.lh.api.domain.entity.LhScheduleProcessLog;
import com.zlt.aps.lh.api.domain.entity.LhScheduleResult;
import com.zlt.aps.lh.api.domain.entity.LhUnscheduledResult;
import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.mapper.LhMouldChangePlanMapper;
import com.zlt.aps.lh.mapper.LhScheduleProcessLogMapper;
import com.zlt.aps.lh.mapper.LhScheduleResultMapper;
import com.zlt.aps.lh.mapper.LhUnscheduledResultMapper;
import com.zlt.aps.lh.service.ILhSchedulePersistService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhSchedulePersistServiceImpl.java
 * 描 述：硫化排程结果持久化服务实现
 *        将排程生成的所有数据批量写入数据库：
 *        - T_LH_SCHEDULE_RESULT（排程结果）
 *        - T_LH_MOULD_CHANGE_PLAN（模具交替计划）
 *        - T_LH_UNSCHEDULED_RESULT（未排产结果）
 *        - T_LH_SCHEDULE_PROCESS_LOG（过程日志）
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Service
@Slf4j
public class LhSchedulePersistServiceImpl implements ILhSchedulePersistService {

    /** 批量插入每批最大条数 */
    private static final int BATCH_SIZE = 500;

    @Autowired
    private LhScheduleResultMapper scheduleResultMapper;

    @Autowired
    private LhMouldChangePlanMapper mouldChangePlanMapper;

    @Autowired
    private LhUnscheduledResultMapper unscheduledResultMapper;

    @Autowired
    private LhScheduleProcessLogMapper processLogMapper;

    @Override
    public void persist(LhScheduleContext context) {
        String batchNo = context.getBatchNo();
        log.info("========== 开始持久化排程结果，批次号={} ==========", batchNo);

        // 1. 保存排程结果
        List<LhScheduleResult> scheduleResults = context.getScheduleResults();
        if (scheduleResults != null && !scheduleResults.isEmpty()) {
            batchInsertScheduleResults(scheduleResults, batchNo);
            log.info("保存排程结果：{}条", scheduleResults.size());
        }

        // 2. 保存模具交替计划
        List<LhMouldChangePlan> mouldChangePlans = context.getMouldChangePlans();
        if (mouldChangePlans != null && !mouldChangePlans.isEmpty()) {
            batchInsertMouldChangePlans(mouldChangePlans, batchNo);
            log.info("保存模具交替计划：{}条", mouldChangePlans.size());
        }

        // 3. 保存未排产结果
        List<LhUnscheduledResult> unscheduledResults = context.getUnscheduledResults();
        if (unscheduledResults != null && !unscheduledResults.isEmpty()) {
            batchInsertUnscheduledResults(unscheduledResults, batchNo);
            log.info("保存未排产结果：{}条", unscheduledResults.size());
        }

        // 4. 保存过程日志
        List<LhScheduleProcessLog> processLogs = context.getProcessLogs();
        if (processLogs != null && !processLogs.isEmpty()) {
            batchInsertProcessLogs(processLogs, batchNo);
            log.info("保存过程日志：{}条", processLogs.size());
        }

        log.info("========== 排程结果持久化完成 ==========");
    }

    @Override
    public void cleanupPreviousBatch(String factoryCode, String batchNo) {
        log.info("清理历史排程数据，分厂={}，批次号={}", factoryCode, batchNo);

        // 逻辑删除同一排程日期的旧排程结果（将IS_DELETE置为1）
        if (batchNo != null && !batchNo.trim().isEmpty()) {
            LhScheduleResult updateResult = new LhScheduleResult();
            updateResult.setIsDelete(1);
            com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<LhScheduleResult> wrapper =
                    new com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper<>();
            wrapper.eq(LhScheduleResult::getFactoryCode, factoryCode)
                    .ne(LhScheduleResult::getBatchNo, batchNo)
                    .eq(LhScheduleResult::getIsDelete, 0);
            int updated = scheduleResultMapper.update(updateResult, wrapper);
            log.info("清理历史排程结果：{}条", updated);
        }
    }

    /**
     * 批量插入排程结果
     */
    private void batchInsertScheduleResults(List<LhScheduleResult> list, String batchNo) {
        Date now = new Date();
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, list.size());
            List<LhScheduleResult> subList = list.subList(i, end);
            for (LhScheduleResult item : subList) {
                if (item.getBatchNo() == null) {
                    item.setBatchNo(batchNo);
                }
                if (item.getCreateTime() == null) {
                    item.setCreateTime(now);
                }
                if (item.getIsDelete() == null) {
                    item.setIsDelete(0);
                }
                scheduleResultMapper.insert(item);
            }
        }
    }

    /**
     * 批量插入模具交替计划
     */
    private void batchInsertMouldChangePlans(List<LhMouldChangePlan> list, String batchNo) {
        Date now = new Date();
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, list.size());
            List<LhMouldChangePlan> subList = list.subList(i, end);
            for (LhMouldChangePlan item : subList) {
                if (item.getBatchNo() == null) {
                    item.setBatchNo(batchNo);
                }
                if (item.getCreateTime() == null) {
                    item.setCreateTime(now);
                }
                if (item.getIsDelete() == null) {
                    item.setIsDelete(0);
                }
                mouldChangePlanMapper.insert(item);
            }
        }
    }

    /**
     * 批量插入未排产结果
     */
    private void batchInsertUnscheduledResults(List<LhUnscheduledResult> list, String batchNo) {
        Date now = new Date();
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, list.size());
            List<LhUnscheduledResult> subList = list.subList(i, end);
            for (LhUnscheduledResult item : subList) {
                if (item.getBatchNo() == null) {
                    item.setBatchNo(batchNo);
                }
                if (item.getCreateTime() == null) {
                    item.setCreateTime(now);
                }
                if (item.getIsDelete() == null) {
                    item.setIsDelete(0);
                }
                unscheduledResultMapper.insert(item);
            }
        }
    }

    /**
     * 批量插入过程日志
     */
    private void batchInsertProcessLogs(List<LhScheduleProcessLog> list, String batchNo) {
        Date now = new Date();
        for (int i = 0; i < list.size(); i += BATCH_SIZE) {
            int end = Math.min(i + BATCH_SIZE, list.size());
            List<LhScheduleProcessLog> subList = list.subList(i, end);
            for (LhScheduleProcessLog item : subList) {
                if (item.getBatchNo() == null) {
                    item.setBatchNo(batchNo);
                }
                if (item.getCreateTime() == null) {
                    item.setCreateTime(now);
                }
                if (item.getIsDelete() == null) {
                    item.setIsDelete(0);
                }
                processLogMapper.insert(item);
            }
        }
    }
}
