package com.zlt.aps.lh.engine.context;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：SkuScheduleInfo.java
 * 描 述：SKU排程中间信息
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
public class SkuScheduleInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 物料编码 */
    private String materialCode;
    /** 物料描述 */
    private String materialDesc;
    /** 规格代码 */
    private String specCode;
    /** 胎胚代码 */
    private String embryoCode;
    /** 主物料描述(胎胚描述) */
    private String mainMaterialDesc;
    /** 产品结构名称 */
    private String structureName;
    /** 英寸 */
    private String proSize;
    /** 花纹 */
    private String pattern;
    /** 主花纹 */
    private String mainPattern;
    /** 品牌 */
    private String brand;

    /** 月度计划量 */
    private int monthPlanQty;
    /** 已完成合格量 */
    private int completedQty;
    /** 硫化余量 = monthPlanQty - completedQty */
    private int surplusQty;
    /** 硫化时间（秒） */
    private int lhTimeSeconds;
    /** 单模硫化班产 */
    private int singleMouldShiftCapacity;
    /** 使用模数 */
    private int mouldQty;
    /** 日硫化量 */
    private int dailyLhQty;

    /** 是否收尾标记 */
    private boolean endTag;
    /** 收尾剩余可生产班次数 */
    private int endRemainingShifts;

    /** 供应链优先级（1-高优先级 2-周期排产 3-中优先级 4-搭配排产） */
    private int supplyChainPriority;
    /** 是否有发货要求（锁定交期） */
    private boolean hasDeliveryRequirement;
    /** 锁定上机日期 */
    private Date deliveryLockDate;
    /** 延误天数（>0表示延误上机） */
    private int delayDays;
    /** 结构收尾日期 */
    private Date structureEndDate;

    /** 施工阶段 */
    private String constructionStage;
    /** 制造示方书号 */
    private String embryoNo;
    /** 文字示方书号 */
    private String textNo;
    /** 硫化示方书号 */
    private String lhNo;
    /** 排产分类 */
    private String productionType;
    /** 月计划需求版本 */
    private String monthPlanVersion;
    /** 月计划排产版本 */
    private String productionVersion;

    /** 胎胚库存 */
    private int embryoStock;

    /** 可用模具编码列表 */
    private List<String> availableMouldCodes = new ArrayList<>();
    /** 可用硫化机台编码列表 */
    private List<String> availableMachineCodes = new ArrayList<>();

    /** 排程类型 01-续作 02-新增 */
    private String scheduleType;
    /** 已分配的总计划量 */
    private int allocatedTotalQty;
    /** 各班次计划量 */
    private int[] shiftPlanQtyArray = new int[8];

    /** 分配到的机台编码 */
    private String assignedMachineCode;
    /** 是否需要换模 */
    private boolean needMouldChange;
    /** 是否需要换活字块 */
    private boolean needTypeBlockChange;

    /** 计算硫化余量 */
    public void calculateSurplus() {
        this.surplusQty = this.monthPlanQty - this.completedQty;
        if (this.surplusQty < 0) {
            this.surplusQty = 0;
        }
    }

    /**
     * 计算单模硫化班产: (班次时间-非生产时间)/硫化时间 向下取整
     *
     * @param shiftDurationSeconds 班次时长（秒）
     * @param nonProductionSeconds 非生产作业时间（秒）
     * @return 单模硫化班产
     */
    public int calculateShiftCapacity(int shiftDurationSeconds, int nonProductionSeconds) {
        if (this.lhTimeSeconds <= 0) {
            return 0;
        }
        int availableSeconds = shiftDurationSeconds - nonProductionSeconds;
        if (availableSeconds <= 0) {
            return 0;
        }
        return availableSeconds / this.lhTimeSeconds;
    }
}
