package com.zlt.aps.lh.engine.context;

import com.zlt.aps.lh.api.domain.entity.LhMouldChangePlan;
import com.zlt.aps.lh.api.domain.entity.LhScheduleProcessLog;
import com.zlt.aps.lh.api.domain.entity.LhScheduleResult;
import com.zlt.aps.lh.api.domain.entity.LhUnscheduledResult;
import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleContext.java
 * 描 述：硫化排程上下文（单次批次执行期内共享）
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
public class LhScheduleContext implements Serializable {

    private static final long serialVersionUID = 1L;

    /** 分厂编号 */
    private String factoryCode;

    /** 排程日期 */
    private Date scheduleDate;

    /** 自动排程批次号 */
    private String batchNo;

    /** 工单号前缀（按文档：LHGD/CHG等，骨架阶段先留扩展点） */
    private String orderNoPrefix;

    /** 输入快照（骨架阶段使用Map占位，便于后续替换为强类型聚合） */
    private Map<String, Object> inputSnapshot;

    /** 生成的硫化排程结果（T_LH_SCHEDULE_RESULT） */
    private List<LhScheduleResult> scheduleResults = new ArrayList<>();

    /** 生成的未排产结果（T_LH_UNSCHEDULED_RESULT） */
    private List<LhUnscheduledResult> unscheduledResults = new ArrayList<>();

    /** 生成的模具交替计划（T_LH_MOULD_CHANGE_PLAN） */
    private List<LhMouldChangePlan> mouldChangePlans = new ArrayList<>();

    /** 过程日志（T_LH_SCHEDULE_PROCESS_LOG） */
    private List<LhScheduleProcessLog> processLogs = new ArrayList<>();

    /** 校验错误码集合（骨架阶段：由校验链填充） */
    private List<String> validationErrorCodes = new ArrayList<>();

    /** 是否已通过前置校验并进入排程主流程 */
    private Boolean validated;
}

