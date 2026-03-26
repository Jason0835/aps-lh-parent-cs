package com.zlt.aps.lh.service;

import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;

/**
 * 硫化排程服务接口。
 */
public interface ILhScheduleService {

    LhScheduleResponse generateSchedule(LhScheduleRequest request);
}

