package com.zlt.aps.lh.engine.context;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleRequest.java
 * 描 述：硫化排程请求对象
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
@Data
public class LhScheduleRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 分厂编号 */
    private String factoryCode;

    /** 排程日期（业务默认T+2，可由调用方指定） */
    private Date scheduleDate;

    /** 数据来源：0-自动排程；1-插单；2-导入 */
    private String dataSource;
}

