# Perfscope 代码审查报告

> **审查日期**: 2026-05-17  
> **审查范围**: perf-common / perf-agent / perf-server / perf-test-app 全量代码  
> **代码统计**: ~2,932 行主代码 + ~549 行测试代码  
> **技术栈**: Java 17, Spring Boot 3.2.5, ByteBuddy 1.14.14, Kafka 3.6.1, MyBatis-Plus

---

## 1. 执行摘要

| 维度 | 评分 | 说明 |
|------|------|------|
| 架构设计 | ⭐⭐⭐⭐☆ | 模块划分清晰，Agent-Server 分离合理 |
| 代码质量 | ⭐⭐⭐☆☆ | 存在 SQL 注入、性能隐患、调试代码未清理等问题 |
| 测试覆盖 | ⭐⭐⭐☆☆ | 基础功能有测，核心聚合逻辑和边界条件缺失 |
| 生产就绪 | ⭐⭐☆☆☆ | 大量 `System.out.println`，异常信息泄露，监控缺失 |

**审查结论**: 项目骨架完整，核心链路已跑通，但在**安全性、性能、可观测性**三方面距离生产上线尚有显著差距。建议按下方优先级逐条修复后重新审查。

---

## 2. Critical（阻塞上线）

### CR-1: SQL 注入漏洞

**位置**: `TraceService.listByInterface()`  
**问题**: 直接拼接用户输入到 SQL
```java
.last("LIMIT " + ((page - 1) * size) + ", " + size)  // 可控参数注入
```
**风险**: 攻击者可通过构造 `size` 参数执行任意 SQL。  
**修复建议**: 使用 MyBatis-Plus 的 `Page` 对象或参数化占位符：
```java
Page<SlowRequestLog> page = new Page<>(pageNum, size);
slowRequestLogMapper.selectPage(page, queryWrapper);
```

---

### CR-2: `upsert` SQL 平均值计算逻辑错误

**位置**: `InterfaceStatsMinuteMapper.upsert()`  
**问题**: ON DUPLICATE KEY UPDATE 中 `avg_ms` 公式使用了会被更新的 `total_count`
```sql
avg_ms = (avg_ms * total_count + VALUES(avg_ms) * VALUES(total_count)) 
         / (total_count + VALUES(total_count))
```
**风险**: 在 MySQL 中，`ON DUPLICATE KEY UPDATE` 的赋值顺序不保证原子性。右侧的 `total_count` 在语句执行期间可能已被 `VALUES(total_count)` 覆盖，导致加权平均计算结果不可预期。  
**修复建议**: 使用 MySQL 变量保存旧值，或拆分为两步（先 SELECT 再 UPDATE/INSERT）。

---

### CR-3: Agent 核心拦截器输出大量调试日志到 stdout

**位置**: `PerfInterceptor.onEnter()` / `onExit()`, `PerfAgent.premain()`  
**问题**: 每个被拦截的方法调用都会触发 `System.out.println`，高并发下：
- 严重拖慢业务请求（同步 IO）
- 打爆磁盘日志
- 无级别控制，无法关闭

**修复建议**: 全部替换为 SLF4J，且默认使用 `trace/debug` 级别，上线前关闭或采样输出：
```java
// 替换前
System.out.println("[PerfInterceptor] ENTER");
// 替换后
if (log.isTraceEnabled()) log.trace("[Perfscope] Interceptor enter");
```

---

### CR-4: 异常信息直接暴露给客户端

**位置**: `GlobalExceptionHandler.handleException()`  
**问题**:
```java
return ApiResponse.error(500, "Internal server error: " + e.getMessage());
```
**风险**: 可能泄露数据库连接信息、SQL 结构、文件路径等敏感信息。  
**修复建议**:
```java
log.error("[Perfscope] Unhandled exception", e);
return ApiResponse.error(500, "Internal server error. TraceId: " + generateTraceId());
```

---

## 3. Important（建议修复）

### IMP-1: `MinuteAggregator` 内存与性能隐患

**位置**: `MinuteAggregator.AggBucket`  
**问题 1（内存）**: `durations` 列表在 `flushAll()` 前只增不减，高频接口可能在 1 分钟内积累数万甚至数十万条记录，导致内存膨胀。

**问题 2（性能）**: `percentile()` 每次调用都 `stream().sorted()`，而 `flushAll()` 中会调用 3 次（p50, p95, p99），时间复杂度为 O(3n log n)。

**修复建议**: 采用流式近似算法（如 P² 算法）或限制 `durations` 最大容量（如 10,000 条，超出后采用 Reservoir Sampling）。

---

### IMP-2: Agent 未提取真实请求路径

**位置**: `PerfInterceptor.onExit()`  
**问题**: `interfacePath` 固定写死为 `"unknown"`，`httpMethod` 固定为 `"UNKNOWN"`。
```java
event.setInterfacePath("unknown");
event.setHttpMethod("UNKNOWN");
```
**影响**: Dashboard 的所有接口统计会聚合到同一条 "unknown" 记录上，失去监控意义。  
**修复建议**: 通过 ByteBuddy 的 `@Advice.Origin` 或 `@Advice.AllArguments` 获取 `HttpServletRequest` / `ServerHttpRequest` 对象，从中提取 URI 和 Method。

---

### IMP-3: `AgentConfig.fromArgs()` 解析异常未处理

**位置**: `AgentConfig.fromArgs()`  
**问题**: `Long.parseLong()` / `Double.parseLong()` 在参数非法时直接抛出 `NumberFormatException`，导致 Agent 启动失败且无友好提示。

**修复建议**: 包装解析逻辑，参数非法时使用默认值并打印警告。

---

### IMP-4: `FileEventSender` 产生大量小文件

**位置**: `FileEventSender.sendBatch()`  
**问题**: 文件名精度到秒 `yyyyMMdd_HHmmss`，每批数据都可能新建文件。
**风险**: 高频场景下产生海量小文件，影响文件系统和后续分析。  
**修复建议**: 按小时或天滚动，或复用同一文件直到大小/时间阈值。

---

### IMP-5: `maxCpuPercent` / `maxMemoryMb` 配置未生效

**位置**: `AgentConfig`  
**问题**: 声明了 `maxCpuPercent = 5.0` 和 `maxMemoryMb = 128`，但代码中无任何地方读取或使用这两个字段。  
**建议**: 删除未使用的字段，或实现资源熔断逻辑（如超过阈值时自动提升采样率或暂停采集）。

---

### IMP-6: `captureStackTrace()` 存在越界风险且低效

**位置**: `PerfInterceptor.captureStackTrace()`  
**问题**:
```java
int limit = Math.min(stack.length, 50);
for (int i = 3; i < limit; i++)  // i=3 的魔法数字，且 stack.length 可能 < 3
```
**修复建议**:
```java
int skip = Math.min(stack.length, 3); // 防御性编程
int limit = Math.min(stack.length, 50);
```

---

### IMP-7: 测试代码硬编码路径与版本号

**位置**: `AgentIntegrationTest`, `AgentE2ETest`  
**问题**:
```java
String agentJar = System.getProperty("user.dir") + "/target/perf-agent-1.0.0-SNAPSHOT.jar";
```
**风险**: 版本号变更后测试直接失败；Windows 路径分隔符问题。  
**修复建议**: 使用 Maven 的 `@MavenTargetPath` 或运行时从 classpath 解析。

---

### IMP-8: `EventBufferTest.testDropHeadWhenFull` 命名误导

**位置**: `EventBufferTest.testDropHeadWhenFull()`  
**问题**: 测试名暗示"丢弃头部(drop head)"，但实际 `ArrayBlockingQueue.offer()` 行为是"队列满时丢弃当前元素(tail)"，即拒绝新数据而非丢弃旧数据。  
**建议**: 重命名为 `testRejectWhenFull` 以符合实际语义。

---

## 4. Minor（改进建议）

| 编号 | 位置 | 问题 | 建议 |
|------|------|------|------|
| MN-1 | `InterfaceStatsMinute`, `SlowRequestLog` | 类末尾存在 30+ 行空行 | 删除冗余空行，保持代码整洁 |
| MN-2 | `PerfscopeProperties` | `minuteAggregationWindowSec` 声明未使用 | 删除或实现动态聚合窗口 |
| MN-3 | `InterfaceStatsHourly` | 实体存在但无对应聚合/定时任务 | 补全小时级聚合逻辑或删除实体 |
| MN-4 | `PerfAgent` | `createSender()` 返回 `Object` 而非接口 | 提取 `EventSender` 接口，增强类型安全 |
| MN-5 | `PerfInterceptor.onEnter()` | `try-catch` 包裹 `System.nanoTime()` | `nanoTime()` 永不抛异常，无需 try-catch |
| MN-6 | `DashboardService.parseRange()` | `1d` 与 `24h` 等价但独立 case | 合并处理，减少重复逻辑 |
| MN-7 | `PerfAgent` | 未验证 `config.getInterceptClasses()` 的类名有效性 | 增加类存在性检查，提前报错 |
| MN-8 | `InterfaceController` | `@GetMapping("")` 可简化为 `@GetMapping` | 遵循 Spring 惯用写法 |

---

## 5. 测试覆盖度评估

| 模块 | 已有测试 | 缺失测试 |
|------|---------|---------|
| perf-common | `AgentConfigTest` | `PerformanceEvent` 边界值（null timestamp、negative duration） |
| perf-agent | `EventBufferTest`（并发、基本功能）<br>`KafkaEventSenderTest`<br>`AgentIntegrationTest`<br>`AgentE2ETest` | `PerfInterceptor` 采样逻辑、降级逻辑<br>`FileEventSender` 文件滚动、异常恢复<br>Sender 发送失败 spill 回灌 |
| perf-server | `DashboardControllerTest`<br>`InterfaceControllerTest` | `DashboardService` 统计计算正确性<br>`MinuteAggregator` 聚合精度（p50/p95/p99）<br>`TraceService` SQL 正确性<br>`PerformanceEventConsumer` Kafka 消息处理 |
| perf-test-app | `DemoControllerTest` | — |

---

## 6. 架构与设计建议

### 6.1 引入统一接口提取层
当前 Agent 直接硬编码了 `Filter` / `DispatcherServlet` / `DispatcherHandler` 的拦截逻辑，但无法提取 URI。建议增加适配器层：
```java
public interface RequestAdapter {
    String getUri(Object request);
    String getMethod(Object request);
    int getStatusCode(Object response);
}
// 实现：ServletRequestAdapter / ReactiveRequestAdapter
```

### 6.2 可观测性补齐
- Agent 侧暴露 JMX MBean：采集事件数、丢弃数、缓冲区大小、降级状态
- Server 侧增加 Micrometer 指标：Kafka consumer lag、聚合 flush 耗时、DB upsert 耗时
- 统一日志格式（JSON），接入 traceId

### 6.3 数据 retention
`PerfscopeProperties` 声明了 `minuteRetentionDays=30` / `hourlyRetentionDays=90`，但代码中无定时清理逻辑。建议增加 Spring Scheduling 任务或数据库事件。

### 6.4 Schema 管理
已存在 Flyway 脚本 `V1__init_schema.sql`，建议后续变更通过 `V2__xxx.sql` 管理，避免手动改表。

---

## 7. 修复优先级清单

```
P0 (本周内):
  [ ] CR-1  SQL 注入修复
  [ ] CR-2  upsert avg_ms 公式修正
  [ ] CR-3  移除/降级所有 System.out.println
  [ ] CR-4  异常信息脱敏

P1 (两周内):
  [ ] IMP-1  AggBucket 内存与性能优化
  [ ] IMP-2  Agent 提取真实 URI/Method
  [ ] IMP-3  AgentConfig 参数解析容错
  [ ] IMP-4  FileEventSender 文件滚动策略优化
  [ ] IMP-5  删除或实现 maxCpuPercent/maxMemoryMb

P2 (一个月内):
  [ ] MN-1  清理空行等代码整洁度问题
  [ ] 补全 MinuteAggregator / DashboardService / TraceService 单元测试
  [ ] 引入 EventSender 接口，重构 Kafka/File Sender
  [ ] 补齐 JMX / Micrometer 监控指标
```

---

## 8. 附录：快速扫描清单

- [x] 是否存在 SQL 注入 → **发现 CR-1**
- [x] 是否存在敏感信息泄露 → **发现 CR-4**
- [x] 是否存在资源泄露/未关闭 → 未发现严重问题
- [x] 是否存在并发安全问题 → `AggBucket.add()` 已加 `synchronized`，但 `ConcurrentHashMap` + `synchronized` 有优化空间
- [x] 是否存在内存泄漏风险 → **发现 IMP-1**
- [x] 是否混用日志框架 → **大量 System.out + SLF4J 混用**
- [x] 是否有 TODO 未处理 → `PerformanceEventConsumer` 中有 `// 3. TODO: ES write`
- [x] 是否有死代码/未使用配置 → **发现 IMP-5, MN-2, MN-3**
