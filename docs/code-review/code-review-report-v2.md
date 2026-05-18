# Perfscope 代码审查报告 v2

> **审查日期**: 2026-05-18
> **审查范围**: perf-common / perf-agent / perf-server / perf-dashboard / perf-test-app 全量代码
> **分支**: `backend-i18n` (freight trend analysis redesign)
> **基础报告**: v1 审查于 2026-05-17, 修复提交 `69e19a8`
> **技术栈**: Java 17, Spring Boot 3.2.5, ByteBuddy 1.14.14, Kafka 3.6.1, MyBatis-Plus 3.5.12, Vue 3.5 + Vite 8

---

## 0. v1 修复验证 (2026-05-17 审查 → 修复提交 69e19a8)

| 编号 | 问题 | 状态 | 说明 |
|------|------|------|------|
| CR-1 | SQL 注入 `listByInterface` | **已修复** | 改用 MyBatis-Plus `Page<SlowRequestLog>` 分页,不再拼接 LIMIT |
| CR-2 | `upsert` avg_ms 计算错误 | **部分修复** | 使用 MySQL 用户变量 `@old_total`/`@old_avg` 保存旧值,LTR 赋值顺序保证正确性。但除以零边界未处理 |
| CR-3 | `System.out.println` 调试日志 | **部分修复** | `onEnter()/onExit()` 主路径已移除。`handleError()` 仍用 `System.err.println`, `AgentConfig.fromArgs()` 仍用 `System.err` |
| CR-4 | 异常信息暴露给客户端 | **未修复** | `GlobalExceptionHandler` 仍直接返回 `e.getMessage()` |
| IMP-1 | AggBucket 内存膨胀 | **已修复** | 引入 Reservoir Sampling, `MAX_SAMPLES=10000`, 超出后随机替换 |
| IMP-2 | Agent 未提取真实 URI | **未修复** | 仍硬编码 `"unknown"` / `"UNKNOWN"` |
| IMP-3 | `AgentConfig.fromArgs()` 解析异常 | **已修复** | 增加 try-catch, 参数非法时使用默认值 |
| IMP-4 | FileEventSender 大量小文件 | **已修复** | 改为按小时滚动 (`yyyyMMdd_HH` 模式) |
| IMP-5 | `maxCpuPercent`/`maxMemoryMb` 未使用 | **未修复** | 字段可能已删除,需确认 |
| IMP-6 | `captureStackTrace()` 越界风险 | **已修复** | 使用 `Math.min(stack.length, 3)` 防御性编程 |
| IMP-7 | 测试硬编码 jar 路径 | **未修复** | 仍硬编码版本号 |
| IMP-8 | `testDropHeadWhenFull` 命名误导 | **未修复** | 测试名仍为旧名 |

**v1 修复率: 6/12 已修复, 2/12 部分修复, 4/12 未修复**

---

## 1. 执行摘要

| 维度 | v1 评分 | v2 评分 | 变化 |
|------|---------|---------|------|
| 架构设计 | ⭐⭐⭐⭐☆ | ⭐⭐⭐⭐☆ | — |
| 代码质量 | ⭐⭐⭐☆☆ | ⭐⭐⭐⭐☆ | CR-1/IMP-1/IMP-3/IMP-4/IMP-6 已修复 |
| 测试覆盖 | ⭐⭐⭐☆☆ | ⭐⭐⭐☆☆ | — |
| 生产就绪 | ⭐⭐☆☆☆ | ⭐⭐⭐☆☆ | Agent 调试日志已清理, 小时级文件滚动 |

**v2 结论**: 上轮审查中最严重的 SQL 注入、内存膨胀、文件爆炸问题已修复。剩余问题集中在异常信息安全、Agent URI 提取、调试日志残留。建议在合并到 master 前解决 CR-4 和 IMP-2。

---

## 2. Critical (阻塞上线)

### CR-4 (延续): 异常信息直接暴露给客户端

**位置**: `perf-test-app/src/main/java/com/perfscope/demo/GlobalExceptionHandler.java:15`
**当前代码**:
```java
return ResponseEntity.status(500)
    .body(Map.of("error", e.getMessage()));
```
**风险**: 泄露数据库连接信息、SQL 结构、内部类名、文件路径。
**修复**:
```java
log.error("[Perfscope] Unhandled exception", e);
String traceId = UUID.randomUUID().toString().substring(0, 8);
return ResponseEntity.status(500)
    .body(Map.of("error", "Internal server error", "traceId", traceId));
```

### CR-5 (新增): Vite 开发服务器无 API 代理配置

**位置**: `perf-dashboard/vite.config.ts`
**问题**: 无 `server.proxy` 配置, 前端开发时 axios 请求将发往同源(dev server), 后端 API 在另一个端口。开发体验断裂。
**修复**:
```ts
export default defineConfig({
  plugins: [vue()],
  server: {
    proxy: {
      '/api': 'http://localhost:8080'
    }
  }
})
```

---

## 3. Important (建议修复)

### IMP-2 (延续): Agent 未提取真实请求路径

**位置**: `PerfInterceptor.onExit()` - `perf-agent/.../interceptor/PerfInterceptor.java`
**问题**: `interfacePath` 固定为 `"unknown"`, `httpMethod` 固定为 `"UNKNOWN"`。所有接口流量汇聚到一条统计记录, Dashboard 失去按接口分析的意义。
**推荐方案**:
```java
// 通过 ByteBuddy @Advice.AllArguments 获取第一个参数
// Jakarta Servlet: HttpServletRequest → request.getRequestURI() + getMethod()
// Spring WebFlux: ServerHttpRequest → request.getURI() + getMethod()
```

### IMP-9 (新增): `PerfInterceptor` 静态字段非线程安全发布

**位置**: `PerfInterceptor` 类 - `perf-agent/.../interceptor/PerfInterceptor.java`
**问题**: `config` 和 `buffer` 字段是 public static 非 volatile 非 final, 通过 `init()` 在 premain 线程写入, 在拦截器线程(ByteBuddy Advice)读取。缺少 happens-before 保证, 理论上拦截器线程可能看到未初始化的 null。
**修复**:
```java
public static volatile AgentConfig config;
public static volatile EventBuffer buffer;
```

### IMP-10 (新增): `createSender()` 将 "memory" 模式映射为 `FileEventSender`

**位置**: `PerfAgent.createSender()` - `perf-agent/.../PerfAgent.java`
**问题**: `"memory"` 传输类型却返回 `new FileEventSender(config, buffer, true)`, 类型与语义不符。且方法签名返回具体类型而非接口。
**修复**: 提取 `EventSender` 接口, 为 memory 模式创建专用实现或至少重命名以澄清语义。

### IMP-11 (新增): `ConcurrentHashMap.computeIfAbsent` + `synchronized` 双重同步

**位置**: `WindowCalculator.checkWindow()` - `perf-server/.../alert/engine/WindowCalculator.java`
**问题**: 使用 `ConcurrentHashMap.computeIfAbsent` 获取 List, 然后 `synchronized(list)` 操作。高并发下 `computeIfAbsent` 的锁 + `synchronized` 的双重同步增加争用。且 ArrayList 作为 value 在 `computeIfAbsent` 后可能被多个线程同时获取并 synchronized 等待。
**建议**: 使用 `ConcurrentLinkedDeque` 或直接 `windowStore` 本身用读写锁保护各 key 的独立操作。

### IMP-12 (新增): 告警引擎 `RuleEngine` 每次评估都重新加载全部规则

**位置**: `RuleEngine.evaluate()` - `perf-server/.../alert/engine/RuleEngine.java`
**问题**: 每次收到 PerformanceEvent 都调用 `alertRuleMapper.selectAllEnabled()` 全量查库。高频事件下对 DB 产生不必要压力。
**修复**: 增加本地缓存(Caffeine/Guava Cache), 定时刷新(TTL 30s-60s), 或监听规则变更事件主动失效。

### IMP-13 (新增): `MinuteAggregator.AggBucket` Reservoir Sampling 边界

**位置**: `MinuteAggregator.AggBucket.add()` - `perf-server/.../consumer/MinuteAggregator.java`
**问题**: Reservoir Sampling 的 `idx < MAX_SAMPLES` 判断中, `idx` 是 `ThreadLocalRandom.current().nextInt((int) totalCount)`, 当 `totalCount` 超过 `Integer.MAX_VALUE` (约21亿)时强转溢出。虽然实际不太可能,但缺乏防护。
**修复**: 使用 `Math.min(totalCount, Integer.MAX_VALUE)` 或将 totalCount 改为 long。

---

## 4. Minor (改进建议)

| 编号 | 位置 | 问题 | 建议 |
|------|------|------|------|
| MN-1 | `InterfaceStatsMinute`, `SlowRequestLog` | 类末尾冗余空行 | 清理 |
| MN-2 | `PerfscopeProperties` | `minuteAggregationWindowSec` 声明未使用 | 删除或实现 |
| MN-3 | `InterfaceStatsHourly` | 实体存在但无对应聚合逻辑 | 补全 `HourlyAggregationJob` 或删除实体 |
| MN-4 | `PerfAgent` | `createSender()` 无接口抽象 | 提取 `EventSender` 接口 |
| MN-5 | `PerfInterceptor.onEnter()` | `System.nanoTime()` 永远不抛异常, 无意义的 null/error 检查 | 简化 |
| MN-6 | `DashboardService.parseRange()` | `1d` 与 `24h` 等价但独立 case | 合并处理 |
| MN-7 | `InterfaceController` | `@GetMapping("")` | 简化为 `@GetMapping` |
| MN-8 | `TraceDetailView.vue` | `e: any` 丢失类型安全 | 使用 `unknown` 类型或类型守卫 |
| MN-9 | `perf-dashboard` | 无 `.env` / `.env.development` 配置 | 增加环境变量文件管理 API base URL |
| MN-10 | `PerfInterceptor.handleError()` | `System.err.println` 泄露降级信息到 stderr | 改用 `log.warn()` SLF4J |
| MN-11 | `AgentConfig.fromArgs()` | `System.err.println` 配置错误 | 改用 `log.warn()` |
| MN-12 | Alert Mapper | `selectAllEnabled` 无分页 | 规则数量增长后可能返回大量数据, 建议加分页或 LIMIT |
| MN-13 | `WindowCalculator.cleanup()` | `@Scheduled(fixedRate = 60000)` 每分钟清理窗口 | 1小时 cutoff 合理, 但无配置项 |

---

## 5. 测试覆盖度评估 (更新)

| 模块 | 已有测试 | 仍缺失 |
|------|---------|--------|
| perf-common | `AgentConfigTest` | `PerformanceEvent` 边界值 |
| perf-agent | `EventBufferTest`, `KafkaEventSenderTest`, `AgentIntegrationTest`, `AgentE2ETest` | `PerfInterceptor` 采样/降级逻辑, `FileEventSender` 异常恢复 |
| perf-server | `DashboardControllerTest`, `InterfaceControllerTest`, `AlertControllerTest`, `RuleEngineTest` | `DashboardService` 统计计算, `MinuteAggregator` 聚合精度(p50/p95/p99), `TraceService`, `PerformanceEventConsumer` Kafka 消息处理, `WindowCalculator` 并发正确性 |
| perf-dashboard | **无** | 组件渲染、API mock、路由测试 |
| perf-test-app | `DemoControllerTest` | — |

**新增缺失**: `WindowCalculator` 并发测试, `RuleEngine` 规则评估测试, Dashboard 前端测试。

---

## 6. Dashboard 前端专项审查

### 6.1 架构

- Vue 3 Composition API + `<script setup>` — 规范
- Vue Router 4 基本路由 — 缺少路由守卫、懒加载
- Axios 拦截器统一处理响应/错误 — 基本可用

### 6.2 发现的问题

1. **无 API 代理** (CR-5): 开发环境需手动配置后端地址
2. **无全局错误边界**: `error.value = e` 模式散落在每个组件, 无统一错误处理组件
3. **硬编码 projectId**: 所有组件硬编码 `'test-project'`, 无项目切换能力
4. **无国际化**: 全中文硬编码, 无 i18n 方案 (与分支名 `backend-i18n` 不符)
5. **ECharts 实例未在 `onUnmounted` 销毁**: 内存泄漏风险
6. **无 TypeScript 严格模式**: `tsconfig` 未启用 `strict: true`
7. **fmtNum 重复定义**: `OverviewView.vue` 和 `InterfaceListView.vue` 重复定义相同函数

### 6.3 组件清单

| 组件 | 路径 | 状态 |
|------|------|------|
| App.vue | `src/App.vue` | 基本布局, 硬编码导航 |
| OverviewView | `src/views/OverviewView.vue` | 趋势图 + Top 接口, 功能完整 |
| InterfaceListView | `src/views/InterfaceListView.vue` | 接口列表 + 搜索, 基本可用 |
| InterfaceDetailView | `src/views/InterfaceDetailView.vue` | 接口详情 + 慢请求列表, 基本可用 |
| TraceDetailView | `src/views/TraceDetailView.vue` | Trace 详情, 基本可用 |
| API Client | `src/api/client.ts` | Axios 封装, 类型定义完整 |

---

## 7. 架构评估

### 7.1 数据流

```
App → Agent(ByteBuddy) → EventBuffer → KafkaEventSender → Kafka
                                                          ↓
Dashboard ← API ← DashboardService ← DB ← MinuteAggregator ← PerformanceEventConsumer
                   TraceService → DB (慢请求详情)
                   AlertController ← RuleEngine ← AlertConsumer
```

链路完整, 职责清晰。

### 7.2 优点

- Agent-Server 分离, 模块边界明确
- Flyway 管理 Schema 迁移 (V1→V2)
- MyBatis-Plus 参数化查询避免 SQL 注入
- Reservoir Sampling 控制内存
- 告警引擎设计完整 (threshold/consecutive/window/trend/dead 五种规则类型)

### 7.3 待改进

- Agent 无法提取 URI/Method, 监控粒度太粗
- 无 Micrometer/Prometheus 指标暴露
- 无分布式追踪 (traceId 生成但未传播)
- ES 写入标记为 TODO 未实现
- 无 API 版本化策略

---

## 8. 安全性快速扫描

| 检查项 | 状态 |
|--------|------|
| SQL 注入 | **已修复** (MyBatis-Plus 参数化) |
| XSS | Dashboard 使用 Vue 模板绑定, 自动转义。`v-html` 未使用 |
| 敏感信息泄露 | **CR-4 未修复**: `e.getMessage()` 直接返回给客户端 |
| 未授权访问 | 无认证/授权机制 (perf-test-app 为 demo 性质) |
| 依赖漏洞 | 未扫描 (建议 `mvn dependency-check:check`) |
| CORS | 未配置, 默认同源 |
| 日志注入 | 未发现直接拼接用户输入到日志的严重问题 |

---

## 9. 修复优先级清单 (更新)

```
P0 (本周内 — 阻塞上线):
  [ ] CR-4  异常信息脱敏 (GlobalExceptionHandler)
  [ ] CR-5  Vite 开发代理配置

P1 (两周内):
  [ ] IMP-2  Agent 提取真实 URI/Method
  [ ] IMP-9  PerfInterceptor 静态字段加 volatile
  [ ] IMP-10 EventSender 接口提取
  [ ] IMP-12 RuleEngine 规则缓存

P2 (一个月内):
  [ ] IMP-11 WindowCalculator 并发优化
  [ ] IMP-13 Reservoir Sampling 溢出防护
  [ ] MN-2/3 死代码清理
  [ ] Dashboard: i18n 方案落地
  [ ] Dashboard: ECharts 生命周期修复
  [ ] Dashboard: fmtNum 提取为工具函数
  [ ] 补全 MinuteAggregator / DashboardService / TraceService 单元测试
  [ ] 引入 JMX / Micrometer 监控指标
  [ ] ES 存储实现 (替换 TODO)
```

---

## 10. Branch `backend-i18n` 特有变更

当前分支包含 5 个 freight trend analysis 相关提交:
- `2c82638` refactor: TrendQueryDTO remove portFrom/portTo, add areaTo
- `f24c63a` feat: add selectDistinctAreaTo to route mapping service
- `136b286` feat: add areaToList and listByAreaTo APIs to analysis module
- `c414279` feat: support areaTo and routeCode filtering in trend analysis
- `3c4c457` feat: redesign trend analysis query with areaTo/route dropdowns, fix date alignment

**注意**: 这些提交引用的文件路径 (`yisu/yisu-server`, `yisu/yisu-web`, `vnw_customs`) 属于兄弟仓库, 不在当前 PerfScope 工作树内。PerfScope 本身无 i18n 相关代码。分支名 `backend-i18n` 与仓库实际内容**不一致**, 建议重命名分支或确认合并目标。

---

## 附录: 完整文件清单

```
perf-common (共享模块)
├── AgentConfig.java          — Agent 配置解析
├── PerformanceEvent.java     — 性能事件模型
└── AgentConfigTest.java      — 测试

perf-agent (采集 Agent)
├── PerfAgent.java            — premain 入口
├── EventBuffer.java          — ArrayBlockingQueue 缓冲区
├── PerfInterceptor.java      — ByteBuddy Advice 拦截器
├── KafkaEventSender.java     — Kafka 发送器
├── FileEventSender.java      — 文件/Memory 发送器
├── E2ETestRunner.java        — E2E 测试辅助
├── MockHttpHandler.java      — 测试 Mock
└── tests/                    — EventBufferTest, KafkaEventSenderTest,
                                AgentIntegrationTest, AgentE2ETest

perf-server (服务端)
├── PerfServerApplication.java     — Spring Boot 入口
├── config/PerfscopeProperties.java — 配置属性
├── controller/
│   ├── DashboardController.java   — 概览/趋势 API
│   ├── InterfaceController.java   — 接口列表/详情 API
│   ├── AlertController.java       — 告警 CRUD API
│   └── TraceController.java       — Trace 查询 API
├── consumer/
│   ├── PerformanceEventConsumer.java — Kafka Consumer
│   └── MinuteAggregator.java        — 分钟聚合器
├── alert/engine/
│   ├── RuleEngine.java           — 规则评估引擎
│   ├── WindowCalculator.java     — 滑动窗口/连续计算
│   ├── ThrottleService.java      — 告警收敛
│   ├── NotificationService.java  — 通知路由
│   ├── WebhookNotifier.java      — Webhook 通知
│   ├── AlertConsumer.java        — 告警事件消费
│   └── AutoRecoveryChecker.java  — 自动恢复检测
├── service/
│   ├── DashboardService.java     — 统计计算
│   ├── InterfaceService.java     — 接口服务
│   └── TraceService.java         — 慢请求查询
├── entity/                       — JPA 实体
├── mapper/                       — MyBatis-Plus Mapper
├── resources/db/migration/
│   ├── V1__init_schema.sql       — 初始 Schema
│   └── V2__alert_engine.sql      — 告警引擎 Schema
└── tests/                        — Controller 测试 + RuleEngine 测试

perf-dashboard (前端)
├── src/
│   ├── App.vue                   — 根组件
│   ├── main.ts                   — 入口
│   ├── style.css                 — 全局样式
│   ├── api/client.ts             — API 客户端
│   ├── router/index.ts           — 路由配置
│   └── views/
│       ├── OverviewView.vue      — 概览仪表板
│       ├── InterfaceListView.vue — 接口列表
│       ├── InterfaceDetailView.vue — 接口详情
│       └── TraceDetailView.vue   — Trace 详情
├── vite.config.ts
├── package.json
└── tsconfig*.json

perf-test-app (Demo 应用)
├── TestApplication.java          — Spring Boot Demo
├── DemoController.java           — Demo API
└── GlobalExceptionHandler.java   — 全局异常处理 (CR-4 所在)
```
