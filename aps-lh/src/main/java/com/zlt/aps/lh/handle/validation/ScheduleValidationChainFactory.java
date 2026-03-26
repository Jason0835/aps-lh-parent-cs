package com.zlt.aps.lh.handle.validation;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：ScheduleValidationChainFactory.java
 * 描 述：排程校验责任链工厂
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
public class ScheduleValidationChainFactory {

    public ScheduleValidationHandler createDefaultChain() {
        ScheduleValidationHandler mesIssued = new MesIssuedValidationHandler();
        ScheduleValidationHandler baseData = new BaseDataValidationHandler();

        mesIssued.linkWith(baseData);
        return mesIssued;
    }
}

