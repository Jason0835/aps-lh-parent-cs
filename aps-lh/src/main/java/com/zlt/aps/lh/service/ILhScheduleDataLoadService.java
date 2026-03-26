package com.zlt.aps.lh.service;

import com.zlt.aps.lh.engine.context.LhScheduleContext;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：ILhScheduleDataLoadService.java
 * 描 述：硫化排程基础数据加载服务接口
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月26日
 * 修 改 人：zlt
 * 修改内容：新增
 */
public interface ILhScheduleDataLoadService {

    /**
     * 加载排程所需的全部基础数据到上下文
     *
     * @param context 排程上下文
     */
    void loadAllBaseData(LhScheduleContext context);
}
