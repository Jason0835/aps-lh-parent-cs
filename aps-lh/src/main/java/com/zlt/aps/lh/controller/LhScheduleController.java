package com.zlt.aps.lh.controller;

import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;
import com.zlt.aps.lh.service.ILhScheduleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleController.java
 * 描 述：硫化排程接口
 *        提供排程生成、批次查询、MES发布三个核心API端点
 *
 * @author zlt
 * @date 2026年3月25日
 * @version 1.0
 *
 * 修改记录：
 * 修改时间：2026年3月26日
 * 修 改 人：zlt
 * 修改内容：新增查询批次、发布MES接口
 */
@Api("硫化排程接口")
@RestController
@RequestMapping("/lh/schedule")
@RequiredArgsConstructor
public class LhScheduleController {

    private final ILhScheduleService lhScheduleService;

    @ApiOperation("生成硫化排程（S4.1~S4.6完整流程）")
    @PostMapping("/generate")
    public LhScheduleResponse generate(@RequestBody LhScheduleRequest request) {
        return lhScheduleService.generateSchedule(request);
    }

    @ApiOperation("根据批次号查询排程结果")
    @GetMapping("/query")
    public LhScheduleResponse queryByBatchNo(
            @ApiParam(value = "批次号", required = true) @RequestParam String batchNo) {
        return lhScheduleService.queryByBatchNo(batchNo);
    }

    @ApiOperation("发布排程结果到MES")
    @PostMapping("/publish")
    public LhScheduleResponse publishToMes(
            @ApiParam(value = "批次号", required = true) @RequestParam String batchNo,
            @ApiParam(value = "分厂编号") @RequestParam(required = false) String factoryCode) {
        return lhScheduleService.publishToMes(batchNo, factoryCode);
    }
}
