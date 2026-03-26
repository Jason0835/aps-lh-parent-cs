package com.zlt.aps.lh.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zlt.aps.lh.api.domain.entity.LhParams;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.mapper.LhParamsMapper;
import com.zlt.aps.lh.service.ILhParamService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhParamServiceImpl.java
 * 描 述：硫化参数服务实现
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
@Service
@Slf4j
public class LhParamServiceImpl implements ILhParamService {

    @Autowired
    private LhParamsMapper lhParamsMapper;

    @Override
    public String getParamValue(String factoryCode, String paramCode) {
        LambdaQueryWrapper<LhParams> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(LhParams::getFactoryCode, factoryCode)
                .eq(LhParams::getParamCode, paramCode)
                .last("LIMIT 1");
        LhParams param = lhParamsMapper.selectOne(wrapper);
        if (param != null) {
            return param.getParamValue();
        }
        return null;
    }

    @Override
    public int getIntParam(String factoryCode, String paramCode, int defaultValue) {
        String value = getParamValue(factoryCode, paramCode);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            log.warn("参数[{}]值[{}]无法解析为整数，使用默认值[{}]", paramCode, value, defaultValue);
            return defaultValue;
        }
    }

    @Override
    public double getDoubleParam(String factoryCode, String paramCode, double defaultValue) {
        String value = getParamValue(factoryCode, paramCode);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Double.parseDouble(value.trim());
        } catch (NumberFormatException e) {
            log.warn("参数[{}]值[{}]无法解析为浮点数，使用默认值[{}]", paramCode, value, defaultValue);
            return defaultValue;
        }
    }

    @Override
    public ScheduleShiftConfig loadShiftConfig(String factoryCode, Date scheduleDate) {
        log.info("加载班次配置，分厂={}", factoryCode);
        ScheduleShiftConfig shiftConfig = new ScheduleShiftConfig();

        shiftConfig.setTotalShiftCount(
                getIntParam(factoryCode, "LH_TOTAL_SHIFT_COUNT", 8));
        shiftConfig.setDailyMouldChangeLimit(
                getIntParam(factoryCode, "LH_DAILY_MOULD_CHANGE_LIMIT", 15));
        shiftConfig.setMorningMouldChangeLimit(
                getIntParam(factoryCode, "LH_MORNING_MOULD_CHANGE_LIMIT", 8));
        shiftConfig.setAfternoonMouldChangeLimit(
                getIntParam(factoryCode, "LH_AFTERNOON_MOULD_CHANGE_LIMIT", 7));
        shiftConfig.setNightMouldChangeLimit(
                getIntParam(factoryCode, "LH_NIGHT_MOULD_CHANGE_LIMIT", 0));
        shiftConfig.setMouldChangePreheatingHours(
                getDoubleParam(factoryCode, "LH_MOULD_CHANGE_PREHEATING_HOURS", 4.0));
        shiftConfig.setInspectionTimeHours(
                getDoubleParam(factoryCode, "LH_INSPECTION_TIME_HOURS", 1.0));
        shiftConfig.setMouldChangeTotalHours(
                getDoubleParam(factoryCode, "LH_MOULD_CHANGE_TOTAL_HOURS", 8.0));
        shiftConfig.setEndJudgeDays(
                getIntParam(factoryCode, "LH_END_JUDGE_DAYS", 3));
        shiftConfig.setStructureEndJudgeDays(
                getIntParam(factoryCode, "LH_STRUCTURE_END_JUDGE_DAYS", 5));
        shiftConfig.setShiftInspectionLimit(
                getIntParam(factoryCode, "LH_SHIFT_INSPECTION_LIMIT", 5));
        shiftConfig.setEndTimeToleranceMinutes(
                getIntParam(factoryCode, "LH_END_TIME_TOLERANCE_MINUTES", 20));
        shiftConfig.setNoChangeStartHour(
                getIntParam(factoryCode, "LH_NO_CHANGE_START_HOUR", 20));
        shiftConfig.setNoChangeEndHour(
                getIntParam(factoryCode, "LH_NO_CHANGE_END_HOUR", 6));
        shiftConfig.setDailyDryIceCleanLimit(
                getIntParam(factoryCode, "LH_DAILY_DRY_ICE_CLEAN_LIMIT", 3));
        shiftConfig.setDailySandBlastCleanLimit(
                getIntParam(factoryCode, "LH_DAILY_SAND_BLAST_CLEAN_LIMIT", 1));
        shiftConfig.setShiftDurationSeconds(
                getIntParam(factoryCode, "LH_SHIFT_DURATION_SECONDS", 28800));
        shiftConfig.setNonProductionTimeSeconds(
                getIntParam(factoryCode, "LH_NON_PRODUCTION_TIME_SECONDS", 0));

        shiftConfig.initDefaultShifts(scheduleDate);

        log.info("班次配置加载完成，总班次数={}, 每日换模上限={}, 班次时长={}秒",
                shiftConfig.getTotalShiftCount(),
                shiftConfig.getDailyMouldChangeLimit(),
                shiftConfig.getShiftDurationSeconds());
        return shiftConfig;
    }
}
