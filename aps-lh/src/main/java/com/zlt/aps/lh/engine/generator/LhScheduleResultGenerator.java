package com.zlt.aps.lh.engine.generator;

import com.zlt.aps.lh.api.domain.entity.LhScheduleResult;
import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.MachineScheduleInfo;
import com.zlt.aps.lh.engine.context.ScheduleShiftConfig;
import com.zlt.aps.lh.engine.context.ShiftDefinition;
import com.zlt.aps.lh.engine.context.SkuOnMachineInfo;
import com.zlt.aps.lh.engine.context.SkuScheduleInfo;
import lombok.extern.slf4j.Slf4j;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleResultGenerator.java
 * 描 述：硫化排程结果生成器
 *        将排程上下文中的中间数据（MachineScheduleInfo + SkuOnMachineInfo）
 *        转换为最终持久化的LhScheduleResult实体列表。
 *        每台机台上的每个SKU生成一条LhScheduleResult记录，
 *        包含8个班次的计划量、开始/结束时间、收尾状态等完整信息。
 *
 * @author zlt
 * @date 2026年3月26日
 * @version 1.0
 */
@Slf4j
public class LhScheduleResultGenerator {

    private static final SimpleDateFormat ORDER_NO_DATE_FORMAT = new SimpleDateFormat("yyyyMMdd");

    /**
     * 根据排程上下文生成排程结果列表
     *
     * @param context 排程上下文
     * @return 排程结果实体列表
     */
    public List<LhScheduleResult> generate(LhScheduleContext context) {
        List<LhScheduleResult> results = new ArrayList<>();

        if (context == null || context.getMachineInfoMap() == null) {
            return results;
        }

        Map<String, MachineScheduleInfo> machineMap = context.getMachineInfoMap();
        Map<String, SkuScheduleInfo> skuMap = context.getSkuInfoMap();
        ScheduleShiftConfig config = context.getShiftConfig();
        List<ShiftDefinition> shifts = (config != null) ? config.getShiftDefinitions() : new ArrayList<>();

        String batchNo = context.getBatchNo();
        String factoryCode = context.getFactoryCode();
        Date scheduleDate = context.getScheduleDate();
        String dateStr = formatOrderDate(scheduleDate);

        AtomicInteger orderSeq = new AtomicInteger(1);
        int scheduleOrder = 1;

        for (Map.Entry<String, MachineScheduleInfo> entry : machineMap.entrySet()) {
            MachineScheduleInfo machine = entry.getValue();
            List<SkuOnMachineInfo> skuList = machine.getScheduledSkuList();

            if (skuList == null || skuList.isEmpty()) {
                continue;
            }

            for (SkuOnMachineInfo skuOnMachine : skuList) {
                SkuScheduleInfo skuInfo = (skuMap != null) ? skuMap.get(skuOnMachine.getMaterialCode()) : null;

                LhScheduleResult result = new LhScheduleResult();

                // 基本信息
                result.setFactoryCode(factoryCode);
                result.setBatchNo(batchNo);
                result.setOrderNo(generateOrderNo(dateStr, orderSeq.getAndIncrement()));
                result.setScheduleDate(scheduleDate);
                result.setLhMachineCode(machine.getMachineCode());
                result.setLhMachineName(machine.getMachineName());
                result.setMachineOrder(machine.getMachineOrder());

                // 物料信息
                result.setMaterialCode(skuOnMachine.getMaterialCode());
                result.setMaterialDesc(skuOnMachine.getMaterialDesc());
                result.setSpecCode(skuOnMachine.getSpecCode());
                result.setLeftRightMould(skuOnMachine.getLeftRightMould());
                result.setMouldQty(skuOnMachine.getMouldQty());
                result.setMouldCode(skuOnMachine.getMouldCode());

                if (skuInfo != null) {
                    result.setEmbryoCode(skuInfo.getEmbryoCode());
                    result.setMainMaterialDesc(skuInfo.getMainMaterialDesc());
                    result.setStructureName(skuInfo.getStructureName());
                    result.setLhTime(skuInfo.getLhTimeSeconds());
                    result.setSingleMouldShiftQty(skuInfo.getSingleMouldShiftCapacity());
                    result.setMouldSurplusQty(skuInfo.getSurplusQty());
                    result.setEmbryoStock(skuInfo.getEmbryoStock());
                    result.setConstructionStage(skuInfo.getConstructionStage());
                    result.setEmbryoNo(skuInfo.getEmbryoNo());
                    result.setTextNo(skuInfo.getTextNo());
                    result.setLhNo(skuInfo.getLhNo());
                    result.setMonthPlanVersion(skuInfo.getMonthPlanVersion());
                    result.setProductionVersion(skuInfo.getProductionVersion());
                    result.setSpecDesc(skuInfo.getMaterialDesc());
                    result.setIsDelivery(skuInfo.isHasDeliveryRequirement() ? "1" : "0");
                    result.setIsSplit("0");

                    // 试制/量试判断
                    String stage = skuInfo.getConstructionStage();
                    boolean isTrial = "01".equals(stage) || "02".equals(stage);
                    result.setIsTrial(isTrial ? "1" : "0");
                }

                // 排程类型和状态
                result.setScheduleType(skuOnMachine.getScheduleType());
                result.setIsEnd(skuOnMachine.isEnd() ? "1" : "0");
                result.setIsChangeMould(skuOnMachine.isMouldChange() ? "1" : "0");
                result.setScheduleOrder(String.valueOf(scheduleOrder++));
                result.setDataSource("0");
                result.setIsRelease("0");
                result.setProductionStatus("0");
                result.setIsDelete(0);
                result.setIsFirst("0");

                // 规格结束时间
                result.setSpecEndTime(skuOnMachine.getExpectedEndTime());
                result.setRealScheduleDate(scheduleDate);
                result.setTdaySpecEndTime(skuOnMachine.getExpectedEndTime());

                // 8个班次的计划量和时间
                int[] shiftQtyArray = skuOnMachine.getShiftPlanQtyArray();
                int totalQty = 0;

                totalQty += setShiftData(result, 1, shiftQtyArray, 0, shifts);
                totalQty += setShiftData(result, 2, shiftQtyArray, 1, shifts);
                totalQty += setShiftData(result, 3, shiftQtyArray, 2, shifts);
                totalQty += setShiftData(result, 4, shiftQtyArray, 3, shifts);
                totalQty += setShiftData(result, 5, shiftQtyArray, 4, shifts);
                totalQty += setShiftData(result, 6, shiftQtyArray, 5, shifts);
                totalQty += setShiftData(result, 7, shiftQtyArray, 6, shifts);
                totalQty += setShiftData(result, 8, shiftQtyArray, 7, shifts);

                result.setTotalDailyPlanQty(totalQty);
                result.setDailyPlanQty(totalQty);

                results.add(result);
            }
        }

        log.info("排程结果生成完成，共生成{}条记录", results.size());
        return results;
    }

    /**
     * 设置指定班次的计划量和开始/结束时间
     *
     * @param result       排程结果实体
     * @param classNum     班次编号（1-8）
     * @param shiftQtyArr  各班次计划量数组
     * @param arrIdx       数组索引（0-7）
     * @param shifts       班次定义列表
     * @return 该班次的计划量
     */
    private int setShiftData(LhScheduleResult result, int classNum, int[] shiftQtyArr,
                             int arrIdx, List<ShiftDefinition> shifts) {
        int qty = (arrIdx < shiftQtyArr.length) ? shiftQtyArr[arrIdx] : 0;
        Date startTime = null;
        Date endTime = null;

        if (arrIdx < shifts.size()) {
            startTime = shifts.get(arrIdx).getStartTime();
            endTime = shifts.get(arrIdx).getEndTime();
        }

        switch (classNum) {
            case 1:
                result.setClass1PlanQty(qty);
                result.setClass1StartTime(startTime);
                result.setClass1EndTime(endTime);
                break;
            case 2:
                result.setClass2PlanQty(qty);
                result.setClass2StartTime(startTime);
                result.setClass2EndTime(endTime);
                break;
            case 3:
                result.setClass3PlanQty(qty);
                result.setClass3StartTime(startTime);
                result.setClass3EndTime(endTime);
                break;
            case 4:
                result.setClass4PlanQty(qty);
                result.setClass4StartTime(startTime);
                result.setClass4EndTime(endTime);
                break;
            case 5:
                result.setClass5PlanQty(qty);
                result.setClass5StartTime(startTime);
                result.setClass5EndTime(endTime);
                break;
            case 6:
                result.setClass6PlanQty(qty);
                result.setClass6StartTime(startTime);
                result.setClass6EndTime(endTime);
                break;
            case 7:
                result.setClass7PlanQty(qty);
                result.setClass7StartTime(startTime);
                result.setClass7EndTime(endTime);
                break;
            case 8:
                result.setClass8PlanQty(qty);
                result.setClass8StartTime(startTime);
                result.setClass8EndTime(endTime);
                break;
            default:
                break;
        }

        return qty;
    }

    /**
     * 生成工单号：LHGD+yyyyMMdd+3位流水号
     */
    private String generateOrderNo(String dateStr, int seq) {
        return "LHGD" + dateStr + String.format("%03d", seq);
    }

    /**
     * 格式化日期为yyyyMMdd
     */
    private String formatOrderDate(Date date) {
        if (date == null) {
            return "00000000";
        }
        synchronized (ORDER_NO_DATE_FORMAT) {
            return ORDER_NO_DATE_FORMAT.format(date);
        }
    }
}
