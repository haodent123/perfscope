# 02 — 数据传输层细化方案

> 模块: Data Transport Layer  
> 对应总方案: [3.2 消息队列与数据传输](../性能监控平台设计方案-v2.1.md#32-消息队列与数据传输)  
> 版本: v1.0 | 日期: 2026-05-17

---

## 目录

1. [概述](#1-概述)
2. [架构设计](#2-架构设计)
3. [Kafka Topic 设计](#3-kafka-topic-设计)
4. [Schema Registry](#4-schema-registry)
5. [OpenTelemetry Collector](#5-opentelemetry-collector)
6. [采样策略详解](#6-采样策略详解)
7. [消费者组设计](#7-消费者组设计)
8. [核心流程](#8-核心流程)
9. [配置说明](#9-配置说明)
10. [实现要点](#10-实现要点)
11. [验收标准](#11-验收标准)
12. [附录](#12-附录)

---

## 1. 概述

### 1.1 模块职责

数据传输层负责接收 Agent 采集的性能事件，提供**高吞吐、低延迟、高可靠**的消息传输与处理能力。核心职责：

1. **消息接入**: 接收来自各语言 Agent / SDK 的性能事件
2. **协议转换**: 统一转换为内部消息格式（OTLP → 内部 JSON）
3. **采样处理**: 执行头部采样（Head-based）和尾部采样（Tail-based）
4. **消息路由**: 按事件类型路由到不同 Topic
5. **消费者调度**: 管理多消费者组的消费、聚合、告警、归档

### 1.2 设计目标

| 目标 | 指标 |
|------|------|
| 吞吐 | 单 Broker > 100MB/s，集群 > 500MB/s |
| 延迟 | 端到端（Agent → Kafka → Consumer）< 5s (p99) |
| 可靠性 | 消息不丢失（min.insync.replicas=2） |
| 扩展性 | Topic Partition 可在线扩容 |
| 兼容性 | 支持消息格式版本演进（Schema Registry） |

### 1.3 模块边界

```
上游: Agent 采集层 (01) ──→ 性能事件 JSON / OTLP
                              │
                              ▼
┌─────────────────────────────────────────────────────────────┐
│                    数据传输层 (本模块)                        │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐ │
│  │ OTel        │  │  Sampling   │  │ Kafka Cluster       │ │
│  │ Collector   │  │  (Head/     │  │ ├─ perf.requests    │ │
│  │ (可选)      │  │   Tail)     │  │ ├─ perf.slow-requests│ │
│  └─────────────┘  └─────────────┘  │ └─ perf.alerts      │ │
│                                     └─────────────────────┘ │
│  ┌─────────────────────────────────────────────────────────┐│
│  │ Consumer Group                                          ││
│  │ ├─ StatsConsumer    → MySQL + ES + ClickHouse          ││
│  │ ├─ AlertConsumer    → 规则引擎 → perf.alerts           ││
│  │ ├─ Flink Job        → 实时聚合 → ClickHouse             ││
│  │ └─ ArchiveConsumer  → 冷数据归档 → S3                   ││
│  └─────────────────────────────────────────────────────────┘│
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
下游: 数据存储层 (03) ←────── 聚合数据 / 明细数据 / 告警事件
```

---

## 2. 架构设计

### 2.1 整体架构

```
Agent / SDK                         数据传输层                         下游存储
   │                                    │                                │
   │  OTLP / JSON                      │                                │
   │ ────────────────────────────────> │                                │
   │                                   │                                │
   │                          ┌────────┴────────┐                     │
   │                          │ OTel Collector  │                     │
   │                          │ (可选层)         │                     │
   │                          │                 │                     │
   │                          │ ├─ Receiver     │                     │
   │                          │ ├─ Processor    │                     │
   │                          │ │  ├─ Sampling  │                     │
   │                          │ │  ├─ Enrich    │                     │
   │                          │ │  └─ Filter    │                     │
   │                          │ └─ Exporter     │                     │
   │                          └────────┬────────┘                     │
   │                                   │ Kafka Protocol                │
   │                                   ▼                               │
   │                          ┌─────────────────┐                     │
   │                          │  Kafka Cluster  │                     │
   │                          │  3 Brokers      │                     │
   │                          │  RF=3, ISR>=2   │                     │
   │                          └────────┬────────┘                     │
   │                                   │                             │
   │                                   ▼                             │
   │                    ┌──────────────────────────┐                │
   │                    │   Consumer Group         │                │
   │                    │   perf-scope-consumers   │                │
   │                    │                          │                │
   │                    │  ┌────────────────────┐  │                │
   │                    │  │ StatsConsumer (×4) │  │ ─────────────> │ MySQL + ES
   │                    │  └────────────────────┘  │                │
   │                    │  ┌────────────────────┐  │                │
   │                    │  │ AlertConsumer (×2) │  │ ─────────────> │ MySQL (alert_event)
   │                    │  └────────────────────┘  │                │
   │                    │  ┌────────────────────┐  │                │
   │                    │  │ Flink Job (实时聚合)│  │ ─────────────> │ ClickHouse
   │                    │  └────────────────────┘  │                │
   │                    │  ┌────────────────────┐  │                │
   │                    │  │ ArchiveConsumer (×1)│ │ ─────────────> │ S3 / MinIO
   │                    │  └────────────────────┘  │                │
   │                    └──────────────────────────┘                │
```

### 2.2 数据流时序

```
Agent          OTel Collector        Kafka          StatsConsumer      MySQL/ES
  │                  │                  │                  │              │
  │  OTLP Export     │                  │                  │              │
  │ ───────────────> │                  │                  │              │
  │                  │  Process         │                  │              │
  │                  │  (采样/脱敏)     │                  │              │
  │                  │ ───────────────> │                  │              │
  │                  │  Produce         │                  │              │
  │                  │ ───────────────> │                  │              │
  │                  │                  │  Poll            │              │
  │                  │                  │ <─────────────── │              │
  │                  │                  │                  │  Batch Insert│
  │                  │                  │                  │ ───────────> │
  │                  │                  │                  │  Commit      │
  │                  │                  │ ───────────────> │              │
```

---

## 3. Kafka Topic 设计

### 3.1 Topic 清单

```yaml
# perf.requests.v1 — 正常请求采样
name: perf.requests.v1
partitions: 16
replication_factor: 3
min.insync.replicas: 2
retention.ms: 86400000        # 24h
compression.type: lz4
max.message.bytes: 1048576    # 1MB
segment.ms: 3600000           # 1h roll

# perf.slow-requests.v1 — 慢请求 (100% 采集)
name: perf.slow-requests.v1
partitions: 16
replication_factor: 3
min.insync.replicas: 2
retention.ms: 604800000       # 7d
compression.type: lz4
max.message.bytes: 5242880    # 5MB (含堆栈可能较大)

# perf.alerts.v1 — 告警事件
name: perf.alerts.v1
partitions: 4
replication_factor: 3
min.insync.replicas: 2
retention.ms: 2592000000      # 30d
compression.type: lz4
max.message.bytes: 1048576
```

### 3.2 分区策略

```
Partition Key = hash(project_id + interface_path) % partition_count

设计理由:
  1. project_id 保证同一项目的数据落在有限分区，便于 Consumer 局部性
  2. interface_path 打散避免热点接口集中在一个分区
  3. 不使用 trace_id 是因为同一接口的聚合统计需要局部性

扩容策略:
  - 初始 16 分区，支撑 1000万事件/天
  - 扩容时: 新增分区 → 消费者重平衡 → 历史数据不迁移（只影响新数据）
  - 建议预留 2-4 倍容量，减少扩容频率
```

### 3.3 生产者配置 (Agent 端)

```properties
# Agent Kafka Producer 配置
bootstrap.servers=kafka:9092
key.serializer=org.apache.kafka.common.serialization.StringSerializer
value.serializer=org.apache.kafka.common.serialization.StringSerializer

# 可靠性
acks=1                          # 1 = leader确认即可（平衡性能与可靠性）
retries=3
retry.backoff.ms=1000
enable.idempotence=true         # 幂等生产者，防止重复

# 批量与压缩
batch.size=16384
linger.ms=100
compression.type=lz4
buffer.memory=33554432          # 32MB

# 超时
request.timeout.ms=30000
delivery.timeout.ms=120000
max.block.ms=60000
```

### 3.4 消费者配置

```properties
# Consumer Group 通用配置
group.id=perf-scope-consumers
bootstrap.servers=kafka:9092
key.deserializer=org.apache.kafka.common.serialization.StringDeserializer
value.deserializer=org.apache.kafka.common.serialization.StringDeserializer

# 消费策略
auto.offset.reset=earliest
enable.auto.commit=false        # 手动提交，确保数据入库后再 commit
max.poll.records=500
max.poll.interval.ms=300000

# 消费隔离（按 Consumer 类型微调）
# StatsConsumer:
fetch.min.bytes=1048576         # 1MB 批量拉取，提高吞吐
fetch.max.wait.ms=5000

# AlertConsumer:
fetch.min.bytes=1               # 低延迟拉取
fetch.max.wait.ms=1000
```

---

## 4. Schema Registry

### 4.1 选型

| 方案 | 优点 | 缺点 | 结论 |
|------|------|------|------|
| Confluent Schema Registry | 生态成熟，Kafka 原生支持 | 需额外部署 | **推荐** |
| AWS Glue Schema Registry | 托管服务，免运维 | 云厂商锁定 | AWS 环境可选 |
| 自研版本管理 | 灵活 | 维护成本高 | 不推荐 |

### 4.2 Schema 版本管理

```json
// Subject: perfscope-performance-event
// Version: 1
{
  "schemaType": "JSON",
  "schema": "{\"type\":\"object\",\"required\":[\"trace_id\",\"project_id\",...],...}",
  "metadata": {
    "compatibility": "BACKWARD",    // 向后兼容
    "created_by": "perfscope-team",
    "created_at": "2026-05-01"
  }
}
```

### 4.3 兼容性规则

```
版本演进规则 (BACKWARD):
  - 允许: 新增可选字段
  - 允许: 放宽字段约束（如缩小 enum）
  - 禁止: 删除字段
  - 禁止: 修改字段类型
  - 禁止: 新增必填字段

破坏性变更处理:
  - 走新 Subject (perf.requests.v2)
  - Consumer 同时消费 v1 和 v2
  - 迁移完成后废弃 v1
```

---

## 5. OpenTelemetry Collector

### 5.1 部署模式

```yaml
# collector-config.yaml
receivers:
  otlp:
    protocols:
      grpc:
        endpoint: 0.0.0.0:4317
      http:
        endpoint: 0.0.0.0:4318
  
  # 直接接收 Agent JSON (非 OTLP 场景)
  kafka:
    brokers: kafka:9092
    topic: perf.raw.v1
    group_id: collector-raw

processors:
  batch:
    timeout: 1s
    send_batch_size: 1024
    send_batch_max_size: 2048
  
  # 尾部采样: 慢请求/错误请求 100% 保留
  tail_sampling:
    decision_wait: 10s
    num_traces: 100000
    expected_new_traces_per_sec: 1000
    policies:
      - name: slow-requests
        type: latency
        latency: { threshold_ms: 1000 }
      - name: errors
        type: status_code
        status_code: { status_codes: [500, 502, 503, 504] }
      - name: probabilistic
        type: probabilistic
        probabilistic: { sampling_percentage: 10 }
  
  # 敏感字段脱敏
  resource:
    attributes:
      - key: request_params.phone
        action: hash          # 手机号哈希化
      - key: request_params.id_card
        action: delete        # 身份证号删除
  
  # 资源 enrichment
  resource/enrich:
    attributes:
      - key: collector.hostname
        value: ${HOSTNAME}
        action: upsert

exporters:
  kafka:
    brokers: kafka:9092
    topic: perf.requests.v1
    encoding: otlp_proto
    protocol_version: 2.1.0
  
  kafka/slow:
    brokers: kafka:9092
    topic: perf.slow-requests.v1
    encoding: otlp_proto

service:
  pipelines:
    traces:
      receivers: [otlp, kafka]
      processors: [batch, tail_sampling, resource, resource/enrich]
      exporters: [kafka, kafka/slow]
```

### 5.2 Collector 高可用

```
部署模式: K8s Deployment, replicas=3
负载均衡: K8s Service (Round Robin)
无状态设计: 配置通过 ConfigMap 统一管理
自动扩容: HPA (CPU > 70% 时扩容)
```

---

## 6. 采样策略详解

### 6.1 采样体系总览

```
┌─────────────────────────────────────────────────────────────┐
│                     采样决策层级                              │
├─────────────────────────────────────────────────────────────┤
│ Layer 1: Head-based Sampling (Agent 端)                     │
│   - 前置过滤，减少网络传输                                   │
│   - 基于 duration 阈值 + 自适应概率采样                      │
│   - 优点: 简单、低开销                                      │
│   - 缺点: 无法基于完整 trace 决策                           │
├─────────────────────────────────────────────────────────────┤
│ Layer 2: Tail-based Sampling (Collector 端)                 │
│   - 等待 trace 完整后决策                                   │
│   - 保留: 慢请求 / 错误请求 / 异常模式                      │
│   - 优点: 智能保留有价值的数据                               │
│   - 缺点: 需要缓冲窗口 (10s)，增加内存                       │
├─────────────────────────────────────────────────────────────┤
│ Layer 3: Consumer-side Deduplication                        │
│   - trace_id 幂等，防止重复消费                              │
│   - Redis SETNX，TTL 1h                                     │
└─────────────────────────────────────────────────────────────┘
```

### 6.2 自适应采样算法

```python
def calculate_sampling_rate(interface_path, project_id):
    """
    自适应采样率计算
    基于接口近 1 小时 QPS 动态调整
    """
    # 从 Redis 获取近 1h QPS (滑动窗口统计)
    qps = redis.get(f"perf:qps:{project_id}:{interface_path}")
    
    if qps < 100:
        return 1.0        # 100%
    elif qps < 1000:
        return 0.1        # 10%
    elif qps < 10000:
        return 0.01       # 1%
    elif qps < 100000:
        return 0.001      # 0.1%
    else:
        return 0.0001     # 0.01%

# Agent 端缓存采样率，每 60s 刷新
# 平台端可强制覆盖单个接口的采样率
```

### 6.3 采样率配置覆盖优先级

```
优先级从高到低:
  1. 平台强制覆盖 (project + interface 级别)
  2. 接口级自适应采样规则
  3. 项目级默认采样率
  4. 全局默认采样率 (0.01)
```

---

## 7. 消费者组设计

### 7.1 StatsConsumer

```java
@Component
public class StatsConsumer {
    
    @KafkaListener(topics = "perf.requests.v1,perf.slow-requests.v1",
                   groupId = "perf-scope-consumers",
                   containerFactory = "statsKafkaListenerContainerFactory")
    public void consume(List<ConsumerRecord<String, String>> records) {
        // 1. 去重
        List<PerformanceEvent> deduped = records.stream()
            .map(r -> parse(r.value()))
            .filter(e -> deduplicate(e.getTraceId()))  // Redis SETNX
            .collect(Collectors.toList());
        
        // 2. 分流
        List<PerformanceEvent> slowEvents = deduped.stream()
            .filter(e -> e.getDurationMs() >= e.getThresholdMs())
            .collect(Collectors.toList());
        
        // 3. 写入 MySQL (分钟级聚合)
        batchUpsertMinuteStats(deduped);
        
        // 4. 写入 ES (慢请求明细)
        if (!slowEvents.isEmpty()) {
            batchIndexSlowRequests(slowEvents);
        }
        
        // 5. 更新 QPS 计数 (用于自适应采样)
        updateQpsCounter(deduped);
    }
    
    private boolean deduplicate(String traceId) {
        String key = "perf:dedup:" + traceId;
        Boolean set = redisTemplate.opsForValue().setIfAbsent(key, "1", 1, TimeUnit.HOURS);
        return Boolean.TRUE.equals(set);
    }
}
```

### 7.2 AlertConsumer

```java
@Component
public class AlertConsumer {
    
    @KafkaListener(topics = "perf.slow-requests.v1",
                   groupId = "perf-scope-consumers",
                   containerFactory = "alertKafkaListenerContainerFactory")
    public void consume(List<ConsumerRecord<String, String>> records) {
        List<PerformanceEvent> events = records.stream()
            .map(r -> parse(r.value()))
            .collect(Collectors.toList());
        
        // 按项目 + 接口分组，批量匹配告警规则
        Map<String, List<PerformanceEvent>> grouped = events.stream()
            .collect(Collectors.groupingBy(
                e -> e.getProjectId() + ":" + e.getInterfacePath()
            ));
        
        grouped.forEach((key, groupEvents) -> {
            List<AlertRule> rules = alertRuleService.getRules(key);
            for (AlertRule rule : rules) {
                if (ruleEngine.match(rule, groupEvents)) {
                    AlertEvent alert = buildAlert(rule, groupEvents);
                    kafkaTemplate.send("perf.alerts.v1", alert);
                }
            }
        });
    }
}
```

### 7.3 Flink 实时聚合 Job

```java
// Flink SQL 实时聚合
String sql = """
    CREATE TABLE perf_events (
        project_id STRING,
        interface_path STRING,
        duration_ms BIGINT,
        event_time TIMESTAMP(3),
        WATERMARK FOR event_time AS event_time - INTERVAL '5' SECOND
    ) WITH (
        'connector' = 'kafka',
        'topic' = 'perf.requests.v1,perf.slow-requests.v1',
        'properties.bootstrap.servers' = 'kafka:9092',
        'format' = 'json'
    );
    
    CREATE TABLE interface_stats_hourly (
        project_id STRING,
        interface_path STRING,
        stat_hour TIMESTAMP,
        total_count BIGINT,
        slow_count BIGINT,
        avg_ms DOUBLE,
        p95_ms BIGINT,
        p99_ms BIGINT,
        PRIMARY KEY (project_id, interface_path, stat_hour) NOT ENFORCED
    ) WITH (
        'connector' = 'jdbc',
        'url' = 'jdbc:clickhouse://clickhouse:8123/perfscope',
        'table-name' = 'interface_stats_hourly',
        'driver' = 'com.clickhouse.jdbc.ClickHouseDriver'
    );
    
    INSERT INTO interface_stats_hourly
    SELECT
        project_id,
        interface_path,
        TUMBLE_START(event_time, INTERVAL '1' HOUR) as stat_hour,
        COUNT(*) as total_count,
        SUM(CASE WHEN duration_ms >= 1000 THEN 1 ELSE 0 END) as slow_count,
        AVG(duration_ms) as avg_ms,
        PERCENTILE_CONT(0.95) WITHIN GROUP (ORDER BY duration_ms) as p95_ms,
        PERCENTILE_CONT(0.99) WITHIN GROUP (ORDER BY duration_ms) as p99_ms
    FROM perf_events
    GROUP BY
        TUMBLE(event_time, INTERVAL '1' HOUR),
        project_id,
        interface_path;
    """;
```

### 7.4 ArchiveConsumer

```java
@Component
public class ArchiveConsumer {
    
    @Scheduled(cron = "0 0 4 * * ?")  // 每日 04:00
    public void archive() {
        // 1. MySQL 过期分区清理
        partitionManager.dropPartitionsBefore("slow_request_log", 30);
        
        // 2. ES 冷索引迁移
        esIndexManager.moveToColdStorage("perfscope-slow-", 30);
        
        // 3. 归档到 S3 (Parquet 格式)
        LocalDate archiveDate = LocalDate.now().minusDays(31);
        String indexName = "perfscope-slow-" + archiveDate.format(DateTimeFormatter.ofPattern("yyyy.MM.dd"));
        
        esClient.search(s -> s.index(indexName).size(10000), SlowRequestLog.class)
            .hits().hits().stream()
            .map(Hit::source)
            .forEach(doc -> s3Uploader.uploadToParquet(doc, "s3://perfscope-archive/"));
        
        // 4. 删除 ES 索引
        esClient.indices().delete(d -> d.index(indexName));
    }
}
```

---

## 8. 核心流程

### 8.1 消息完整生命周期

```
Agent 生成事件
  │
  ├─ 本地序列化 (JSON / Avro)
  │
  ├─ Schema 校验 (Agent 端缓存 Schema)
  │
  ├─ Kafka Producer 发送
  │   ├─ 写入 Producer Buffer (linger.ms 等待批量)
  │   ├─ 达到 batch.size → 发送请求
  │   ├─ Broker Leader 写入本地 log
  │   ├─ Follower 同步 (min.insync.replicas)
  │   └─ Leader 返回 ack
  │
  ├─ Consumer 拉取 (poll)
  │   ├─ Consumer 发送 Fetch 请求
  │   ├─ Broker 返回消息批次
  │   └─ Consumer 处理消息
  │       ├─ 反序列化
  │       ├─ 业务处理 (入库/告警/聚合)
  │       └─ 手动提交 offset
  │
  └─ 消息保留到期 → Kafka 自动删除
```

### 8.2 Consumer 重平衡处理

```
触发条件:
  - 新 Consumer 加入组
  - Consumer 离开组（崩溃或优雅退出）
  - Topic Partition 变更

处理策略:
  1. 使用 Cooperative Rebalance (Kafka 2.4+ 默认)
     - 避免全局暂停，只重分配变化的分区
  2. Consumer 优雅退出
     - shutdown hook 中调用 consumer.wakeup()
     - 完成当前批次处理后退出
  3. 分区分配策略
     - RangeAssignor: 按 Topic 分配（适合同构 Consumer）
     - StickyAssignor: 尽量保持分配稳定（推荐）
```

---

## 9. 配置说明

### 9.1 Kafka 集群配置

```properties
# server.properties — Broker 核心配置

# 节点标识
broker.id=1
listeners=PLAINTEXT://:9092
advertised.listeners=PLAINTEXT://kafka-1:9092

# 日志与存储
log.dirs=/data/kafka-logs
log.retention.hours=168
log.segment.bytes=1073741824
log.retention.check.interval.ms=300000

# 副本与 ISR
default.replication.factor=3
min.insync.replicas=2
unclean.leader.election.enable=false

# 性能
num.network.threads=3
num.io.threads=8
socket.send.buffer.bytes=102400
socket.receive.buffer.bytes=102400
socket.request.max.bytes=104857600

# 压缩
compression.type=lz4
```

### 9.2 Topic 创建脚本

```bash
#!/bin/bash
# create-topics.sh

KAFKA_BROKER="kafka:9092"

# perf.requests.v1
kafka-topics.sh --bootstrap-server $KAFKA_BROKER \
  --create --topic perf.requests.v1 \
  --partitions 16 --replication-factor 3 \
  --config min.insync.replicas=2 \
  --config retention.ms=86400000 \
  --config compression.type=lz4 \
  --config max.message.bytes=1048576

# perf.slow-requests.v1
kafka-topics.sh --bootstrap-server $KAFKA_BROKER \
  --create --topic perf.slow-requests.v1 \
  --partitions 16 --replication-factor 3 \
  --config min.insync.replicas=2 \
  --config retention.ms=604800000 \
  --config compression.type=lz4 \
  --config max.message.bytes=5242880

# perf.alerts.v1
kafka-topics.sh --bootstrap-server $KAFKA_BROKER \
  --create --topic perf.alerts.v1 \
  --partitions 4 --replication-factor 3 \
  --config min.insync.replicas=2 \
  --config retention.ms=2592000000 \
  --config compression.type=lz4
```

---

## 10. 实现要点

### 10.1 关键设计决策

| 决策点 | 选择 | 理由 |
|--------|------|------|
| 消息格式 | JSON + Avro | JSON 易调试，Avro 用于 Schema Registry 兼容 |
| Partition Key | hash(project + path) | 平衡局部性与热点打散 |
| acks=1 | 非 acks=all | 性能监控可容忍少量丢失，all 延迟太高 |
| 手动 commit | 非自动提交 | 确保数据入库后才 commit，避免丢失 |
| 幂等生产者 | enable.idempotence=true | 防止网络重试导致重复 |
| 去重位置 | Consumer 端 | Agent 端去重会增加复杂度，Consumer 端统一处理 |

### 10.2 常见问题与处理

| 问题 | 现象 | 处理方案 |
|------|------|---------|
| Consumer Lag 过高 | 消费速度 < 生产速度 | 1. 扩容 Consumer 实例 2. 增加 Partition 3. 优化批量写入 |
| Rebalance 频繁 | Consumer 频繁进出组 | 1. 增加 session.timeout.ms 2. 使用 StickyAssignor |
| 消息过大 | 含大堆栈的请求被拒 | 1. 增大 max.message.bytes 2. 堆栈截断（最大 100 帧） |
| 分区热点 | 某 Partition 消费滞后 | 1. 优化 Partition Key 策略 2. 单独消费热点分区 |
| Schema 不兼容 | Consumer 解析失败 | 1. Schema Registry 校验 2. Consumer 忽略未知字段 |

### 10.3 监控指标

```
Broker 级:
  - kafka_server_brokertopicmetrics_messagesinpersec_rate
  - kafka_server_brokertopicmetrics_bytesinpersec_rate
  - kafka_server_brokertopicmetrics_bytesoutpersec_rate
  - kafka_log_log_size (磁盘使用)
  - kafka_network_requestmetrics_requests_total

Consumer 级:
  - kafka_consumer_records_consumed_rate
  - kafka_consumer_records_lag_max
  - kafka_consumer_fetch_latency_avg
  - kafka_consumer_commit_latency_avg

告警阈值:
  - Consumer Lag > 10000 → WARNING
  - Consumer Lag > 50000 → CRITICAL
  - Broker 磁盘 > 85% → WARNING
  - Broker 磁盘 > 95% → CRITICAL
  - UnderReplicatedPartitions > 0 → CRITICAL
```

---

## 11. 验收标准

### 11.1 功能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| KAFKA-001 | Topic 创建 | 3 个 Topic 按配置成功创建，RF=3 |
| KAFKA-002 | 消息生产消费 | 1 分钟 10k 消息不丢不重 |
| KAFKA-003 | 分区扩容 | 在线扩容 Partition，Consumer 自动重平衡 |
| KAFKA-004 | Schema 演进 | 新增可选字段，旧 Consumer 正常消费 |
| KAFKA-005 | Collector 尾部采样 | 慢请求 100% 保留，正常请求 10% 采样 |
| KAFKA-006 | 消费者去重 | 同一 trace_id 重复消息只处理一次 |
| KAFKA-007 | 消费延迟 | 端到端延迟 < 5s (p99) |
| KAFKA-008 | 故障恢复 | Broker 单点故障，Producer/Consumer 无感知切换 |
| KAFKA-009 | 冷数据归档 | 30 天前数据自动归档到 S3 |
| KAFKA-010 | Flink 聚合 | 小时级聚合结果正确，延迟 < 5s |

### 11.2 性能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| PERF-K01 | 单 Broker 吞吐 | > 100MB/s |
| PERF-K02 | 集群吞吐 | > 500MB/s |
| PERF-K03 | Producer 延迟 | p99 < 100ms |
| PERF-K04 | Consumer 吞吐 | 单实例 > 5000 条/s |
| PERF-K05 | 网络带宽 | 压缩后 < 原始大小的 20% |

---

## 12. 附录

### 12.1 与总方案对照表

| 本文档章节 | 总方案章节 | 说明 |
|-----------|-----------|------|
| 3.1 Topic 清单 | 3.2.1 | 补充完整配置项 |
| 4.0 Schema Registry | — | 新增 |
| 5.0 OTel Collector | 2.1 | 细化 Collector 配置 |
| 6.0 采样策略 | 3.2.3 | 细化自适应采样算法 |
| 7.0 消费者设计 | 3.2.4 | 补充代码实现 |
| 7.3 Flink Job | — | 新增实时聚合 |
| 10.3 监控指标 | 6.2 | 细化 Kafka 专项指标 |

### 12.2 相关文档

- [01 — Agent 采集层细化方案](01-agent-collection-layer.md)
- [03 — 数据存储层细化方案](03-data-storage-layer.md)
- [05 — 告警引擎细化方案](05-alert-engine.md)
