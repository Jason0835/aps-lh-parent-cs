package com.zlt.aps.lh.engine.context;

import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：ShiftDefinition.java
 * 描 述：班次定义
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
public class ShiftDefinition implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 班次序号（1-8） */
    private int shiftIndex;
    /** 班次名称（如：T日早班、T+1日夜班） */
    private String shiftName;
    /** 班次类型：NIGHT/MORNING/AFTERNOON */
    private String shiftType;
    /** 班次开始时间 */
    private Date startTime;
    /** 班次结束时间 */
    private Date endTime;
    /** 日期偏移（0=T日, 1=T+1日, 2=T+2日） */
    private int dayOffset;
    /** 班次日期（不含时间部分） */
    private Date shiftDate;

    public static final String TYPE_NIGHT = "NIGHT";
    public static final String TYPE_MORNING = "MORNING";
    public static final String TYPE_AFTERNOON = "AFTERNOON";

    /** 判断是否为夜班 */
    public boolean isNightShift() {
        return TYPE_NIGHT.equals(shiftType);
    }

    /** 判断是否为早班 */
    public boolean isMorningShift() {
        return TYPE_MORNING.equals(shiftType);
    }

    /** 判断是否为中班 */
    public boolean isAfternoonShift() {
        return TYPE_AFTERNOON.equals(shiftType);
    }

    /** 判断指定时间是否在此班次内 */
    public boolean contains(Date time) {
        if (time == null || startTime == null || endTime == null) {
            return false;
        }
        return !time.before(startTime) && time.before(endTime);
    }

    /** 获取班次时长（秒） */
    public long getDurationSeconds() {
        if (startTime == null || endTime == null) {
            return 0;
        }
        return (endTime.getTime() - startTime.getTime()) / 1000;
    }
}
