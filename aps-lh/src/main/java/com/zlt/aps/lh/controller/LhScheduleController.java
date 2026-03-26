package com.zlt.aps.lh.controller;

import com.zlt.aps.lh.engine.context.LhScheduleRequest;
import com.zlt.aps.lh.engine.context.LhScheduleResponse;
import com.zlt.aps.lh.service.ILhScheduleService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：LhScheduleController.java
 * 描 述：硫化排程接口（骨架）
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
@Api("硫化排程接口")
@RestController
@RequestMapping("/lh/schedule")
@RequiredArgsConstructor
public class LhScheduleController {

    private final ILhScheduleService lhScheduleService;

    @ApiOperation("生成硫化排程（S4.1~S4.6骨架）")
    @PostMapping("/generate")
    public LhScheduleResponse generate(@RequestBody LhScheduleRequest request) {
        return lhScheduleService.generateSchedule(request);
    }
}

