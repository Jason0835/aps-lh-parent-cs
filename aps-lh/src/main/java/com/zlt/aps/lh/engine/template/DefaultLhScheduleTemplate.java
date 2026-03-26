package com.zlt.aps.lh.engine.template;

import com.zlt.aps.lh.api.domain.entity.LhMouldChangePlan;
import com.zlt.aps.lh.api.domain.entity.LhScheduleResult;
import com.zlt.aps.lh.api.domain.entity.LhUnscheduledResult;
import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.MachineScheduleInfo;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.engine.context.SkuScheduleInfo;
import com.zlt.aps.lh.engine.factory.LhScheduleStrategyFactory;
import com.zlt.aps.lh.engine.generator.LhMouldChangePlanGenerator;
import com.zlt.aps.lh.engine.generator.LhScheduleResultGenerator;
import com.zlt.aps.lh.engine.generator.LhUnscheduledResultGenerator;
import com.zlt.aps.lh.engine.strategy.CapacityCalculateStrategy;
import com.zlt.aps.lh.engine.strategy.ContinuationScheduleStrategy;
import com.zlt.aps.lh.engine.strategy.InspectionBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.MachineMatchStrategy;
import com.zlt.aps.lh.engine.strategy.MouldChangeBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.NewSkuScheduleStrategy;
import com.zlt.aps.lh.engine.strategy.SkuPriorityStrategy;
import com.zlt.aps.lh.handle.validation.ScheduleValidationHandler;
import com.zlt.aps.lh.service.ILhParamService;
import com.zlt.aps.lh.service.ILhScheduleDataLoadService;
import com.zlt.aps.lh.service.ILhSchedulePersistService;
import lombok.extern.slf4j.Slf4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：DefaultLhScheduleTemplate.java
 * 描 述：硫化排程默认模板实现
 *        实现S4.1~S4.6完整排程流程：
 *        S4.1 前置校验与数据清理
 *        S4.2 基础数据初始化（参数加载 + 数据加载）
 *        S4.3 排程调整与SKU归集（优先级排序 + 收尾标注）
 *        S4.4 续作规格排产（延续生产 → 续作收尾）
 *        S4.5 新增规格排产（机台匹配 → 换模均衡 → 首检均衡 → 计划量分配）
 *        S4.6 结果校验与发布保存（生成排程结果 + 模具交替计划 + 未排产结果）
 *
 * @author zlt
 * @date 2026年3月25日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月26日
 * 修 改 人：zlt
 * 修改内容：实现完整的S4.1-S4.6排程业务逻辑
 */
@Slf4j
public class DefaultLhScheduleTemplate extends AbstractLhScheduleTemplate {

    private final ILhParamService paramService;
    private final ILhScheduleDataLoadService dataLoadService;
    private final ILhSchedulePersistService persistService;

    private final LhScheduleResultGenerator resultGenerator = new LhScheduleResultGenerator();
    private final LhMouldChangePlanGenerator mouldChangePlanGenerator = new LhMouldChangePlanGenerator();
    private final LhUnscheduledResultGenerator unscheduledResultGenerator = new LhUnscheduledResultGenerator();

    public DefaultLhScheduleTemplate(ScheduleValidationHandler validationChain,
                                     LhScheduleStrategyFactory strategyFactory,
                                     ILhParamService paramService,
                                     ILhScheduleDataLoadService dataLoadService,
                                     ILhSchedulePersistService persistService) {
        super(validationChain, strategyFactory);
        this.paramService = paramService;
        this.dataLoadService = dataLoadService;
        this.persistService = persistService;
    }

    /**
     * S4.2 基础数据初始化
     * 1. 加载硫化参数配置 → 初始化班次定义
     * 2. 加载全部基础数据 → 构建机台Map、SKU Map、结构分组
     */
    @Override
    protected void initBaseData(LhScheduleContext context) {
        log.info("===== S4.2 基础数据初始化 =====");

        // 加载参数配置，初始化班次
        ScheduleShiftConfig shiftConfig = paramService.loadShiftConfig(
                context.getFactoryCode(), context.getScheduleDate());
        context.setShiftConfig(shiftConfig);
        log.info("班次配置加载完成，总班次数={}", shiftConfig.getTotalShiftCount());

        // 加载全部基础数据
        dataLoadService.loadAllBaseData(context);
    }

    /**
     * S4.3 排程调整与SKU归集
     * 1. 初始化续作信息（根据MES在机列表）
     * 2. 计算每个SKU的硫化余量
     * 3. 标注收尾（3天内可收尾）
     * 4. 按优先级排序
     */
    @Override
    protected void adjustAndAggregate(LhScheduleContext context) {
        log.info("===== S4.3 排程调整与SKU归集 =====");

        Map<String, MachineScheduleInfo> machineMap = context.getMachineInfoMap();
        Map<String, SkuScheduleInfo> skuMap = context.getSkuInfoMap();

        if (machineMap == null || skuMap == null) {
            log.warn("机台信息或SKU信息为空，无法执行排程调整");
            return;
        }

        // 初始化续作列表：从机台在产信息中提取续作SKU
        List<SkuScheduleInfo> continuationList = new ArrayList<>();
        for (MachineScheduleInfo machine : machineMap.values()) {
            String currentMaterial = machine.getCurrentMaterialCode();
            if (currentMaterial != null && !currentMaterial.isEmpty()) {
                SkuScheduleInfo sku = skuMap.get(currentMaterial);
                if (sku != null && sku.getSurplusQty() > 0) {
                    sku.setScheduleType("01");
                    sku.setAssignedMachineCode(machine.getMachineCode());
                    continuationList.add(sku);
                }
            }
        }
        context.setContinuationSkuList(continuationList);
        log.info("初始化续作SKU：{}个", continuationList.size());

        // 按优先级对剩余待排SKU排序，筛入newSkuList
        SkuPriorityStrategy priorityStrategy = strategyFactory.getSkuPriorityStrategy(context);
        priorityStrategy.sort(context);
        log.info("SKU优先级排序完成，新增候选SKU：{}个",
                context.getNewSkuList() != null ? context.getNewSkuList().size() : 0);
    }

    /**
     * S4.4 续作规格排产
     * 优先安排当前机台正在生产的SKU延续生产，计算收尾标注
     */
    @Override
    protected void scheduleContinuationSku(LhScheduleContext context) {
        log.info("===== S4.4 续作规格排产 =====");

        ContinuationScheduleStrategy continuationStrategy =
                strategyFactory.getContinuationScheduleStrategy(context);
        CapacityCalculateStrategy capacityStrategy =
                strategyFactory.getCapacityCalculateStrategy(context);

        continuationStrategy.schedule(context, capacityStrategy);
    }

    /**
     * S4.5 新增规格排产
     * 为新增SKU匹配机台、分配计划量，并执行换模均衡和首检均衡
     */
    @Override
    protected void scheduleNewSku(LhScheduleContext context) {
        log.info("===== S4.5 新增规格排产 =====");

        NewSkuScheduleStrategy newSkuStrategy =
                strategyFactory.getNewSkuScheduleStrategy(context);
        MachineMatchStrategy machineMatchStrategy =
                strategyFactory.getMachineMatchStrategy(context);
        MouldChangeBalanceStrategy mouldChangeStrategy =
                strategyFactory.getMouldChangeBalanceStrategy(context);
        InspectionBalanceStrategy inspectionStrategy =
                strategyFactory.getInspectionBalanceStrategy(context);
        CapacityCalculateStrategy capacityStrategy =
                strategyFactory.getCapacityCalculateStrategy(context);

        newSkuStrategy.schedule(context, machineMatchStrategy,
                mouldChangeStrategy, inspectionStrategy, capacityStrategy);
    }

    /**
     * S4.6 结果校验与发布保存
     * 1. 生成硫化排程结果（LhScheduleResult）
     * 2. 生成模具交替计划（LhMouldChangePlan）
     * 3. 生成未排产结果（LhUnscheduledResult）
     * 4. 记录结果日志
     */
    @Override
    protected void verifyAndPersist(LhScheduleContext context) {
        log.info("===== S4.6 结果校验与发布保存 =====");

        // 生成排程结果
        List<LhScheduleResult> scheduleResults = resultGenerator.generate(context);
        context.setScheduleResults(scheduleResults);

        // 生成模具交替计划
        List<LhMouldChangePlan> mouldChangePlans = mouldChangePlanGenerator.generate(context);
        context.setMouldChangePlans(mouldChangePlans);

        // 生成未排产结果
        List<LhUnscheduledResult> unscheduledResults = unscheduledResultGenerator.generate(context);
        context.setUnscheduledResults(unscheduledResults);

        // 记录日志
        getLogHelper().logVerifyAndPersist(
                scheduleResults.size(), unscheduledResults.size(), mouldChangePlans.size());

        // 清理同批次历史数据后持久化
        if (persistService != null) {
            persistService.cleanupPreviousBatch(context.getFactoryCode(), context.getBatchNo());
            persistService.persist(context);
        }

        log.info("S4.6完成：排程结果={}条，模具交替计划={}条，未排产结果={}条",
                scheduleResults.size(), mouldChangePlans.size(), unscheduledResults.size());
    }
}
