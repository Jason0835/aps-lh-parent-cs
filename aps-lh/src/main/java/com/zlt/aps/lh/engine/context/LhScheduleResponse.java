package com.zlt.aps.lh.engine.context;

import lombok.Data;

import java.io.Serializable;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleResponse.java
 * 描 述：硫化排程响应对象
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月26日
 * 修 改 人：zlt
 * 修改内容：增加排程结果统计字段
 */
@Data
public class LhScheduleResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 批次号（规则：LHPC+年月日+3位流水号） */
    private String batchNo;

    /** 是否允许下发MES */
    private Boolean readyToPublish;

    /** 排程是否成功 */
    private boolean success;

    /** 结果消息 */
    private String message;

    /** 已排产SKU总数 */
    private int totalScheduledCount;

    /** 未排产SKU总数 */
    private int totalUnscheduledCount;

    /** 模具交替计划总数 */
    private int totalMouldChangePlanCount;
}
