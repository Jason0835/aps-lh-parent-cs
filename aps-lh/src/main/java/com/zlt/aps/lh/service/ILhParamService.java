package com.zlt.aps.lh.service;

import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;

import java.util.Date;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：ILhParamService.java
 * 描 述：硫化参数服务接口，负责加载和缓存LhParams参数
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
public interface ILhParamService {

    /**
     * 根据参数代码获取参数值
     *
     * @param factoryCode 分厂编号
     * @param paramCode   参数代码
     * @return 参数值，不存在时返回null
     */
    String getParamValue(String factoryCode, String paramCode);

    /**
     * 根据参数代码获取整数参数值
     *
     * @param factoryCode  分厂编号
     * @param paramCode    参数代码
     * @param defaultValue 默认值
     * @return 参数值，解析失败时返回默认值
     */
    int getIntParam(String factoryCode, String paramCode, int defaultValue);

    /**
     * 根据参数代码获取浮点参数值
     *
     * @param factoryCode  分厂编号
     * @param paramCode    参数代码
     * @param defaultValue 默认值
     * @return 参数值，解析失败时返回默认值
     */
    double getDoubleParam(String factoryCode, String paramCode, double defaultValue);

    /**
     * 加载班次配置到ScheduleShiftConfig
     *
     * @param factoryCode  分厂编号
     * @param scheduleDate 排程日期
     * @return 初始化完成的班次配置
     */
    ScheduleShiftConfig loadShiftConfig(String factoryCode, Date scheduleDate);
}
