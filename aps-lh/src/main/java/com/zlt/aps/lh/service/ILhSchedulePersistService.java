package com.zlt.aps.lh.service;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：ILhSchedulePersistService.java
 * 描 述：硫化排程结果持久化服务接口
 *        负责将排程上下文中生成的所有结果写入数据库。
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
public interface ILhSchedulePersistService {

    /**
     * 持久化排程结果
     * 包括：排程结果、模具交替计划、未排产结果、过程日志
     *
     * @param context 排程上下文（含待持久化数据）
     */
    void persist(LhScheduleContext context);

    /**
     * 清理指定批次的历史排程数据
     *
     * @param factoryCode  分厂编号
     * @param batchNo      批次号
     */
    void cleanupPreviousBatch(String factoryCode, String batchNo);
}
