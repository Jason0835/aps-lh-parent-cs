package com.zlt.aps.lh.engine.context;

import lombok.Data;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：ScheduleShiftConfig.java
 * 描 述：班次配置类（单次排程覆盖8个班次，跨3天：T日/T+1日/T+2日）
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
public class ScheduleShiftConfig implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 排程覆盖的总班次数（默认8个班） */
    private int totalShiftCount = 8;

    /** 班次定义列表，按时间顺序排列 */
    private List<ShiftDefinition> shiftDefinitions = new ArrayList<>();

    /** 每日换模上限（默认15） */
    private int dailyMouldChangeLimit = 15;
    /** 早班换模上限（默认8） */
    private int morningMouldChangeLimit = 8;
    /** 中班换模上限（默认7） */
    private int afternoonMouldChangeLimit = 7;
    /** 夜班换模上限（默认0，不允许换模） */
    private int nightMouldChangeLimit = 0;

    /** 换模含预热时间（小时，默认4） */
    private double mouldChangePreheatingHours = 4.0;
    /** 首检时间（小时，默认1） */
    private double inspectionTimeHours = 1.0;
    /** 换模含预热+其他时间（小时，默认8，含等待） */
    private double mouldChangeTotalHours = 8.0;

    /** 收尾判定天数（默认3天内可收尾） */
    private int endJudgeDays = 3;
    /** 结构收尾判定天数（默认5天） */
    private int structureEndJudgeDays = 5;

    /** 每班首检上限（默认5台） */
    private int shiftInspectionLimit = 5;

    /** 收尾时间容差（分钟，默认20，用于机台匹配） */
    private int endTimeToleranceMinutes = 20;

    /** 不换模时间段起始小时（默认20:00） */
    private int noChangeStartHour = 20;
    /** 不换模时间段结束小时（默认6:00） */
    private int noChangeEndHour = 6;

    /** 干冰清洗每天上限（默认3台） */
    private int dailyDryIceCleanLimit = 3;
    /** 喷砂清洗每天上限（默认1台） */
    private int dailySandBlastCleanLimit = 1;

    /** 班次时长（秒，默认8小时=28800秒） */
    private int shiftDurationSeconds = 28800;

    /** 非生产作业时间（秒，包含就餐、点检等） */
    private int nonProductionTimeSeconds = 0;

    /**
     * 根据排程日期初始化默认8个班次定义
     * <pre>
     * Shift 1: T日   早班 06:00-14:00
     * Shift 2: T日   中班 14:00-22:00
     * Shift 3: T+1日 夜班 22:00-06:00（跨天：T日22:00 → T+1日06:00）
     * Shift 4: T+1日 早班 06:00-14:00
     * Shift 5: T+1日 中班 14:00-22:00
     * Shift 6: T+2日 夜班 22:00-06:00（跨天：T+1日22:00 → T+2日06:00）
     * Shift 7: T+2日 早班 06:00-14:00
     * Shift 8: T+2日 中班 14:00-22:00
     * </pre>
     *
     * @param scheduleDate 排程日期（T日）
     */
    public void initDefaultShifts(Date scheduleDate) {
        shiftDefinitions.clear();
        if (scheduleDate == null) {
            return;
        }

        Calendar cal = Calendar.getInstance();
        cal.setTime(scheduleDate);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);

        Date tDay = cal.getTime();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        Date t1Day = cal.getTime();
        cal.add(Calendar.DAY_OF_MONTH, 1);
        Date t2Day = cal.getTime();

        // Shift 1: T日 早班 06:00-14:00 (dayOffset=0)
        shiftDefinitions.add(buildShift(1, "T日早班", ShiftDefinition.TYPE_MORNING, tDay, 6, 14, 0, tDay));

        // Shift 2: T日 中班 14:00-22:00 (dayOffset=0)
        shiftDefinitions.add(buildShift(2, "T日中班", ShiftDefinition.TYPE_AFTERNOON, tDay, 14, 22, 0, tDay));

        // Shift 3: T+1日 夜班 22:00-06:00 (start=T日22:00, end=T+1日06:00, dayOffset=1)
        shiftDefinitions.add(buildNightShift(3, "T+1日夜班", tDay, t1Day, 1, t1Day));

        // Shift 4: T+1日 早班 06:00-14:00 (dayOffset=1)
        shiftDefinitions.add(buildShift(4, "T+1日早班", ShiftDefinition.TYPE_MORNING, t1Day, 6, 14, 1, t1Day));

        // Shift 5: T+1日 中班 14:00-22:00 (dayOffset=1)
        shiftDefinitions.add(buildShift(5, "T+1日中班", ShiftDefinition.TYPE_AFTERNOON, t1Day, 14, 22, 1, t1Day));

        // Shift 6: T+2日 夜班 22:00-06:00 (start=T+1日22:00, end=T+2日06:00, dayOffset=2)
        shiftDefinitions.add(buildNightShift(6, "T+2日夜班", t1Day, t2Day, 2, t2Day));

        // Shift 7: T+2日 早班 06:00-14:00 (dayOffset=2)
        shiftDefinitions.add(buildShift(7, "T+2日早班", ShiftDefinition.TYPE_MORNING, t2Day, 6, 14, 2, t2Day));

        // Shift 8: T+2日 中班 14:00-22:00 (dayOffset=2)
        shiftDefinitions.add(buildShift(8, "T+2日中班", ShiftDefinition.TYPE_AFTERNOON, t2Day, 14, 22, 2, t2Day));

        this.totalShiftCount = shiftDefinitions.size();
    }

    /**
     * 根据时间点判断属于哪个班次
     *
     * @param time 时间点
     * @return 班次索引0-7，-1表示未匹配
     */
    public int getShiftIndex(Date time) {
        if (time == null || shiftDefinitions.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < shiftDefinitions.size(); i++) {
            if (shiftDefinitions.get(i).contains(time)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 获取指定日期偏移的班次列表
     *
     * @param dayOffset 日期偏移（0=T日, 1=T+1日, 2=T+2日）
     * @return 匹配的班次定义列表
     */
    public List<ShiftDefinition> getShiftsByDay(int dayOffset) {
        List<ShiftDefinition> result = new ArrayList<>();
        for (ShiftDefinition sd : shiftDefinitions) {
            if (sd.getDayOffset() == dayOffset) {
                result.add(sd);
            }
        }
        return result;
    }

    /**
     * 构建日班（早班/中班）定义，开始和结束在同一天
     */
    private ShiftDefinition buildShift(int index, String name, String type,
                                       Date baseDate, int startHour, int endHour,
                                       int dayOffset, Date shiftDate) {
        ShiftDefinition sd = new ShiftDefinition();
        sd.setShiftIndex(index);
        sd.setShiftName(name);
        sd.setShiftType(type);
        sd.setDayOffset(dayOffset);
        sd.setShiftDate(shiftDate);

        Calendar cal = Calendar.getInstance();
        cal.setTime(baseDate);
        cal.set(Calendar.HOUR_OF_DAY, startHour);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        sd.setStartTime(cal.getTime());

        cal.set(Calendar.HOUR_OF_DAY, endHour);
        sd.setEndTime(cal.getTime());

        return sd;
    }

    /**
     * 构建夜班定义（跨天：前一天22:00 → 当天06:00）
     */
    private ShiftDefinition buildNightShift(int index, String name,
                                            Date startDate, Date endDate,
                                            int dayOffset, Date shiftDate) {
        ShiftDefinition sd = new ShiftDefinition();
        sd.setShiftIndex(index);
        sd.setShiftName(name);
        sd.setShiftType(ShiftDefinition.TYPE_NIGHT);
        sd.setDayOffset(dayOffset);
        sd.setShiftDate(shiftDate);

        Calendar cal = Calendar.getInstance();
        cal.setTime(startDate);
        cal.set(Calendar.HOUR_OF_DAY, 22);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        sd.setStartTime(cal.getTime());

        cal.setTime(endDate);
        cal.set(Calendar.HOUR_OF_DAY, 6);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        sd.setEndTime(cal.getTime());

        return sd;
    }
}
