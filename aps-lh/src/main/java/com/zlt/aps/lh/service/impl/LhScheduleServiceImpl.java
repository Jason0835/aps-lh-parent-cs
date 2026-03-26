package com.zlt.aps.lh.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zlt.aps.lh.api.domain.entity.LhScheduleResult;
import com.zlt.aps.lh.engine.context.LhScheduleContext;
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
import com.zlt.aps.lh.mapper.LhScheduleResultMapper;
import com.zlt.aps.lh.service.ILhParamService;
import com.zlt.aps.lh.service.ILhScheduleDataLoadService;
import com.zlt.aps.lh.service.ILhSchedulePersistService;
import com.zlt.aps.lh.service.ILhScheduleService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleServiceImpl.java
 * 描 述：硫化排程服务实现
 *        编排排程流程的入口，负责：
 *        1. 组装校验链、策略工厂、模板执行器
 *        2. 执行排程流程
 *        3. 持久化排程结果（排程结果/模具交替/未排产/过程日志）
 *        4. 触发下游通知（观察者模式）
 *        5. 提供排程批次查询和MES发布
 *
 * @author zlt
 * @date 2026年3月25日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月26日
 * 修 改 人：zlt
 * 修改内容：完善排程服务，集成数据持久化和通知；新增查询批次、发布MES接口
 */
@Slf4j
@Service
public class LhScheduleServiceImpl implements ILhScheduleService {

    @Autowired
    private ILhParamService paramService;

    @Autowired
    private ILhScheduleDataLoadService dataLoadService;

    @Autowired
    private ILhSchedulePersistService persistService;

    @Autowired
    private LhScheduleResultMapper scheduleResultMapper;

    /** 发布主题（观察者模式） */
    private final SchedulePublishSubject publishSubject;

    public LhScheduleServiceImpl() {
        this.publishSubject = new SchedulePublishSubject();
        this.publishSubject.register(new MesScheduleResultObserver());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LhScheduleResponse generateSchedule(LhScheduleRequest request) {
        log.info("========== 硫化排程开始，分厂={}，排程日期={} ==========",
                request.getFactoryCode(), request.getScheduleDate());

        // 1. 组装校验链
        ScheduleValidationHandler validationChain =
                new ScheduleValidationChainFactory().createDefaultChain();

        // 2. 组装策略工厂
        LhScheduleStrategyFactory strategyFactory = new LhScheduleStrategyFactory();

        // 3. 创建模板执行器（含数据加载、参数服务、持久化服务）
        LhScheduleExecutor template = new DefaultLhScheduleTemplate(
                validationChain, strategyFactory, paramService, dataLoadService, persistService);

        // 4. 装饰器增强：日志
        LhScheduleExecutor executor = new LoggingScheduleTemplateDecorator(template);

        // 5. 执行排程流程（内部已包含持久化）
        LhScheduleResponse response;
        try {
            response = executor.execute(request);
        } catch (Exception e) {
            log.error("硫化排程流程异常，事务将回滚", e);
            throw e;
        }

        log.info("========== 硫化排程完成，批次号={}，成功={} ==========",
                response.getBatchNo(), response.isSuccess());

        return response;
    }

    @Override
    public LhScheduleResponse queryByBatchNo(String batchNo) {
        log.info("查询排程批次：batchNo={}", batchNo);

        LhScheduleResponse response = new LhScheduleResponse();
        response.setBatchNo(batchNo);

        if (batchNo == null || batchNo.trim().isEmpty()) {
            response.setSuccess(false);
            response.setMessage("批次号不能为空");
            return response;
        }

        LambdaQueryWrapper<LhScheduleResult> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LhScheduleResult::getBatchNo, batchNo)
                .eq(LhScheduleResult::getIsDelete, 0);
        List<LhScheduleResult> results = scheduleResultMapper.selectList(wrapper);

        response.setSuccess(true);
        response.setTotalScheduledCount(results != null ? results.size() : 0);
        response.setMessage("查询成功，共" + response.getTotalScheduledCount() + "条排程记录");

        return response;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public LhScheduleResponse publishToMes(String batchNo, String factoryCode) {
        log.info("发布排程到MES：batchNo={}，factoryCode={}", batchNo, factoryCode);

        LhScheduleResponse response = new LhScheduleResponse();
        response.setBatchNo(batchNo);

        if (batchNo == null || batchNo.trim().isEmpty()) {
            response.setSuccess(false);
            response.setMessage("批次号不能为空");
            return response;
        }

        // 查询待发布的排程结果
        LambdaQueryWrapper<LhScheduleResult> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LhScheduleResult::getBatchNo, batchNo)
                .eq(LhScheduleResult::getIsDelete, 0);
        if (factoryCode != null && !factoryCode.trim().isEmpty()) {
            wrapper.eq(LhScheduleResult::getFactoryCode, factoryCode);
        }
        List<LhScheduleResult> results = scheduleResultMapper.selectList(wrapper);

        if (results == null || results.isEmpty()) {
            response.setSuccess(false);
            response.setMessage("未找到批次号[" + batchNo + "]的排程结果");
            return response;
        }

        // 构建发布上下文并通知观察者
        LhScheduleContext publishContext = new LhScheduleContext();
        publishContext.setBatchNo(batchNo);
        publishContext.setFactoryCode(factoryCode);
        publishContext.setScheduleResults(results);
        publishSubject.notifyResultReady(publishContext);

        response.setSuccess(true);
        response.setReadyToPublish(true);
        response.setTotalScheduledCount(results.size());
        response.setMessage("发布请求已提交，共" + results.size() + "条排程结果");

        log.info("排程发布完成，批次号={}，发布记录数={}", batchNo, results.size());
        return response;
    }
}
