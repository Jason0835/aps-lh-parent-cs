package com.zlt.aps.lh.service;

import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：ILhScheduleService.java
 * 描 述：硫化排程服务接口
 *        提供排程生成、批次查询、MES发布三大核心能力
 *
 * @author zlt
 * @date 2026年3月25日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月26日
 * 修 改 人：zlt
 * 修改内容：补充查询批次和发布MES接口
 */
public interface ILhScheduleService {

    /**
     * 生成硫化排程（S4.1~S4.6完整流程）
     *
     * @param request 排程请求（含分厂编号、排程日期）
     * @return 排程响应（含批次号、排程统计等）
     */
    LhScheduleResponse generateSchedule(LhScheduleRequest request);

    /**
     * 根据批次号查询排程结果
     *
     * @param batchNo 批次号
     * @return 排程响应（含统计信息）
     */
    LhScheduleResponse queryByBatchNo(String batchNo);

    /**
     * 发布排程结果到MES
     *
     * @param batchNo     批次号
     * @param factoryCode 分厂编号
     * @return 发布结果响应
     */
    LhScheduleResponse publishToMes(String batchNo, String factoryCode);
}
