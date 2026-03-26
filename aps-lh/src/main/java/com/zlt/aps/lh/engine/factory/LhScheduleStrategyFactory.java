package com.zlt.aps.lh.engine.factory;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.strategy.CapacityCalculateStrategy;
import com.zlt.aps.lh.engine.strategy.ContinuationScheduleStrategy;
import com.zlt.aps.lh.engine.strategy.InspectionBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.MachineMatchStrategy;
import com.zlt.aps.lh.engine.strategy.MouldChangeBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.NewSkuScheduleStrategy;
import com.zlt.aps.lh.engine.strategy.SkuPriorityStrategy;
import com.zlt.aps.lh.engine.strategy.impl.DefaultCapacityCalculateStrategy;
import com.zlt.aps.lh.engine.strategy.impl.DefaultContinuationScheduleStrategy;
import com.zlt.aps.lh.engine.strategy.impl.DefaultInspectionBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.impl.DefaultMachineMatchStrategy;
import com.zlt.aps.lh.engine.strategy.impl.DefaultMouldChangeBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.impl.DefaultNewSkuScheduleStrategy;
import com.zlt.aps.lh.engine.strategy.impl.DefaultSkuPriorityStrategy;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleStrategyFactory.java
 * 描 述：硫化排程策略工厂（统一创建与管理策略对象）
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
public class LhScheduleStrategyFactory {

    public SkuPriorityStrategy getSkuPriorityStrategy(LhScheduleContext context) {
        return new DefaultSkuPriorityStrategy();
    }

    public ContinuationScheduleStrategy getContinuationScheduleStrategy(LhScheduleContext context) {
        return new DefaultContinuationScheduleStrategy();
    }

    public NewSkuScheduleStrategy getNewSkuScheduleStrategy(LhScheduleContext context) {
        return new DefaultNewSkuScheduleStrategy();
    }

    public MachineMatchStrategy getMachineMatchStrategy(LhScheduleContext context) {
        return new DefaultMachineMatchStrategy();
    }

    public MouldChangeBalanceStrategy getMouldChangeBalanceStrategy(LhScheduleContext context) {
        return new DefaultMouldChangeBalanceStrategy();
    }

    public InspectionBalanceStrategy getInspectionBalanceStrategy(LhScheduleContext context) {
        return new DefaultInspectionBalanceStrategy();
    }

    public CapacityCalculateStrategy getCapacityCalculateStrategy(LhScheduleContext context) {
        return new DefaultCapacityCalculateStrategy();
    }
}

