# 运价智能分析与报价系统 — 工作进度总览

> 最后更新: 2026-05-11
> 当前阶段: 第1期（搭骨架）已完成，待进入第2期（上分析）
> 分支: `backend-i18n`

---

## 项目背景

为 JeecgBoot 3.9.0 项目新增 **运价智能分析与报价系统** 模块（`jeecg-module-freight`）。

**业务线**:
- 集装箱海运（CONTAINER）：SCFI/CCFI/NCFI 指数
- 干散货海运（BULK）：BDI 指数

**核心功能**: 数据采集 → 分析看板（三维度/四维度趋势）→ 价格预测 → 客户策略 → 报价测算

---

## 文档索引

| 文档 | 路径 |
|---|---|
| 设计规格文档（Spec） | `docs/superpowers/specs/2026-05-11-运价智能分析与报价系统-design.md` |
| 第1期实施计划 | `docs/superpowers/plans/2026-05-11-freight-rate-system-phase1.md` |
| 第2期实施计划 | `docs/superpowers/plans/2026-05-11-freight-rate-system-phase2.md` |
| 本进度文档 | `docs/superpowers/PROGRESS.md` |

---

## 已完成（第1期：搭骨架）

### 1. Maven 模块
- [x] 创建 `jeecg-module-freight` 模块
- [x] 注册到父 POM 和 system-start 依赖
- [x] 编译验证通过

**关键文件**:
- `jeecg-boot/jeecg-boot-module/jeecg-module-freight/pom.xml`
- `jeecg-boot/jeecg-boot-module/pom.xml`
- `jeecg-boot/jeecg-module-system/jeecg-system-start/pom.xml`

### 2. 数据库（10张表）
- [x] `freight_customer` — 客户档案
- [x] `freight_port` — 港口基础
- [x] `freight_route` — 航线基础（含干散货扩展字段 cargo_type, vessel_type）
- [x] `freight_index` — 外部运价指数
- [x] `freight_quote_history` — 历史报价库
- [x] `freight_forecast` — 航线价格预测（预留）
- [x] `freight_customer_strategy` — 客户报价策略（预留）
- [x] `freight_calculate_log` — 报价测算记录（预留）
- [x] `freight_collection_config` — 数据采集配置
- [x] `freight_import_log` — 批量导入日志

**关键文件**:
- `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/resources/db/freight-init.sql`
- `jeecg-boot/jeecg-boot-module/jeecg-module-freight/src/main/resources/db/freight-menu.sql`

**数据库连接**:
- MySQL 8.0: `192.168.1.153:3308`
- Database: `jeecg-boot1`
- Username: `root`
- Password: `Ld123123#`

### 3. 后端 Java 代码
- [x] 7 个实体的 Entity + Mapper + Service + Controller（35个文件）
  - FreightCustomer, FreightPort, FreightRoute, FreightIndex
  - FreightQuoteHistory, FreightCollectionConfig, FreightImportLog
- [x] 4 个枚举类：TransportType, IndexType, CollectType, BidResult
- [x] 采集框架：FreightCollector 接口 + ManualCollector 实现 + FreightCollectionServiceImpl
- [x] 批量导入 Service 骨架：IFreightImportService + FreightImportServiceImpl
- [x] VO/DTO 骨架：FreightImportPreviewVO

**关键包路径**:
```
org.jeecg.modules.freight
├── controller/          # 7 个 Controller
├── service/             # 7 个 Service 接口 + 2 个自定义接口
├── service/impl/        # 7 个 ServiceImpl + 2 个自定义实现
├── mapper/              # 7 个 Mapper
├── entity/              # 7 个 Entity（+3 个预留 Entity）
├── collection/          # FreightCollector, ManualCollector
├── enums/               # 4 个枚举
└── vo/                  # FreightImportPreviewVO
```

### 4. 前端 Vue 代码
- [x] 路由模块：`src/router/routes/modules/freight.ts`
- [x] 8 个页面骨架：
  - `customer/CustomerManage.vue` — 客户档案
  - `data/IndexManage.vue` — 指数管理
  - `data/QuoteHistory.vue` — 历史报价
  - `data/CollectionConfig.vue` — 采集配置
  - `analysis/TrendAnalysis.vue` — 分析看板（当前为骨架，需第2期实现图表）
  - `forecast/RouteForecast.vue` — 价格预测（骨架）
  - `strategy/CustomerStrategy.vue` — 客户策略（骨架）
  - `calculator/PriceCalculator.vue` — 报价测算（骨架）

### 5. 菜单权限
- [x] 9 条菜单记录已插入 `sys_permission`（1父+8子）

### 6. 编译验证
- [x] 后端 `mvn clean compile` — BUILD SUCCESS（46个源文件）
- [x] 前端 `pnpm build` — build successfully

---

## 待执行（第2期：上分析）

目标：实现三维度/四维度运价趋势分析看板

### 计划任务

| Task | 内容 | 预估 |
|---|---|---|
| 1 | 创建 TrendQueryDTO + FreightTrend3VO + FreightTrend4VO | 15 min |
| 2 | 实现 FreightAnalysisService + FreightAnalysisController（trend3/trend4 接口） | 30 min |
| 3 | 前端 TrendAnalysis.vue 替换骨架为 ECharts 图表页 | 45 min |
| 4 | 添加 transport_type 数据字典 | 10 min |
| 5 | 后端启动 + Swagger 验证 | 15 min |

**实施计划文件**: `docs/superpowers/plans/2026-05-11-freight-rate-system-phase2.md`

---

## 待执行（第3期：加预测）

目标：航线预测算法 + 客户策略算法

| 模块 | 内容 |
|---|---|
| 航线预测 | `FreightForecastServiceImpl.generateForecast()` — 移动平均 + 偏差修正 |
| 客户策略 | `FreightCustomerStrategyServiceImpl.generateStrategy()` — 中标率统计 + 建议报价 |
| 前端页面 | `RouteForecast.vue`, `CustomerStrategy.vue` 从骨架变为功能页 |

---

## 待执行（第4期：智能化）

目标：报价测算器（验证/反推）

| 功能 | 内容 |
|---|---|
| 验证报价 | 输入成本+报价，系统评判合理性 |
| 反推报价 | 输入成本+目标中标率，反推建议报价区间（50%/80%/95%） |
| 前端页面 | `PriceCalculator.vue` 从骨架变为功能页 |

---

## 关键技术决策

| 决策 | 结论 |
|---|---|
| 模块架构 | 统一模块 `jeecg-module-freight`，`transport_type` 字段区分 CONTAINER/BULK |
| 代码生成 | 未使用 Jeecg Online（因 Online 版本可能不匹配），**手写基础 CRUD**，参考 JeecgController 标准模式 |
| 数据采集 | 策略模式 + 配置驱动，一期默认 `ManualCollector`（Excel导入），预留 API/SPIDER 扩展 |
| 数据库 ID | 使用 `@TableId(type = IdType.ASSIGN_ID)`（Snowflake），非 UUID |
| 干散货扩展 | `freight_route` 表预留 `cargo_type` 和 `vessel_type` 字段，一期不强制填写 |

---

## 已知问题 / 注意事项

1. **Java 版本**: 项目需要 JDK 17+，编译时需设置 `JAVA_HOME="/c/Program Files/Java/jdk-21.0.10"`
2. **Maven 警告**: 父 POM 中存在 hibernate-core 重复声明警告（不影响编译）
3. **数据字典**: `transport_type` 字典尚未添加（可在第2期 Task 4 中完成）
4. **历史数据**: 一期未实现完整的批量导入清洗逻辑（`FreightImportServiceImpl` 为骨架），需后续完善
5. **前端路由**: freight 路由已注册在 `basicRoutes` 中（参考 loadcalc 模式），非 `asyncRoutes`
6. **权限注解**: 所有 Controller 已加 `@RequiresPermissions("freight:xxx")`，但菜单权限 SQL 中的 `rule_flag` 都为 0（未开启数据规则）

---

## 继续工作指引（给明天的 AI）

### 如果你是新 AI，请按以下顺序继续：

1. **读取设计文档**: `docs/superpowers/specs/2026-05-11-运价智能分析与报价系统-design.md`
2. **读取本期计划**: `docs/superpowers/plans/2026-05-11-freight-rate-system-phase2.md`
3. **读取本进度**: `docs/superpowers/PROGRESS.md`（本文档）
4. **检查当前分支**: `git status` 和 `git log --oneline -5`
5. **执行第2期计划**: 使用 `superpowers:subagent-driven-development` 或 `superpowers:executing-plans`
6. **如需用户确认**: 先执行 Task 1-2（后端接口），再执行 Task 3（前端图表）

### 快速验证环境

```bash
# 后端编译
cd jeecg-boot
export JAVA_HOME="/c/Program Files/Java/jdk-21.0.10"
export PATH="$JAVA_HOME/bin:$PATH"
mvn clean compile -pl jeecg-boot-module/jeecg-module-freight -am

# 前端编译
cd ../jeecgboot-vue3
pnpm build

# 数据库连接验证
mysql -h 192.168.1.153 -P 3308 -u root -p'Ld123123#' jeecg-boot1 -e "SHOW TABLES LIKE 'freight_%';"
```

---

*文档版本: v1.0*  
*生成日期: 2026-05-11*
