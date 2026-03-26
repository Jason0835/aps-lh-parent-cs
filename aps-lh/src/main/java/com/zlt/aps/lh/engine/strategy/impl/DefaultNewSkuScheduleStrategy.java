package com.zlt.aps.lh.engine.strategy.impl;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.strategy.CapacityCalculateStrategy;
import com.zlt.aps.lh.engine.strategy.InspectionBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.MachineMatchStrategy;
import com.zlt.aps.lh.engine.strategy.MouldChangeBalanceStrategy;
import com.zlt.aps.lh.engine.strategy.NewSkuScheduleStrategy;

/**
 * 默认新增规格排产策略（骨架实现）。
 */
public class DefaultNewSkuScheduleStrategy implements NewSkuScheduleStrategy {

    @Override
    public void schedule(
        LhScheduleContext context,
        MachineMatchStrategy machineMatchStrategy,
        MouldChangeBalanceStrategy mouldChangeBalanceStrategy,
        InspectionBalanceStrategy inspectionBalanceStrategy,
        CapacityCalculateStrategy capacityCalculateStrategy
    ) {
        if (machineMatchStrategy != null) {
            machineMatchStrategy.match(context);
        }
        if (mouldChangeBalanceStrategy != null) {
            mouldChangeBalanceStrategy.balance(context);
        }
        if (inspectionBalanceStrategy != null) {
            inspectionBalanceStrategy.balance(context);
        }
        if (capacityCalculateStrategy != null) {
            capacityCalculateStrategy.calculate(context);
        }
        // 骨架阶段：不实现新增SKU排产细节，预留扩展点
    }
}

