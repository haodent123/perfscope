# 代码审查遗留项跟踪

> 对应审查报告: [code-review-report.md](./code-review-report.md)
> 记录日期: 2026-05-17

---

## P0-Critical（已修复）

- [x] CR-1 SQL 注入 — `TraceService.listByInterface()` 改用 `Page` 对象
- [x] CR-2 upsert avg_ms 公式 — 使用 MySQL 变量保存旧值
- [x] CR-3 System.out.println — 替换为 SLF4J
- [x] CR-4 异常信息泄露 — 返回通用错误 + traceId

---

## P1-Important（已修复 / 部分修复）

- [x] IMP-1 AggBucket 内存与性能 — Reservoir Sampling + 排序快照缓存
- [x] IMP-3 AgentConfig 解析容错 — try-catch NumberFormatException
- [x] IMP-4 FileEventSender 文件滚动 — 按小时滚动
- [x] IMP-5 删除未使用字段 maxCpuPercent/maxMemoryMb
- [x] IMP-6 captureStackTrace 越界防御
- [x] IMP-8 EventBufferTest 命名修正
- [ ] **IMP-2 Agent 提取真实 URI/Method** — 未修复。当前 Advice 拦截的是方法入口，无法直接获取 `HttpServletRequest`。需要引入 `RequestAdapter` 层，通过 `@Advice.AllArguments` 反射提取参数，或改用 MethodDelegation 方式获取请求对象。影响：Dashboard 所有接口统计聚合到 "unknown"，失去监控意义。

---

## P2-Minor（已修复）

- [x] MN-1 清理空行
- [x] MN-2 删除未使用配置 minuteAggregationWindowSec
- [x] MN-3 补全 HourlyAggregationJob
- [x] MN-4 createSender 返回 EventSender 接口
- [x] MN-5 移除 nanoTime() 多余 try-catch
- [x] MN-6 parseRange 合并 case
- [x] MN-7 interceptClasses 类存在性校验
- [x] MN-8 @GetMapping 简化

---

## 架构级遗留（未在本次修复）

| 编号 | 事项 | 影响 | 建议排期 |
|------|------|------|----------|
| **ARCH-1** | RequestAdapter 统一接口提取层 | Agent 无法提取真实 URI，Dashboard 数据无意义 | Phase 3 或独立迭代 |
| **ARCH-2** | JMX / Micrometer 监控指标 | 运行时可观测性为零，故障排查困难 | Phase 3 |
| **ARCH-3** | 数据 retention 定时清理 | minute_stats 30 天 / hourly 90 天承诺无法兑现 | Phase 3 |
| **ARCH-4** | ES 慢请求明细写入 | `PerformanceEventConsumer` 中标记 TODO | Phase 3 |
| **ARCH-5** | 测试硬编码 jar 路径版本号 | 版本升级后 E2E 测试需手动同步 | 后续维护 |

---

## 待办

- [ ] TraceController.listByInterface `Page` 改造后需补全集成测试
- [ ] `HourlyAggregationJob` 每小时聚合逻辑需补充单元测试（边界：跨天、空数据）
