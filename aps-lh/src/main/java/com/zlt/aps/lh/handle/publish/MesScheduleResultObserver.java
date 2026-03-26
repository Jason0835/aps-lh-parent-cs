package com.zlt.aps.lh.handle.publish;

import com.zlt.aps.lh.engine.context.LhScheduleContext;
import lombok.extern.slf4j.Slf4j;

/**
 * Copyright (c) 2026, 智立通（厦门）科技有限公司 All rights reserved。
 * 文件名称：MesScheduleResultObserver.java
 * 描 述：MES下发通知（观察者实现，骨架阶段仅输出日志）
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
@Slf4j
public class MesScheduleResultObserver implements ScheduleResultObserver {

    @Override
    public void onScheduleResultReady(LhScheduleContext context) {
        if (log.isInfoEnabled()) {
            log.info("lh schedule result ready. batchNo={}", context == null ? null : context.getBatchNo());
        }
    }
}

