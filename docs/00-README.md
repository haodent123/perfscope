# Perfscope 模块细化方案文档索引

> 本文档为 Perfscope 性能监控平台各子系统细化方案的入口索引。  
> 总方案: [`性能监控平台设计方案-v2.1.md`](../性能监控平台设计方案-v2.1.md)

---

## 文档清单

| 编号 | 文档 | 模块 | 对应总方案章节 | 状态 |
|------|------|------|---------------|------|
| 00 | 本文档 | 索引 + 术语表 | — | ✅ |
| 01 | [Agent 采集层细化方案](01-agent-collection-layer.md) | Java Agent / 多语言 SDK / 网关插件 | 3.1 | ✅ |
| 02 | [数据传输层细化方案](02-data-transport-layer.md) | Kafka / OTel Collector / 采样策略 | 3.2 | ✅ |
| 03 | [数据存储层细化方案](03-data-storage-layer.md) | MySQL / ES / ClickHouse / Redis | 3.3 + 第四章 | ✅ |
| 04 | [API 服务与看板细化方案](04-api-and-dashboard.md) | Spring Boot API / Vue3 前端 | 3.4 | ✅ |
| 05 | [告警引擎细化方案](05-alert-engine.md) | 规则引擎 / 通知 / 收敛 | 3.5 | ✅ |
| 06 | [LLM 分析引擎细化方案](06-llm-analysis-engine.md) | 异步分析 / Prompt / 代码切片 | 3.6 | ✅ |
| 07 | [安全与权限体系细化方案](07-security-and-compliance.md) | RBAC / 脱敏 / 加密 / 审计 | 第五章 | ✅ |
| 08 | [部署与运维手册](08-deployment-and-operations.md) | K8s / HA / 监控 / 混沌测试 | 第六章 + 第八章 | ✅ |

> 图例: ✅ 已完成 / 🚧 进行中 / ⏳ 待开始

---

## 系统架构总览

```
┌─────────────────────────────────────────────────────────────┐
│  Dashboard (Vue3 + ECharts)                                  │
│  /overview /interfaces /traces /config /alerts              │
└──────────────────────┬──────────────────────────────────────┘
                       │ REST API
┌──────────────────────┴──────────────────────────────────────┐
│  API Service (Spring Boot)                                   │
│  Dashboard API │ Stats API │ Analysis API │ Alert API       │
└──────────────────────┬──────────────────────────────────────┘
                       │
    ┌──────────────────┼──────────────────┐
    │                  │                  │
┌───┴───┐      ┌──────┴──────┐    ┌──────┴──────┐
│ MySQL │      │ ClickHouse  │    │ Elasticsearch│
│ 核心  │      │ OLAP 聚合   │    │ 明细检索     │
└───────┘      └─────────────┘    └─────────────┘
                       │
               ┌───────┴───────┐
               │     Redis     │
               │ 缓存 + 队列   │
               └───────┬───────┘
                       │
          ┌────────────┴────────────┐
          │      Kafka Cluster      │
          │  perf.requests.v1       │
          │  perf.slow-requests.v1  │
          │  perf.alerts.v1         │
          └────────────┬────────────┘
                       │
         ┌─────────────┴─────────────┐
         │  OpenTelemetry Collector  │
         │  (可选统一接入层)          │
         └─────────────┬─────────────┘
                       │
    ┌──────────────────┼──────────────────┐
    │                  │                  │
┌───┴───┐      ┌──────┴──────┐    ┌──────┴──────┐
│ Java  │      │  Python/Go  │    │ Nginx/网关  │
│ Agent │      │   SDK       │    │   插件      │
└───────┘      └─────────────┘    └─────────────┘
```

---

## 模块依赖关系

```
01 Agent 采集层 ──→ 02 数据传输层 ──→ 03 数据存储层
    │                    │                  │
    └────────────────────┘                  │
                         │                  │
                         ▼                  ▼
              04 API 服务与看板 ←────────────┘
              05 告警引擎 ←───────────────────┘
              06 LLM 分析引擎 ←────────────────┘
                         │
                         ▼
              07 安全与权限体系 (横跨所有模块)
              08 部署与运维手册 (依赖所有模块选型)
```

---

## 术语表

| 术语 | 英文 | 说明 |
|------|------|------|
| 插桩 | Instrumentation | 在代码运行时插入监控逻辑的技术 |
| Byte Buddy | Byte Buddy | Java 字节码操作框架，用于运行时类转换 |
| ASM | ASM | 底层 Java 字节码操作框架，性能更高但维护成本高 |
| OTel | OpenTelemetry | 云原生可观测性标准，提供 API/SDK/Collector |
| Collector | OTel Collector | 统一接收、处理和导出遥测数据的代理 |
| Kafka | Apache Kafka | 分布式流处理平台，用作消息队列 |
| Topic | Topic | Kafka 中的消息主题 |
| Partition | Partition | Topic 的分区，用于并行消费 |
| RF | Replication Factor | Kafka 副本因子 |
| ISR | In-Sync Replicas | Kafka 同步副本集合 |
| Schema Registry | Schema Registry | 消息格式版本管理中心 |
| ES | Elasticsearch | 分布式搜索和分析引擎 |
| ILM | Index Lifecycle Management | ES 索引生命周期管理策略 |
| ClickHouse | ClickHouse | 列式 OLAP 数据库，用于聚合查询 |
| Redis | Redis | 内存数据结构存储，用于缓存和队列 |
| Sentinel | Redis Sentinel | Redis 高可用方案（哨兵） |
| MGR | MySQL Group Replication | MySQL 组复制高可用方案 |
| HPA | Horizontal Pod Autoscaler | K8s 水平自动扩缩容 |
| CEP | Complex Event Processing | 复杂事件处理，如 Flink CEP |
| RBAC | Role-Based Access Control | 基于角色的访问控制 |
| JWT | JSON Web Token | 令牌认证机制 |
| KMS | Key Management Service | 密钥管理服务 |
| SSE | Server-Sent Events | 服务器推送事件，用于配置热更新 |
| CoT | Chain of Thought | 思维链，LLM 推理方法 |
| Few-shot | Few-shot Learning | 少样本学习，LLM Prompt 工程技巧 |
| AST | Abstract Syntax Tree | 抽象语法树，用于代码分析 |
| PII | Personally Identifiable Information | 个人身份信息 |
| SLA | Service Level Agreement | 服务等级协议 |
| SLO | Service Level Objective | 服务等级目标 |
| Spill File | Spill File | Agent 本地溢写文件，Kafka 不可用时兜底 |
| Drop-head | Drop-head | 队列满时丢弃最旧数据的策略 |

---

## 阅读指南

1. **新成员入门**: 先读总方案 v2.1 → 再读本文档索引 → 按需深入各子系统
2. **后端开发**: 重点阅读 03 存储层 + 04 API 服务 + 05 告警引擎
3. **Agent 开发**: 重点阅读 01 Agent 采集层 + 02 数据传输层
4. **前端开发**: 重点阅读 04 API 服务与看板（接口定义章节）
5. **运维/SRE**: 重点阅读 08 部署与运维手册
6. **安全合规**: 重点阅读 07 安全与权限体系

---

## 变更日志

| 日期 | 版本 | 变更内容 |
|------|------|---------|
| 2026-05-17 | v1.0 | 初始创建，拆分 8 个模块细化方案 |
