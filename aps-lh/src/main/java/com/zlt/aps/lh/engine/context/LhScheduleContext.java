package com.zlt.aps.lh.engine.context;

import com.zlt.aps.lh.api.domain.entity.*;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleContext.java
 * 描 述：硫化排程上下文（单次批次执行期内共享）
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月26日
 * 修 改 人：zlt
 * 修改内容：扩展排程上下文，增加全部基础数据与中间数据字段
 */
@Data
public class LhScheduleContext implements Serializable {

    private static final long serialVersionUID = 1L;

    // ==================== 基本参数 ====================

    /** 分厂编号 */
    private String factoryCode;

    /** 排程日期 */
    private Date scheduleDate;

    /** 自动排程批次号 */
    private String batchNo;

    /** 工单号前缀 */
    private String orderNoPrefix;

    /** 月计划需求版本 */
    private String monthPlanVersion;

    /** 月计划排产版本 */
    private String productionVersion;

    // ==================== 班次配置 ====================

    /** 班次配置（含换模/首检/不换模时间段等参数） */
    private ScheduleShiftConfig shiftConfig;

    // ==================== 原始基础数据列表 ====================

    /** 工作日历数据 */
    private List<MdmWorkCalendar> workCalendarList = new ArrayList<>();

    /** 硫化机台信息（启用状态） */
    private List<LhMachineInfo> machineInfoList = new ArrayList<>();

    /** MES在机信息 */
    private List<MdmLhMachineOnlineInfo> mesOnlineInfoList = new ArrayList<>();

    /** 月度排产计划 */
    private List<FactoryMonthPlanProductionFinalResult> monthPlanList = new ArrayList<>();

    /** SKU与模具关系 */
    private List<MdmSkuMouldRel> skuMouldRelList = new ArrayList<>();

    /** SKU日硫化产能 */
    private List<MdmSkuLhCapacity> skuLhCapacityList = new ArrayList<>();

    /** 设备计划停机 */
    private List<MdmDevicePlanShut> devicePlanShutList = new ArrayList<>();

    /** 模具清洗计划 */
    private List<LhCleaningPlan> cleaningPlanList = new ArrayList<>();

    /** 设备保养计划 */
    private List<MdmDevMaintenancePlan> maintenancePlanList = new ArrayList<>();

    /** 胶囊已使用次数 */
    private List<MdmLhRepairCapsule> capsuleUsageList = new ArrayList<>();

    /** 硫化定点机台 */
    private List<LhSpecifyMachine> specifyMachineList = new ArrayList<>();

    /** 月底计划余量 */
    private List<MdmMonthSurplus> monthSurplusList = new ArrayList<>();

    /** 各班次完成量（前日） */
    private List<LhShiftFinishQty> shiftFinishQtyList = new ArrayList<>();

    /** 前日排程结果 */
    private List<LhScheduleResult> previousScheduleResults = new ArrayList<>();

    // ==================== 排程中间数据 ====================

    /** 机台排程信息Map（key: machineCode） */
    private Map<String, MachineScheduleInfo> machineInfoMap = new HashMap<>();

    /** SKU排程信息Map（key: materialCode） */
    private Map<String, SkuScheduleInfo> skuInfoMap = new HashMap<>();

    /** 结构-SKU分组（key: structureName, value: materialCode列表） */
    private Map<String, List<String>> structureSkuMap = new HashMap<>();

    /** 续作SKU列表 */
    private List<SkuScheduleInfo> continuationSkuList = new ArrayList<>();

    /** 新增SKU列表 */
    private List<SkuScheduleInfo> newSkuList = new ArrayList<>();

    /** 未排产SKU列表 */
    private List<SkuScheduleInfo> unscheduledSkuList = new ArrayList<>();

    /** 每日换模次数统计（key: yyyy-MM-dd, value: 当日换模总次数） */
    private Map<String, Integer> dailyMouldChangeCountMap = new HashMap<>();

    /** 每日各班换模次数（key: yyyy-MM-dd, value: [早班次数, 中班次数]） */
    private Map<String, int[]> dailyShiftMouldChangeMap = new HashMap<>();

    // ==================== 输出结果 ====================

    /** 生成的硫化排程结果（T_LH_SCHEDULE_RESULT） */
    private List<LhScheduleResult> scheduleResults = new ArrayList<>();

    /** 生成的未排产结果（T_LH_UNSCHEDULED_RESULT） */
    private List<LhUnscheduledResult> unscheduledResults = new ArrayList<>();

    /** 生成的模具交替计划（T_LH_MOULD_CHANGE_PLAN） */
    private List<LhMouldChangePlan> mouldChangePlans = new ArrayList<>();

    /** 过程日志（T_LH_SCHEDULE_PROCESS_LOG） */
    private List<LhScheduleProcessLog> processLogs = new ArrayList<>();

    /** 校验错误码集合 */
    private List<String> validationErrorCodes = new ArrayList<>();

    /** 是否已通过前置校验并进入排程主流程 */
    private Boolean validated;

    /** 排程是否成功 */
    private boolean success;

    /** 排程结果消息 */
    private String message;

    /** 输入快照（兼容扩展） */
    private Map<String, Object> inputSnapshot;
}
