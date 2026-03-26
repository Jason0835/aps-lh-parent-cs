package com.zlt.aps.lh.engine.strategy;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * 新增规格排产策略。
 */
public interface NewSkuScheduleStrategy {

    void schedule(
        LhScheduleContext context,
        MachineMatchStrategy machineMatchStrategy,
        MouldChangeBalanceStrategy mouldChangeBalanceStrategy,
        InspectionBalanceStrategy inspectionBalanceStrategy,
        CapacityCalculateStrategy capacityCalculateStrategy
    );
}

