package com.zlt.aps.lh.engine.context;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：SkuOnMachineInfo.java
 * 描 述：机台上的SKU排程信息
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
@Data
public class SkuOnMachineInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 物料编码 */
    private String materialCode;
    /** 物料描述 */
    private String materialDesc;
    /** 规格代码 */
    private String specCode;
    /** 排程类型 01-续作 02-新增 */
    private String scheduleType;
    /** 是否收尾 */
    private boolean isEnd;
    /** 是否换模 */
    private boolean isMouldChange;
    /** 是否换活字块 */
    private boolean isTypeBlockChange;
    /** 上机时间 */
    private Date onMachineTime;
    /** 预计结束时间 */
    private Date expectedEndTime;
    /** 开始班次序号 */
    private int startShiftIndex;
    /** 结束班次序号 */
    private int endShiftIndex;
    /** 总计划量 */
    private int totalPlanQty;
    /** 各班次分配量（8个元素） */
    private int[] shiftPlanQtyArray = new int[8];
    /** 使用模数 */
    private int mouldQty;
    /** 模具号 */
    private String mouldCode;
    /** 左右模 */
    private String leftRightMould;
}
