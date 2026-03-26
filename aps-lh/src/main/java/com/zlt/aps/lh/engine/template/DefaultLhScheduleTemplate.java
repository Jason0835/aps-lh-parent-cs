package com.zlt.aps.lh.engine.template;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.factory.LhScheduleStrategyFactory;
import com.zlt.aps.lh.engine.strategy.CapacityCalculateStrategy;
import com.zlt.aps.lh.engine.strategy.ContinuationScheduleStrategy;
import com.zlt.aps.lh.engine.strategy.InspectionBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.MachineMatchStrategy;
import com.zlt.aps.lh.engine.strategy.MouldChangeBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.NewSkuScheduleStrategy;
import com.zlt.aps.lh.engine.strategy.SkuPriorityStrategy;
import com.zlt.aps.lh.handle.validation.ScheduleValidationHandler;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：DefaultLhScheduleTemplate.java
 * 描 述：硫化排程默认模板实现（仅骨架，不含详细业务逻辑）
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
public class DefaultLhScheduleTemplate extends AbstractLhScheduleTemplate {

    public DefaultLhScheduleTemplate(
        ScheduleValidationHandler validationChain,
        LhScheduleStrategyFactory strategyFactory
    ) {
        super(validationChain, strategyFactory);
    }

    @Override
    protected void initBaseData(LhScheduleContext context) {
        // 骨架阶段：仅预留扩展点，由基础数据加载策略/仓储在后续实现
    }

    @Override
    protected void adjustAndAggregate(LhScheduleContext context) {
        // 关键扩展点：前日完成量调整 + SKU按结构归集 + 收尾标注
        SkuPriorityStrategy skuPriorityStrategy = strategyFactory.getSkuPriorityStrategy(context);
        skuPriorityStrategy.sort(context);
    }

    @Override
    protected void scheduleContinuationSku(LhScheduleContext context) {
        ContinuationScheduleStrategy continuationScheduleStrategy = strategyFactory.getContinuationScheduleStrategy(context);
        CapacityCalculateStrategy capacityCalculateStrategy = strategyFactory.getCapacityCalculateStrategy(context);
        continuationScheduleStrategy.schedule(context, capacityCalculateStrategy);
    }

    @Override
    protected void scheduleNewSku(LhScheduleContext context) {
        NewSkuScheduleStrategy newSkuScheduleStrategy = strategyFactory.getNewSkuScheduleStrategy(context);
        MachineMatchStrategy machineMatchStrategy = strategyFactory.getMachineMatchStrategy(context);
        MouldChangeBalanceStrategy mouldChangeBalanceStrategy = strategyFactory.getMouldChangeBalanceStrategy(context);
        InspectionBalanceStrategy inspectionBalanceStrategy = strategyFactory.getInspectionBalanceStrategy(context);
        CapacityCalculateStrategy capacityCalculateStrategy = strategyFactory.getCapacityCalculateStrategy(context);

        newSkuScheduleStrategy.schedule(
            context,
            machineMatchStrategy,
            mouldChangeBalanceStrategy,
            inspectionBalanceStrategy,
            capacityCalculateStrategy
        );
    }

    @Override
    protected void verifyAndPersist(LhScheduleContext context) {
        // 关键扩展点：后置校验、生成模具交替计划、保存排程结果（状态：未发布）
    }
}

