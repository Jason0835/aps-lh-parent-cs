package com.zlt.aps.lh.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.zlt.aps.lh.api.domain.entity.*;
import com.zlt.aps.lh.engine.context.LhScheduleContext;
import com.zlt.aps.lh.engine.context.MachineScheduleInfo;
import com.zlt.aps.lh.engine.context.SkuScheduleInfo;
import com.zlt.aps.lh.mapper.*;
import com.zlt.aps.lh.service.ILhScheduleDataLoadService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleDataLoadServiceImpl.java
 * 描 述：硫化排程基础数据加载服务实现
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
public class LhScheduleDataLoadServiceImpl implements ILhScheduleDataLoadService {

    @Autowired
    private MdmWorkCalendarMapper workCalendarMapper;

    @Autowired
    private LhMachineInfoMapper machineInfoMapper;

    @Autowired
    private MdmLhMachineOnlineInfoMapper onlineInfoMapper;

    @Autowired
    private FactoryMonthPlanMapper monthPlanMapper;

    @Autowired
    private MdmSkuMouldRelMapper skuMouldRelMapper;

    @Autowired
    private MdmSkuLhCapacityMapper skuLhCapacityMapper;

    @Autowired
    private MdmDevicePlanShutMapper devicePlanShutMapper;

    @Autowired
    private LhCleaningPlanMapper cleaningPlanMapper;

    @Autowired
    private MdmDevMaintenancePlanMapper maintenancePlanMapper;

    @Autowired
    private MdmLhRepairCapsuleMapper repairCapsuleMapper;

    @Autowired
    private LhSpecifyMachineMapper specifyMachineMapper;

    @Autowired
    private MdmMonthSurplusMapper monthSurplusMapper;

    @Autowired
    private LhShiftFinishQtyMapper shiftFinishQtyMapper;

    @Autowired
    private LhScheduleResultMapper scheduleResultMapper;

    @Autowired
    private MdmMaterialInfoMapper materialInfoMapper;

    @Override
    public void loadAllBaseData(LhScheduleContext context) {
        String factoryCode = context.getFactoryCode();
        Date scheduleDate = context.getScheduleDate();
        log.info("========== 开始加载排程基础数据，分厂={}, 排程日期={} ==========", factoryCode, scheduleDate);

        Calendar cal = Calendar.getInstance();
        cal.setTime(scheduleDate);
        int year = cal.get(Calendar.YEAR);
        int month = cal.get(Calendar.MONTH) + 1;
        int dayOfMonth = cal.get(Calendar.DAY_OF_MONTH);

        // 1. 加载工作日历
        loadWorkCalendar(context, factoryCode, scheduleDate);

        // 2. 加载启用机台
        loadMachineInfo(context, factoryCode);

        // 3. 加载MES在机信息
        loadMesOnlineInfo(context, factoryCode);

        // 4. 加载月度排产计划
        loadMonthPlan(context, factoryCode, year, month);

        // 5. 加载SKU-模具关系
        loadSkuMouldRel(context, factoryCode);

        // 6. 加载SKU硫化产能
        loadSkuLhCapacity(context, factoryCode);

        // 7. 加载设备计划停机
        loadDevicePlanShut(context, factoryCode, scheduleDate);

        // 8. 加载清洗计划
        loadCleaningPlan(context, scheduleDate);

        // 9. 加载设备保养计划
        loadMaintenancePlan(context, factoryCode);

        // 10. 加载胶囊使用次数
        loadCapsuleUsage(context, factoryCode);

        // 11. 加载定点机台
        loadSpecifyMachine(context, factoryCode);

        // 12. 加载月底计划余量
        loadMonthSurplus(context, factoryCode, year, month);

        // 13. 加载前日班次完成量
        loadShiftFinishQty(context, scheduleDate);

        // 14. 加载前日排程结果
        loadPreviousScheduleResults(context, factoryCode, scheduleDate);

        // 15. 构建机台排程信息Map
        buildMachineInfoMap(context);

        // 16. 构建SKU排程信息Map
        buildSkuInfoMap(context, dayOfMonth);

        // 17. 构建结构-SKU分组
        buildStructureSkuMap(context);

        log.info("========== 基础数据加载完成，机台数={}, SKU数={}, 结构数={} ==========",
                context.getMachineInfoMap().size(),
                context.getSkuInfoMap().size(),
                context.getStructureSkuMap().size());
    }

    private void loadWorkCalendar(LhScheduleContext context, String factoryCode, Date scheduleDate) {
        try {
            Calendar calStart = Calendar.getInstance();
            calStart.setTime(scheduleDate);
            calStart.add(Calendar.DAY_OF_MONTH, -7);
            Date startDate = calStart.getTime();

            Calendar calEnd = Calendar.getInstance();
            calEnd.setTime(scheduleDate);
            calEnd.add(Calendar.DAY_OF_MONTH, 7);
            Date endDate = calEnd.getTime();

            LambdaQueryWrapper<MdmWorkCalendar> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MdmWorkCalendar::getFactoryCode, factoryCode)
                    .eq(MdmWorkCalendar::getProcCode, "02")
                    .ge(MdmWorkCalendar::getProductionDate, startDate)
                    .le(MdmWorkCalendar::getProductionDate, endDate);
            List<MdmWorkCalendar> list = workCalendarMapper.selectList(wrapper);
            context.setWorkCalendarList(list != null ? list : new ArrayList<>());
            log.info("加载工作日历数据：{}条", context.getWorkCalendarList().size());
        } catch (Exception e) {
            log.error("加载工作日历数据异常", e);
        }
    }

    private void loadMachineInfo(LhScheduleContext context, String factoryCode) {
        try {
            LambdaQueryWrapper<LhMachineInfo> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(LhMachineInfo::getFactoryCode, factoryCode)
                    .eq(LhMachineInfo::getStatus, "1");
            List<LhMachineInfo> list = machineInfoMapper.selectList(wrapper);
            context.setMachineInfoList(list != null ? list : new ArrayList<>());
            log.info("加载启用机台信息：{}台", context.getMachineInfoList().size());
        } catch (Exception e) {
            log.error("加载机台信息异常", e);
        }
    }

    private void loadMesOnlineInfo(LhScheduleContext context, String factoryCode) {
        try {
            LambdaQueryWrapper<MdmLhMachineOnlineInfo> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MdmLhMachineOnlineInfo::getFactoryCode, factoryCode);
            List<MdmLhMachineOnlineInfo> list = onlineInfoMapper.selectList(wrapper);
            context.setMesOnlineInfoList(list != null ? list : new ArrayList<>());
            log.info("加载MES在机信息：{}条", context.getMesOnlineInfoList().size());
        } catch (Exception e) {
            log.error("加载MES在机信息异常", e);
        }
    }

    private void loadMonthPlan(LhScheduleContext context, String factoryCode, int year, int month) {
        try {
            LambdaQueryWrapper<FactoryMonthPlanProductionFinalResult> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(FactoryMonthPlanProductionFinalResult::getFactoryCode, factoryCode)
                    .eq(FactoryMonthPlanProductionFinalResult::getYear, year)
                    .eq(FactoryMonthPlanProductionFinalResult::getMonth, month);
            List<FactoryMonthPlanProductionFinalResult> list = monthPlanMapper.selectList(wrapper);
            context.setMonthPlanList(list != null ? list : new ArrayList<>());
            log.info("加载月度排产计划：{}条", context.getMonthPlanList().size());

            if (!context.getMonthPlanList().isEmpty()) {
                FactoryMonthPlanProductionFinalResult first = context.getMonthPlanList().get(0);
                context.setMonthPlanVersion(first.getMonthPlanVersion());
                context.setProductionVersion(first.getProductionVersion());
            }
        } catch (Exception e) {
            log.error("加载月度排产计划异常", e);
        }
    }

    private void loadSkuMouldRel(LhScheduleContext context, String factoryCode) {
        try {
            LambdaQueryWrapper<MdmSkuMouldRel> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MdmSkuMouldRel::getFactoryCode, factoryCode);
            List<MdmSkuMouldRel> list = skuMouldRelMapper.selectList(wrapper);
            context.setSkuMouldRelList(list != null ? list : new ArrayList<>());
            log.info("加载SKU-模具关系：{}条", context.getSkuMouldRelList().size());
        } catch (Exception e) {
            log.error("加载SKU-模具关系异常", e);
        }
    }

    private void loadSkuLhCapacity(LhScheduleContext context, String factoryCode) {
        try {
            LambdaQueryWrapper<MdmSkuLhCapacity> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MdmSkuLhCapacity::getFactoryCode, factoryCode);
            List<MdmSkuLhCapacity> list = skuLhCapacityMapper.selectList(wrapper);
            context.setSkuLhCapacityList(list != null ? list : new ArrayList<>());
            log.info("加载SKU硫化产能：{}条", context.getSkuLhCapacityList().size());
        } catch (Exception e) {
            log.error("加载SKU硫化产能异常", e);
        }
    }

    private void loadDevicePlanShut(LhScheduleContext context, String factoryCode, Date scheduleDate) {
        try {
            Calendar calEnd = Calendar.getInstance();
            calEnd.setTime(scheduleDate);
            calEnd.add(Calendar.DAY_OF_MONTH, 3);
            Date endDate = calEnd.getTime();

            LambdaQueryWrapper<MdmDevicePlanShut> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MdmDevicePlanShut::getFactoryCode, factoryCode)
                    .le(MdmDevicePlanShut::getBeginDate, endDate)
                    .ge(MdmDevicePlanShut::getEndDate, scheduleDate);
            List<MdmDevicePlanShut> list = devicePlanShutMapper.selectList(wrapper);
            context.setDevicePlanShutList(list != null ? list : new ArrayList<>());
            log.info("加载设备计划停机：{}条", context.getDevicePlanShutList().size());
        } catch (Exception e) {
            log.error("加载设备计划停机异常", e);
        }
    }

    private void loadCleaningPlan(LhScheduleContext context, Date scheduleDate) {
        try {
            Calendar calEnd = Calendar.getInstance();
            calEnd.setTime(scheduleDate);
            calEnd.add(Calendar.DAY_OF_MONTH, 3);
            Date endDate = calEnd.getTime();

            LambdaQueryWrapper<LhCleaningPlan> wrapper = new LambdaQueryWrapper<>();
            wrapper.ge(LhCleaningPlan::getPlanTime, scheduleDate)
                    .le(LhCleaningPlan::getPlanTime, endDate);
            List<LhCleaningPlan> list = cleaningPlanMapper.selectList(wrapper);
            context.setCleaningPlanList(list != null ? list : new ArrayList<>());
            log.info("加载清洗计划：{}条", context.getCleaningPlanList().size());
        } catch (Exception e) {
            log.error("加载清洗计划异常", e);
        }
    }

    private void loadMaintenancePlan(LhScheduleContext context, String factoryCode) {
        try {
            LambdaQueryWrapper<MdmDevMaintenancePlan> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MdmDevMaintenancePlan::getFactoryCode, factoryCode);
            List<MdmDevMaintenancePlan> list = maintenancePlanMapper.selectList(wrapper);
            context.setMaintenancePlanList(list != null ? list : new ArrayList<>());
            log.info("加载设备保养计划：{}条", context.getMaintenancePlanList().size());
        } catch (Exception e) {
            log.error("加载设备保养计划异常", e);
        }
    }

    private void loadCapsuleUsage(LhScheduleContext context, String factoryCode) {
        try {
            LambdaQueryWrapper<MdmLhRepairCapsule> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MdmLhRepairCapsule::getFactoryCode, factoryCode);
            List<MdmLhRepairCapsule> list = repairCapsuleMapper.selectList(wrapper);
            context.setCapsuleUsageList(list != null ? list : new ArrayList<>());
            log.info("加载胶囊使用次数：{}条", context.getCapsuleUsageList().size());
        } catch (Exception e) {
            log.error("加载胶囊使用次数异常", e);
        }
    }

    private void loadSpecifyMachine(LhScheduleContext context, String factoryCode) {
        try {
            LambdaQueryWrapper<LhSpecifyMachine> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(LhSpecifyMachine::getFactoryCode, factoryCode);
            List<LhSpecifyMachine> list = specifyMachineMapper.selectList(wrapper);
            context.setSpecifyMachineList(list != null ? list : new ArrayList<>());
            log.info("加载定点机台：{}条", context.getSpecifyMachineList().size());
        } catch (Exception e) {
            log.error("加载定点机台异常", e);
        }
    }

    private void loadMonthSurplus(LhScheduleContext context, String factoryCode, int year, int month) {
        try {
            LambdaQueryWrapper<MdmMonthSurplus> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(MdmMonthSurplus::getFactoryCode, factoryCode)
                    .eq(MdmMonthSurplus::getYear, year)
                    .eq(MdmMonthSurplus::getMonth, month);
            List<MdmMonthSurplus> list = monthSurplusMapper.selectList(wrapper);
            context.setMonthSurplusList(list != null ? list : new ArrayList<>());
            log.info("加载月底计划余量：{}条", context.getMonthSurplusList().size());
        } catch (Exception e) {
            log.error("加载月底计划余量异常", e);
        }
    }

    private void loadShiftFinishQty(LhScheduleContext context, Date scheduleDate) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.setTime(scheduleDate);
            cal.add(Calendar.DAY_OF_MONTH, -1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            Date previousDate = cal.getTime();

            LambdaQueryWrapper<LhShiftFinishQty> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(LhShiftFinishQty::getScheduleDate, previousDate);
            List<LhShiftFinishQty> list = shiftFinishQtyMapper.selectList(wrapper);
            context.setShiftFinishQtyList(list != null ? list : new ArrayList<>());
            log.info("加载前日班次完成量：{}条", context.getShiftFinishQtyList().size());
        } catch (Exception e) {
            log.error("加载班次完成量异常", e);
        }
    }

    private void loadPreviousScheduleResults(LhScheduleContext context, String factoryCode, Date scheduleDate) {
        try {
            Calendar cal = Calendar.getInstance();
            cal.setTime(scheduleDate);
            cal.add(Calendar.DAY_OF_MONTH, -1);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
            Date previousDate = cal.getTime();

            LambdaQueryWrapper<LhScheduleResult> wrapper = new LambdaQueryWrapper<>();
            wrapper.eq(LhScheduleResult::getFactoryCode, factoryCode)
                    .eq(LhScheduleResult::getScheduleDate, previousDate);
            List<LhScheduleResult> list = scheduleResultMapper.selectList(wrapper);
            context.setPreviousScheduleResults(list != null ? list : new ArrayList<>());
            log.info("加载前日排程结果：{}条", context.getPreviousScheduleResults().size());
        } catch (Exception e) {
            log.error("加载前日排程结果异常", e);
        }
    }

    /**
     * 构建机台排程信息Map
     */
    private void buildMachineInfoMap(LhScheduleContext context) {
        Map<String, MachineScheduleInfo> machineInfoMap = new HashMap<>();

        Map<String, MdmLhMachineOnlineInfo> onlineMap = context.getMesOnlineInfoList().stream()
                .collect(Collectors.toMap(
                        MdmLhMachineOnlineInfo::getLhCode,
                        info -> info,
                        (a, b) -> a
                ));

        Map<String, MdmLhRepairCapsule> capsuleMap = context.getCapsuleUsageList().stream()
                .collect(Collectors.toMap(
                        MdmLhRepairCapsule::getLhCode,
                        cap -> cap,
                        (a, b) -> a
                ));

        Map<String, List<MdmDevicePlanShut>> shutdownMap = context.getDevicePlanShutList().stream()
                .collect(Collectors.groupingBy(MdmDevicePlanShut::getMachineCode));

        Map<String, List<LhCleaningPlan>> cleaningMap = context.getCleaningPlanList().stream()
                .collect(Collectors.groupingBy(LhCleaningPlan::getLhMachineCode));

        Map<String, List<MdmDevMaintenancePlan>> maintenanceMap = context.getMaintenancePlanList().stream()
                .collect(Collectors.groupingBy(MdmDevMaintenancePlan::getDevCode));

        for (LhMachineInfo machine : context.getMachineInfoList()) {
            String machineCode = machine.getMachineCode();
            MachineScheduleInfo info = new MachineScheduleInfo();

            info.setMachineCode(machineCode);
            info.setMachineName(machine.getMachineName());
            info.setMachineType(machine.getMachineType());
            info.setMaxMoldNum(machine.getMaxMoldNum() != null ? machine.getMaxMoldNum() : 0);
            info.setMachineOrder(machine.getMachineOrder() != null ? machine.getMachineOrder() : 0);
            info.setEnabled(true);
            info.setDimensionMinimum(machine.getDimensionMinimum() != null ? machine.getDimensionMinimum().doubleValue() : 0);
            info.setDimensionMaximum(machine.getDimensionMaximum() != null ? machine.getDimensionMaximum().doubleValue() : 0);
            info.setMouldSetCode(machine.getMouldSetCode());

            MdmLhMachineOnlineInfo onlineInfo = onlineMap.get(machineCode);
            if (onlineInfo != null) {
                info.setCurrentMaterialCode(onlineInfo.getMaterialCode());
                info.setCurrentMaterialDesc(onlineInfo.getSpecDesc());
                info.setCurrentLeftRightMould(onlineInfo.getLrMolds());
            }

            MdmLhRepairCapsule capsule = capsuleMap.get(machineCode);
            if (capsule != null) {
                info.setCapsuleUsageCount(capsule.getReplaceCapsuleCount() != null ? capsule.getReplaceCapsuleCount() : 0);
                info.setCapsuleUsageCount2(capsule.getReplaceCapsuleCount2() != null ? capsule.getReplaceCapsuleCount2() : 0);
            }

            List<MdmDevMaintenancePlan> machineMaintenanceList = maintenanceMap.get(machineCode);
            if (machineMaintenanceList != null && !machineMaintenanceList.isEmpty()) {
                info.setHasMaintenancePlan(true);
                MdmDevMaintenancePlan mp = machineMaintenanceList.get(0);
                if (mp.getOperTime() != null && !mp.getOperTime().trim().isEmpty()) {
                    try {
                        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
                        Date maintenanceTime = sdf.parse(mp.getOperTime().trim());
                        info.setMaintenanceStartTime(maintenanceTime);
                        Calendar mCal = Calendar.getInstance();
                        mCal.setTime(maintenanceTime);
                        mCal.add(Calendar.HOUR_OF_DAY, 8);
                        info.setMaintenanceEndTime(mCal.getTime());
                    } catch (Exception e) {
                        log.warn("机台[{}]保养计划时间解析异常: {}", machineCode, mp.getOperTime());
                    }
                }
            }

            List<MdmDevicePlanShut> shutdowns = shutdownMap.get(machineCode);
            if (shutdowns != null && !shutdowns.isEmpty()) {
                for (MdmDevicePlanShut shut : shutdowns) {
                    if ("05".equals(shut.getMachineStopType())) {
                        info.setHasRepairPlan(true);
                        info.setRepairStartTime(shut.getBeginDate());
                        info.setRepairEndTime(shut.getEndDate());
                        break;
                    }
                }
            }

            List<LhCleaningPlan> cleanings = cleaningMap.get(machineCode);
            if (cleanings != null && !cleanings.isEmpty()) {
                for (LhCleaningPlan cp : cleanings) {
                    if ("干冰清洗".equals(cp.getPlanType())) {
                        info.setHasDryIceCleanPlan(true);
                        info.setDryIceCleanTime(cp.getPlanTime());
                    } else if ("喷砂清洗".equals(cp.getPlanType())) {
                        info.setHasSandBlastCleanPlan(true);
                        info.setSandBlastCleanTime(cp.getPlanTime());
                    }
                }
            }

            machineInfoMap.put(machineCode, info);
        }

        context.setMachineInfoMap(machineInfoMap);
        log.info("构建机台排程信息Map完成，共{}台", machineInfoMap.size());
    }

    /**
     * 构建SKU排程信息Map
     */
    private void buildSkuInfoMap(LhScheduleContext context, int dayOfMonth) {
        Map<String, SkuScheduleInfo> skuInfoMap = new HashMap<>();

        Map<String, MdmSkuLhCapacity> capacityMap = context.getSkuLhCapacityList().stream()
                .collect(Collectors.toMap(
                        MdmSkuLhCapacity::getMaterialCode,
                        cap -> cap,
                        (a, b) -> a
                ));

        Map<String, List<MdmSkuMouldRel>> mouldRelMap = context.getSkuMouldRelList().stream()
                .collect(Collectors.groupingBy(MdmSkuMouldRel::getMaterialCode));

        Map<String, MdmMonthSurplus> surplusMap = context.getMonthSurplusList().stream()
                .collect(Collectors.toMap(
                        MdmMonthSurplus::getMaterialCode,
                        s -> s,
                        (a, b) -> a
                ));

        int shiftDuration = context.getShiftConfig() != null ? context.getShiftConfig().getShiftDurationSeconds() : 28800;
        int nonProduction = context.getShiftConfig() != null ? context.getShiftConfig().getNonProductionTimeSeconds() : 0;

        for (FactoryMonthPlanProductionFinalResult plan : context.getMonthPlanList()) {
            Integer totalQty = plan.getTotalQty();
            if (totalQty == null || totalQty <= 0) {
                continue;
            }

            Integer dayPlanQty = getDayPlanQty(plan, dayOfMonth);
            if (dayPlanQty == null || dayPlanQty <= 0) {
                continue;
            }

            String materialCode = plan.getMaterialCode();
            if (materialCode == null || materialCode.trim().isEmpty()) {
                continue;
            }

            SkuScheduleInfo sku = new SkuScheduleInfo();
            sku.setMaterialCode(materialCode);
            sku.setMaterialDesc(plan.getMaterialDesc());
            sku.setSpecCode(plan.getSpecifications());
            sku.setEmbryoCode(plan.getEmbryoCode());
            sku.setMainMaterialDesc(plan.getMainMaterialDesc());
            sku.setStructureName(plan.getStructureName());
            sku.setProSize(plan.getProSize());
            sku.setPattern(plan.getPattern());
            sku.setMainPattern(plan.getMainPattern());
            sku.setBrand(plan.getBrand());
            sku.setConstructionStage(plan.getConstructionStage());
            sku.setEmbryoNo(plan.getEmbryoNo());
            sku.setTextNo(plan.getTextNo());
            sku.setLhNo(plan.getLhNo());
            sku.setProductionType(plan.getProductionType());
            sku.setMonthPlanVersion(plan.getMonthPlanVersion());
            sku.setProductionVersion(plan.getProductionVersion());
            sku.setMonthPlanQty(totalQty);
            sku.setDailyLhQty(plan.getDayLhQty());

            MdmSkuLhCapacity capacity = capacityMap.get(materialCode);
            if (capacity != null) {
                Integer vulcTime = capacity.getVulcanizationTime();
                if (vulcTime != null && vulcTime > 0) {
                    sku.setLhTimeSeconds(vulcTime);
                } else if (capacity.getSumVulcanization() != null && capacity.getSumVulcanization() > 0) {
                    sku.setLhTimeSeconds(capacity.getSumVulcanization() * 60);
                }
            }

            List<MdmSkuMouldRel> moulds = mouldRelMap.get(materialCode);
            if (moulds != null && !moulds.isEmpty()) {
                int mouldCount = (int) moulds.stream()
                        .map(MdmSkuMouldRel::getMouldCode)
                        .filter(code -> code != null && !code.trim().isEmpty())
                        .distinct()
                        .count();
                sku.setMouldQty(mouldCount);
                List<String> mouldCodes = moulds.stream()
                        .map(MdmSkuMouldRel::getMouldCode)
                        .filter(code -> code != null && !code.trim().isEmpty())
                        .distinct()
                        .collect(Collectors.toList());
                sku.setAvailableMouldCodes(mouldCodes);
            }

            MdmMonthSurplus surplus = surplusMap.get(materialCode);
            if (surplus != null && surplus.getPlanSurplusQty() != null) {
                int completedQty = totalQty - surplus.getPlanSurplusQty().intValue();
                if (completedQty < 0) {
                    completedQty = 0;
                }
                sku.setCompletedQty(completedQty);
            }
            sku.calculateSurplus();

            if (sku.getLhTimeSeconds() > 0) {
                int shiftCap = sku.calculateShiftCapacity(shiftDuration, nonProduction);
                sku.setSingleMouldShiftCapacity(shiftCap);
            }

            skuInfoMap.put(materialCode, sku);
        }

        context.setSkuInfoMap(skuInfoMap);
        log.info("构建SKU排程信息Map完成，共{}个SKU", skuInfoMap.size());
    }

    /**
     * 构建结构-SKU分组Map
     */
    private void buildStructureSkuMap(LhScheduleContext context) {
        Map<String, List<String>> structureSkuMap = new HashMap<>();

        for (Map.Entry<String, SkuScheduleInfo> entry : context.getSkuInfoMap().entrySet()) {
            String structureName = entry.getValue().getStructureName();
            if (structureName == null || structureName.trim().isEmpty()) {
                structureName = "未分类";
            }
            structureSkuMap.computeIfAbsent(structureName, k -> new ArrayList<>()).add(entry.getKey());
        }

        context.setStructureSkuMap(structureSkuMap);
        log.info("构建结构-SKU分组完成，共{}个结构", structureSkuMap.size());
    }

    /**
     * 根据日期提取月度计划中对应天的计划量
     */
    private Integer getDayPlanQty(FactoryMonthPlanProductionFinalResult plan, int dayOfMonth) {
        switch (dayOfMonth) {
            case 1: return plan.getDay1();
            case 2: return plan.getDay2();
            case 3: return plan.getDay3();
            case 4: return plan.getDay4();
            case 5: return plan.getDay5();
            case 6: return plan.getDay6();
            case 7: return plan.getDay7();
            case 8: return plan.getDay8();
            case 9: return plan.getDay9();
            case 10: return plan.getDay10();
            case 11: return plan.getDay11();
            case 12: return plan.getDay12();
            case 13: return plan.getDay13();
            case 14: return plan.getDay14();
            case 15: return plan.getDay15();
            case 16: return plan.getDay16();
            case 17: return plan.getDay17();
            case 18: return plan.getDay18();
            case 19: return plan.getDay19();
            case 20: return plan.getDay20();
            case 21: return plan.getDay21();
            case 22: return plan.getDay22();
            case 23: return plan.getDay23();
            case 24: return plan.getDay24();
            case 25: return plan.getDay25();
            case 26: return plan.getDay26();
            case 27: return plan.getDay27();
            case 28: return plan.getDay28();
            case 29: return plan.getDay29();
            case 30: return plan.getDay30();
            case 31: return plan.getDay31();
            default: return null;
        }
    }
}
