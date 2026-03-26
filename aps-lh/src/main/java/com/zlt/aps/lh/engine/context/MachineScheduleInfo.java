package com.zlt.aps.lh.engine.context;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：MachineScheduleInfo.java
 * 描 述：机台排程中间信息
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
public class MachineScheduleInfo implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 机台编号 */
    private String machineCode;
    /** 机台名称 */
    private String machineName;
    /** 机台类型 */
    private String machineType;
    /** 模台数（最大使用模具数量） */
    private int maxMoldNum;
    /** 机台排序号 */
    private int machineOrder;
    /** 是否启用 */
    private boolean enabled;
    /** 寸口下限 */
    private double dimensionMinimum;
    /** 寸口上限 */
    private double dimensionMaximum;
    /** 模套型号 */
    private String mouldSetCode;

    /** 当前在产物料编码 */
    private String currentMaterialCode;
    /** 当前在产物料描述 */
    private String currentMaterialDesc;
    /** 当前在产胎胚代码 */
    private String currentEmbryoCode;
    /** 当前在产规格 */
    private String currentSpecCode;
    /** 当前左右模 */
    private String currentLeftRightMould;
    /** 当前在产的英寸 */
    private String currentProSize;
    /** 当前在产的主花纹 */
    private String currentMainPattern;

    /** 胶囊已使用次数（左） */
    private int capsuleUsageCount;
    /** 胶囊已使用次数（右） */
    private int capsuleUsageCount2;

    /** 当前规格预计结束时间 */
    private Date specEndTime;
    /** 机台可用时间（考虑维保、维修、清洗后的可用开始时间） */
    private Date availableTime;

    /** 各班次已分配的SKU列表 (shiftIndex -> list of materialCodes) */
    private Map<Integer, List<String>> shiftSkuMap = new HashMap<>();
    /** 各班次计划量 (shiftIndex -> total plan qty) */
    private Map<Integer, Integer> shiftPlanQtyMap = new HashMap<>();

    /** 是否有设备保养计划 */
    private boolean hasMaintenancePlan;
    /** 保养计划开始时间 */
    private Date maintenanceStartTime;
    /** 保养计划结束时间 */
    private Date maintenanceEndTime;

    /** 是否有计划性维修 */
    private boolean hasRepairPlan;
    /** 维修开始时间 */
    private Date repairStartTime;
    /** 维修结束时间 */
    private Date repairEndTime;

    /** 是否有干冰清洗计划 */
    private boolean hasDryIceCleanPlan;
    /** 干冰清洗计划时间 */
    private Date dryIceCleanTime;

    /** 是否有喷砂清洗计划 */
    private boolean hasSandBlastCleanPlan;
    /** 喷砂清洗计划时间 */
    private Date sandBlastCleanTime;

    /** 已排的SKU列表，按顺序 */
    private List<SkuOnMachineInfo> scheduledSkuList = new ArrayList<>();

    /** 是否空闲（无在产规格） */
    public boolean isIdle() {
        return currentMaterialCode == null || currentMaterialCode.isEmpty();
    }

    /** 判断机台是否可以生产指定英寸的产品 */
    public boolean canProduceSize(String proSize) {
        if (proSize == null) {
            return false;
        }
        try {
            double size = Double.parseDouble(proSize);
            return size >= dimensionMinimum && size <= dimensionMaximum;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    /**
     * 计算开产时间（综合考虑维保/维修/清洗计划）
     *
     * @param mouldChangeHours 换模含预热时间（小时）
     * @param inspectionHours  首检时间（小时）
     * @param needMouldChange  是否需要换模
     * @return 预计开产时间
     */
    public Date calculateProductionStartTime(double mouldChangeHours, double inspectionHours, boolean needMouldChange) {
        Date latestEnd = specEndTime;

        if (hasMaintenancePlan && maintenanceEndTime != null) {
            if (latestEnd == null || maintenanceEndTime.after(latestEnd)) {
                latestEnd = maintenanceEndTime;
            }
        }
        if (hasRepairPlan && repairEndTime != null) {
            if (latestEnd == null || repairEndTime.after(latestEnd)) {
                latestEnd = repairEndTime;
            }
        }

        if (latestEnd == null) {
            return null;
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(latestEnd);

        if (needMouldChange) {
            cal.add(Calendar.MINUTE, (int) (mouldChangeHours * 60));
            cal.add(Calendar.MINUTE, (int) (inspectionHours * 60));
        }

        return cal.getTime();
    }
}
