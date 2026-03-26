# 硫化排程（S4.1~S4.6）核心架构骨架 Implementation Plan

> **Goal:** 在 `aps-lh` 模块内落地硫化排程流程（S4.1~S4.6）的分层架构与关键步骤骨架代码：模板流程、策略体系+工厂、校验责任链、MES通知观察者、日志装饰器，并复用 `aps-lh-api` 中已有实体类；业务细节暂不实现，重点提供清晰可扩展的框架与扩展点。

**Architecture:** 以模板方法定义排程标准流程（S4.1~S4.6），在关键步骤通过策略模式注入可变逻辑；通过工厂统一管理策略实例；校验使用责任链；结果发布使用观察者；过程日志通过装饰器增强并落表 `T_LH_SCHEDULE_PROCESS_LOG`。

**Tech Stack:** Java 1.8、MySQL、MyBatis-Plus（Spring Boot Starter）、Spring Boot（项目已有）、Lombok（项目已有）。

---

## 目录与文件落点（优先复用已有目录）

**Module:** `aps-lh`

### 既有目录（复用）
- `aps-lh/src/main/java/com/zlt/aps/lh/controller`
- `aps-lh/src/main/java/com/zlt/aps/lh/service`
- `aps-lh/src/main/java/com/zlt/aps/lh/service/impl`
- `aps-lh/src/main/java/com/zlt/aps/lh/mapper`
- `aps-lh/src/main/java/com/zlt/aps/lh/engine`
- `aps-lh/src/main/java/com/zlt/aps/lh/handle`

### 新建子包（在既有目录下新建）
- `com.zlt.aps.lh.engine.template`
- `com.zlt.aps.lh.engine.context`
- `com.zlt.aps.lh.engine.strategy`（含 6 类策略接口）
- `com.zlt.aps.lh.engine.factory`（策略工厂）
- `com.zlt.aps.lh.handle.validation`（校验责任链）
- `com.zlt.aps.lh.handle.publish`（观察者：MES下发）
- `com.zlt.aps.lh.handle.decorator`（装饰器：日志增强）

---

## Task 1：补齐依赖与基础配置骨架

**Files:**
- Modify: `aps-lh/pom.xml`

- [ ] 引入 `mybatis-plus-boot-starter`（Spring Boot 2.x 适配）依赖
- [ ] 预留 MySQL 驱动依赖（若框架父依赖已提供，则不重复引入）

**Verification:**
- Maven 能解析依赖（不要求连库跑通）

---

## Task 2：定义排程上下文与领域数据结构（可扩展）

**Files:**
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/engine/context/LhScheduleContext.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/engine/context/LhScheduleRequest.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/engine/context/LhScheduleResponse.java`

- [ ] 定义 `scheduleDate/factoryCode/batchNo` 等关键字段
- [ ] 定义可扩展容器：输入快照、计算中间结果、校验结果、未排产原因集合

---

## Task 3：模板方法（S4.1~S4.6 标准流程）骨架

**Files:**
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/engine/template/AbstractLhScheduleTemplate.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/engine/template/DefaultLhScheduleTemplate.java`

- [ ] 抽象出步骤方法：`validateAndCleanup(S4.1)`, `initBaseData(S4.2)`, `adjustAndAggregate(S4.3)`, `scheduleContinuation(S4.4)`, `scheduleNewSku(S4.5)`, `verifyAndPersist(S4.6)`
- [ ] 在关键步骤调用策略接口（不实现细节）

---

## Task 4：策略接口 + 默认实现（留扩展点）

**Files:**
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/engine/strategy/*`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/engine/factory/LhScheduleStrategyFactory.java`

**策略集合（按需求限定）：**
- 排产策略：续作规格排产 / 新增规格排产
- 机台匹配策略
- SKU排产优先级策略
- 首检均衡处理策略
- 换模均衡处理策略
- 产能计算策略

- [ ] 每类策略提供接口 + `Default*Strategy` 占位实现
- [ ] 工厂根据配置/枚举返回策略实例（先实现默认分发）

---

## Task 5：校验责任链（S4.1/S4.2关键校验）

**Files:**
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/handle/validation/ScheduleValidationHandler.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/handle/validation/*Handler.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/handle/validation/ScheduleValidationChainFactory.java`

- [ ] 覆盖关键校验点骨架：是否已下发MES、是否正在排程、基础数据完整性、一致性（机台启用、SKU模具可用等）
- [ ] 责任链支持插拔：可按配置启停某些校验节点

---

## Task 6：观察者（排程结果下发MES通知）骨架

**Files:**
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/handle/publish/ScheduleResultObserver.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/handle/publish/SchedulePublishSubject.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/handle/publish/MesScheduleResultObserver.java`

- [ ] `Subject` 支持注册/移除/通知
- [ ] `MES` observer 仅留接口与日志，具体HTTP/Feign对接后续实现

---

## Task 7：装饰器（日志增强）骨架

**Files:**
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/handle/decorator/ScheduleTemplateDecorator.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/handle/decorator/LoggingScheduleTemplateDecorator.java`

- [ ] 对模板各步骤进行日志增强，并写入 `LhScheduleProcessLog`（先写骨架：标题/业务编码/明细）

---

## Task 8：MyBatis-Plus Mapper骨架（复用实体类）

**Files:**
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/mapper/LhScheduleResultMapper.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/mapper/LhUnscheduledResultMapper.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/mapper/LhMouldChangePlanMapper.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/mapper/LhScheduleProcessLogMapper.java`

**Entities (from `aps-lh-api`):**
- `com.zlt.aps.lh.api.domain.entity.LhScheduleResult`
- `com.zlt.aps.lh.api.domain.entity.LhUnscheduledResult`
- `com.zlt.aps.lh.api.domain.entity.LhMouldChangePlan`
- `com.zlt.aps.lh.api.domain.entity.LhScheduleProcessLog`

---

## Task 9：Service/Controller入口骨架（可扩展）

**Files:**
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/service/ILhScheduleService.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/service/impl/LhScheduleServiceImpl.java`
- Create: `aps-lh/src/main/java/com/zlt/aps/lh/controller/LhScheduleController.java`

- [ ] Service 暴露：生成排程、查询批次、发布到MES（发布先走观察者占位）
- [ ] Controller 只做参数接收与返回，业务编排在 Service

---

## 验证清单（骨架阶段）
- 编译通过（若父工程依赖齐全）
- 关键类结构清晰、职责单一
- 所有限定设计模式均有对应落点（模板/策略/工厂/责任链/观察者/装饰器）
- 业务细节留扩展点，不硬编码中文返回（遵循代码规范国际化要求）

