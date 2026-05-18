# 03 — 数据存储层细化方案

> 模块: Data Storage Layer  
> 对应总方案: [3.3 数据存储模块](../性能监控平台设计方案-v2.1.md#33-数据存储模块) + [第四章 数据表设计](../性能监控平台设计方案-v2.1.md#四数据表设计)  
> 版本: v1.0 | 日期: 2026-05-17

---

## 目录

1. [概述](#1-概述)
2. [架构设计](#2-架构设计)
3. [MySQL 设计](#3-mysql-设计)
4. [Elasticsearch 设计](#4-elasticsearch-设计)
5. [ClickHouse / Doris 设计](#5-clickhouse--doris-设计)
6. [Redis 设计](#6-redis-设计)
7. [数据生命周期管理](#7-数据生命周期管理)
8. [配置说明](#8-配置说明)
9. [实现要点](#9-实现要点)
10. [验收标准](#10-验收标准)
11. [附录](#11-附录)

---

## 1. 概述

### 1.1 模块职责

数据存储层负责全量性能数据的**持久化、索引、查询和分析**。采用**多引擎分层存储**策略，根据数据特性选择最合适的存储引擎：

| 数据特性 | 存储引擎 | 用途 |
|---------|---------|------|
| 结构化、事务性 | MySQL | 配置、告警、审计、分钟级统计 |
| 全文检索、时间序列 | Elasticsearch | 慢请求明细检索、调用链查询 |
| 列式、聚合分析 | ClickHouse / Doris | 小时/天级趋势分析、大时间范围查询 |
| 高性能 KV | Redis | 缓存、队列、滑动窗口、分布式锁 |
| 冷数据归档 | S3 / MinIO | 合规备份、长期存储 |

### 1.2 设计目标

| 目标 | 指标 |
|------|------|
| 写入吞吐 | MySQL 10k QPS, ES 50k docs/s, ClickHouse 100k rows/s |
| 查询延迟 | 实时看板 < 500ms, 趋势分析 < 2s, 明细检索 < 1s |
| 数据可靠性 | MySQL MGR 三副本, ES 1 replica, Kafka → 消费后落盘 |
| 存储成本 | 热:温:冷 = 1:3:10 的成本比例 |
| 扩展性 | 支持在线扩容、分库分表、索引迁移 |

### 1.3 模块边界

```
上游: 数据传输层 (02)
  │
  ├─ StatsConsumer ──→ MySQL (分钟级)
  ├─ StatsConsumer ──→ ES (慢请求明细)
  ├─ Flink Job ──────→ ClickHouse (小时/天级聚合)
  ├─ AlertConsumer ──→ MySQL (告警事件)
  └─ ArchiveConsumer ─→ S3 (冷数据)
  │
  ▼
┌─────────────────────────────────────────────────────────────┐
│                    数据存储层 (本模块)                        │
│  ┌─────────┐  ┌─────────────┐  ┌─────────────┐  ┌────────┐ │
│  │  MySQL  │  │ Elasticsearch│  │ ClickHouse  │  │ Redis  │ │
│  │ 核心存储 │  │ 明细检索     │  │ OLAP 聚合   │  │ 缓存   │ │
│  └────┬────┘  └──────┬──────┘  └──────┬──────┘  └───┬────┘ │
│       │              │                │             │      │
│       └──────────────┴────────────────┴─────────────┘      │
│                         │                                   │
│              ┌──────────┴──────────┐                       │
│              │   统一查询路由层      │                       │
│              │   (按时间范围选择引擎) │                       │
│              └─────────────────────┘                       │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
下游: API 服务 (04) ←────── 查询结果
```

---

## 2. 架构设计

### 2.1 多引擎分层存储架构

```
┌─────────────────────────────────────────────────────────────┐
│                        查询请求                              │
│              (时间范围 + 查询类型 + 项目ID)                   │
└───────────────────────┬─────────────────────────────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│                    查询路由层 (Query Router)                  │
│  ┌───────────────────────────────────────────────────────┐  │
│  │  range <= 24h + 实时统计 → MySQL                       │  │
│  │  range > 24h + 趋势分析   → ClickHouse                 │  │
│  │  trace_id / 关键词搜索    → Elasticsearch              │  │
│  │  缓存命中                → Redis                       │  │
│  └───────────────────────────────────────────────────────┘  │
└───────────────────────┬─────────────────────────────────────┘
                        │
        ┌───────────────┼───────────────┐
        │               │               │
┌───────┴──────┐ ┌──────┴──────┐ ┌──────┴──────┐
│    MySQL     │ │     ES      │ │ ClickHouse  │
│  ├─ 分钟级   │ │  ├─ 慢请求   │ │  ├─ 小时级  │
│  ├─ 告警     │ │  ├─ 调用链   │ │  ├─ 天级    │
│  ├─ 配置     │ │  └─ 日志     │ │  └─ 趋势    │
│  └─ 审计     │ │             │ │             │
└──────────────┘ └─────────────┘ └─────────────┘
        │               │               │
        └───────────────┴───────────────┘
                        │
                        ▼
┌─────────────────────────────────────────────────────────────┐
│                    冷数据归档 (S3 / MinIO)                    │
│         Parquet 格式，按 project + date 分区                 │
└─────────────────────────────────────────────────────────────┘
```

### 2.2 写入流程

```
Kafka Consumer
  │
  ├─ 分钟级统计事件 ────────────────────────────────> MySQL
  │   (INSERT ... ON DUPLICATE KEY UPDATE)
  │
  ├─ 慢请求明细 ────────────────────────────────────> ES
  │   (Bulk API, batch=200)
  │
  ├─ 原始事件流 ────────────────────────────────────> Flink
  │   (窗口聚合后写入 ClickHouse)
  │
  ├─ 告警事件 ──────────────────────────────────────> MySQL
  │
  └─ 配置/审计 ─────────────────────────────────────> MySQL
```

---

## 3. MySQL 设计

### 3.1 数据库选型与部署

```
版本: MySQL 8.0.32+
高可用: Group Replication (MGR) 单主模式
  - 1 Primary (读写)
  - 2 Secondary (只读 + 故障切换)
  - 自动故障检测与切换 (< 30s)

连接池配置 (HikariCP):
  - maximum-pool-size: 50
  - minimum-idle: 10
  - connection-timeout: 30000
  - idle-timeout: 600000
  - max-lifetime: 1800000
```

### 3.2 慢请求记录表

```sql
CREATE TABLE slow_request_log (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    trace_id        VARCHAR(64)  NOT NULL,
    span_id         VARCHAR(16)  DEFAULT '',
    parent_span_id  VARCHAR(16)  DEFAULT '',
    project_id      VARCHAR(32)  NOT NULL,
    interface_path  VARCHAR(256) NOT NULL,
    http_method     VARCHAR(10)  NOT NULL DEFAULT 'GET',
    status_code     SMALLINT     DEFAULT 200,
    duration_ms     BIGINT       NOT NULL,
    threshold_ms    BIGINT       NOT NULL DEFAULT 1000,
    request_params  MEDIUMTEXT   COMMENT 'AES-GCM 加密后的请求参数 JSON',
    stack_trace     MEDIUMTEXT   COMMENT '仅 >= stacktrace_threshold_ms 时采集',
    client_ip       VARCHAR(64)  NOT NULL DEFAULT '',
    agent_version   VARCHAR(32)  DEFAULT '',
    created_at      TIMESTAMP(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),

    INDEX idx_project_time (project_id, created_at),
    INDEX idx_trace (trace_id),
    INDEX idx_interface (interface_path(100), created_at),
    INDEX idx_duration (project_id, duration_ms, created_at),
    INDEX idx_status (status_code, created_at),
    INDEX idx_agent (agent_version, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
  PARTITION BY RANGE COLUMNS(created_at) (
    PARTITION p202605 VALUES LESS THAN ('2026-06-01'),
    PARTITION p202606 VALUES LESS THAN ('2026-07-01'),
    PARTITION p202607 VALUES LESS THAN ('2026-08-01'),
    -- 每月自动创建分区，通过定时任务维护
    PARTITION p_future VALUES LESS THAN MAXVALUE
);
```

**分区维护脚本**:

```sql
-- 每月 25 日预创建下月分区
DELIMITER //
CREATE PROCEDURE CreateNextMonthPartition()
BEGIN
    DECLARE next_month DATE;
    DECLARE partition_name VARCHAR(20);
    DECLARE less_than_date DATE;
    
    SET next_month = DATE_ADD(DATE_FORMAT(CURDATE(), '%Y-%m-01'), INTERVAL 1 MONTH);
    SET partition_name = CONCAT('p', DATE_FORMAT(next_month, '%Y%m'));
    SET less_than_date = DATE_ADD(next_month, INTERVAL 1 MONTH);
    
    SET @sql = CONCAT(
        'ALTER TABLE slow_request_log ADD PARTITION (',
        'PARTITION ', partition_name, ' VALUES LESS THAN ("', less_than_date, '"))'
    );
    PREPARE stmt FROM @sql;
    EXECUTE stmt;
    DEALLOCATE PREPARE stmt;
END //
DELIMITER ;

-- Event Scheduler 定时执行
CREATE EVENT IF NOT EXISTS create_partition_event
    ON SCHEDULE EVERY 1 MONTH
    STARTS '2026-05-25 02:00:00'
    DO CALL CreateNextMonthPartition();
```

### 3.3 分钟级统计表

```sql
CREATE TABLE interface_stats_minute (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)  NOT NULL,
    interface_path  VARCHAR(256) NOT NULL,
    stat_time       DATETIME     NOT NULL COMMENT '精确到分钟',
    total_count     BIGINT       DEFAULT 0,
    slow_count      BIGINT       DEFAULT 0,
    avg_ms          DOUBLE       DEFAULT 0,
    max_ms          BIGINT       DEFAULT 0,
    p95_ms          BIGINT       DEFAULT 0,
    p99_ms          BIGINT       DEFAULT 0,

    UNIQUE KEY uk_minute (project_id, interface_path(100), stat_time),
    INDEX idx_time (stat_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
  COMMENT='保留 24h，定时清理';
```

### 3.4 小时级统计表

```sql
CREATE TABLE interface_stats_hourly (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)  NOT NULL,
    interface_path  VARCHAR(256) NOT NULL,
    stat_date       DATE         NOT NULL,
    stat_hour       TINYINT      NOT NULL,
    total_count     BIGINT       DEFAULT 0,
    slow_count      BIGINT       DEFAULT 0,
    avg_ms          DOUBLE       DEFAULT 0,
    max_ms          BIGINT       DEFAULT 0,
    p95_ms          BIGINT       DEFAULT 0,
    p99_ms          BIGINT       DEFAULT 0,

    UNIQUE KEY uk_hour (project_id, interface_path(100), stat_date, stat_hour),
    INDEX idx_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
  COMMENT='保留 30d，ClickHouse 做长期聚合';
```

### 3.5 项目配置表

```sql
CREATE TABLE project_config (
    id                  BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id          VARCHAR(32)   NOT NULL UNIQUE,
    project_name        VARCHAR(128)  NOT NULL,
    code_path           VARCHAR(512)  DEFAULT '' COMMENT '源码路径(供LLM)',
    language            VARCHAR(16)   DEFAULT 'JAVA',
    default_threshold_ms BIGINT       DEFAULT 1000,
    sampling_rate       DOUBLE        DEFAULT 0.01,
    agent_version       VARCHAR(32)   DEFAULT '' COMMENT '当前 Agent 版本',
    last_heartbeat      TIMESTAMP     NULL COMMENT 'Agent 最后心跳时间',
    enabled             TINYINT       DEFAULT 1,
    created_at          TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);
```

### 3.6 告警规则表

```sql
CREATE TABLE alert_rule (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)   NOT NULL,
    name            VARCHAR(128)  NOT NULL,
    rule_type       VARCHAR(32)   NOT NULL COMMENT 'threshold|consecutive|window|trend|dead',
    rule_config     JSON          NOT NULL COMMENT '规则参数',
    severity        VARCHAR(16)   DEFAULT 'WARNING' COMMENT 'WARNING|CRITICAL',
    channels        JSON          NOT NULL COMMENT '["email","dingtalk","webhook_url"]',
    enabled         TINYINT       DEFAULT 1,
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_project (project_id)
);
```

### 3.7 告警事件表

```sql
CREATE TABLE alert_event (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)   NOT NULL,
    rule_id         BIGINT        NOT NULL,
    rule_name       VARCHAR(128)  NOT NULL,
    severity        VARCHAR(16)   NOT NULL,
    interface_path  VARCHAR(256)  DEFAULT '',
    summary         VARCHAR(512)  NOT NULL COMMENT '告警摘要',
    detail          JSON          COMMENT '触发时的上下文数据',
    status          VARCHAR(16)   DEFAULT 'FIRING' COMMENT 'FIRING|ACKNOWLEDGED|RESOLVED|SILENCED',
    acknowledged_by VARCHAR(64)   DEFAULT NULL COMMENT '确认人',
    acknowledged_at TIMESTAMP     NULL COMMENT '确认时间',
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_project_time (project_id, created_at),
    INDEX idx_rule (rule_id)
);
```

### 3.8 LLM 分析记录表

```sql
CREATE TABLE analysis_task (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    task_id         VARCHAR(36)   NOT NULL UNIQUE COMMENT 'UUID',
    project_id      VARCHAR(32)   NOT NULL,
    interface_path  VARCHAR(256)  NOT NULL,
    trace_id        VARCHAR(64)   DEFAULT '' COMMENT '关联的慢请求',
    code_hash       VARCHAR(64)   DEFAULT '' COMMENT '源码 MD5 (用于缓存)',
    model           VARCHAR(64)   DEFAULT 'claude-sonnet-4-6',
    status          VARCHAR(16)   DEFAULT 'queued' COMMENT 'queued|running|completed|failed',
    input_tokens    INT           DEFAULT 0,
    output_tokens   INT           DEFAULT 0,
    duration_ms     INT           DEFAULT 0 COMMENT 'LLM 调用耗时',
    result_json     MEDIUMTEXT    COMMENT 'LLM 输出 JSON',
    error_message   VARCHAR(1024) DEFAULT '',
    helpful         TINYINT       DEFAULT NULL COMMENT '用户反馈: 1=有帮助, 0=无帮助',
    feedback        VARCHAR(1024) DEFAULT '' COMMENT '用户反馈内容',
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    completed_at    TIMESTAMP     NULL,

    INDEX idx_interface (project_id, interface_path(100)),
    INDEX idx_status (status),
    INDEX idx_cache (code_hash, status)
);
```

### 3.9 审计日志表

```sql
CREATE TABLE audit_log (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id         VARCHAR(64)   NOT NULL,
    action          VARCHAR(64)   NOT NULL COMMENT 'VIEW_DASHBOARD|VIEW_TRACE|EXPORT_DATA|RUN_ANALYSIS|UPDATE_CONFIG',
    target_type     VARCHAR(64)   DEFAULT '' COMMENT 'PROJECT|INTERFACE|CONFIG|ALERT',
    target_id       VARCHAR(256)  DEFAULT '',
    detail          JSON          COMMENT '操作详情',
    client_ip       VARCHAR(64)   DEFAULT '',
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,

    INDEX idx_user_time (user_id, created_at),
    INDEX idx_action_time (action, created_at)
);
```

---

## 4. Elasticsearch 设计

### 4.1 索引模板

```json
PUT _index_template/perfscope-slow
{
  "index_patterns": ["perfscope-slow-*"],
  "template": {
    "settings": {
      "number_of_shards": 1,
      "number_of_replicas": 1,
      "index.refresh_interval": "5s",
      "index.translog.durability": "async"
    },
    "mappings": {
      "dynamic": "strict",
      "properties": {
        "trace_id": { "type": "keyword" },
        "project_id": { "type": "keyword" },
        "interface_path": { "type": "keyword" },
        "http_method": { "type": "keyword" },
        "status_code": { "type": "integer" },
        "duration_ms": { "type": "long" },
        "threshold_ms": { "type": "long" },
        "client_ip": { "type": "ip" },
        "agent_version": { "type": "keyword" },
        "created_at": { "type": "date", "format": "strict_date_optional_time||epoch_millis" },
        "request_params": { 
          "type": "text", 
          "index": false,
          "store": false,
          "doc_values": false
        },
        "stack_trace": {
          "type": "text",
          "analyzer": "standard"
        }
      }
    }
  },
  "priority": 500
}
```

### 4.2 ILM 策略

```json
PUT _ilm/policy/perfscope-slow-policy
{
  "policy": {
    "phases": {
      "hot": {
        "min_age": "0ms",
        "actions": {
          "rollover": {
            "max_age": "1d",
            "max_size": "50GB"
          },
          "set_priority": { "priority": 100 }
        }
      },
      "warm": {
        "min_age": "7d",
        "actions": {
          "shrink": { "number_of_shards": 1 },
          "forcemerge": { "max_num_segments": 1 },
          "allocate": {
            "require": { "data": "warm" },
            "number_of_replicas": 0
          },
          "set_priority": { "priority": 50 }
        }
      },
      "cold": {
        "min_age": "30d",
        "actions": {
          "freeze": {},
          "allocate": {
            "require": { "data": "cold" }
          },
          "set_priority": { "priority": 0 }
        }
      },
      "delete": {
        "min_age": "90d",
        "actions": {
          "delete": {}
        }
      }
    }
  }
}
```

### 4.3 常用查询模式

```json
// 按项目 + 接口 + 时间范围查询慢请求
GET perfscope-slow-*/_search
{
  "query": {
    "bool": {
      "must": [
        { "term": { "project_id": "order-service" }},
        { "wildcard": { "interface_path": "/api/order/*" }},
        { "range": { "created_at": { "gte": "now-24h" }}}
      ]
    }
  },
  "sort": [{ "duration_ms": "desc" }],
  "size": 50
}

// 按 trace_id 查询调用链
GET perfscope-slow-*/_search
{
  "query": {
    "term": { "trace_id": "abc123def456" }
  }
}

// 聚合: 接口耗时分布
GET perfscope-slow-*/_search
{
  "query": {
    "term": { "project_id": "order-service" }
  },
  "aggs": {
    "by_interface": {
      "terms": { "field": "interface_path", "size": 20 },
      "aggs": {
        "duration_stats": {
          "stats": { "field": "duration_ms" }
        },
        "percentiles": {
          "percentiles": { "field": "duration_ms", "percents": [50, 95, 99] }
        }
      }
    }
  },
  "size": 0
}
```

---

## 5. ClickHouse / Doris 设计

### 5.1 选型对比

| 特性 | ClickHouse | Doris | 结论 |
|------|-----------|-------|------|
| 实时写入 | ⭐⭐⭐ | ⭐⭐⭐ | 都优秀 |
| 标准 SQL | ⭐⭐ | ⭐⭐⭐ | Doris 更兼容 MySQL 协议 |
| 运维复杂度 | ⭐⭐ | ⭐⭐⭐ | Doris 更易运维 |
| 生态工具 | ⭐⭐⭐ | ⭐⭐ | ClickHouse 生态更成熟 |
| 数据更新 | ⭐⭐ | ⭐⭐⭐ | Doris 支持 UPDATE/DELETE |

**推荐**: 若团队有 ClickHouse 经验则选 ClickHouse；若希望降低运维成本则选 Doris。

### 5.2 ClickHouse 表设计

```sql
-- 小时级聚合表
CREATE TABLE interface_stats_hourly (
    project_id LowCardinality(String),
    interface_path LowCardinality(String),
    stat_date Date,
    stat_hour UInt8,
    total_count UInt64,
    slow_count UInt64,
    avg_ms Float64,
    max_ms UInt64,
    p95_ms UInt64,
    p99_ms UInt64
) ENGINE = MergeTree()
PARTITION BY toYYYYMM(stat_date)
ORDER BY (project_id, interface_path, stat_date, stat_hour)
TTL stat_date + INTERVAL 90 DAY;  -- 自动清理

-- 天级聚合表
CREATE TABLE interface_stats_daily (
    project_id LowCardinality(String),
    interface_path LowCardinality(String),
    stat_date Date,
    total_count UInt64,
    slow_count UInt64,
    avg_ms Float64,
    max_ms UInt64,
    p95_ms UInt64,
    p99_ms UInt64
) ENGINE = MergeTree()
PARTITION BY toYYYYMM(stat_date)
ORDER BY (project_id, interface_path, stat_date)
TTL stat_date + INTERVAL 365 DAY;

-- 物化视图: 从小时级自动聚合到天级
CREATE MATERIALIZED VIEW mv_hourly_to_daily
TO interface_stats_daily
AS SELECT
    project_id,
    interface_path,
    stat_date,
    sum(total_count) as total_count,
    sum(slow_count) as slow_count,
    avg(avg_ms) as avg_ms,
    max(max_ms) as max_ms,
    quantileExact(0.95)(p95_ms) as p95_ms,
    quantileExact(0.99)(p99_ms) as p99_ms
FROM interface_stats_hourly
GROUP BY project_id, interface_path, stat_date;
```

### 5.3 查询示例

```sql
-- 30 天趋势查询 (< 1s)
SELECT 
    stat_date,
    sum(total_count) as total,
    sum(slow_count) as slow,
    avg(avg_ms) as avg_ms,
    max(max_ms) as max_ms
FROM interface_stats_daily
WHERE project_id = 'order-service'
  AND interface_path = '/api/order/create'
  AND stat_date >= today() - 30
GROUP BY stat_date
ORDER BY stat_date;

-- TOP 慢接口 (7 天)
SELECT 
    interface_path,
    sum(total_count) as total,
    sum(slow_count) as slow,
    sum(slow_count) / sum(total_count) as slow_rate,
    max(max_ms) as max_ms
FROM interface_stats_hourly
WHERE project_id = 'order-service'
  AND stat_date >= today() - 7
GROUP BY interface_path
ORDER BY slow_rate DESC
LIMIT 20;
```

---

## 6. Redis 设计

### 6.1 Key 规范

```
# 会话缓存
perf:session:{jwt_token} → JSON(user_info)
  TTL: 2h

# 接口元数据缓存
perf:interface:{project_id}:{interface_path_hash} → JSON(threshold, sampling_rate)
  TTL: 1h

# 分析任务队列 (优先级队列)
perf:analysis:queue → Sorted Set
  score: priority_timestamp
  member: task_id

# 消费去重
perf:dedup:{trace_id} → "1"
  TTL: 1h

# 告警滑动窗口
perf:alert:window:{rule_id}:{project_id}:{interface_path_hash} → String (计数)
  TTL: 5min

# 告警收敛
perf:alert:throttle:{rule_id}:{project_id}:{interface_path_hash} → String
  TTL: 10min

# QPS 计数 (自适应采样)
perf:qps:{project_id}:{interface_path_hash} → HyperLogLog
  TTL: 2h

# 分布式锁
perf:lock:{resource_name} → "owner_id"
  TTL: 30s (看门狗自动续期)
```

### 6.2 缓存策略

```java
// 接口配置缓存 (Cache-Aside)
@Cacheable(value = "interface_config", key = "#projectId + ':' + #path")
public InterfaceConfig getConfig(String projectId, String path) {
    return mysqlMapper.selectByProjectAndPath(projectId, path);
}

// 看板数据缓存 (带条件更新)
@Cacheable(value = "dashboard_overview", key = "#projectId + ':' + #range")
@CacheEvict(value = "dashboard_overview", allEntries = true)
@Scheduled(fixedRate = 60000)  // 每分钟刷新
public DashboardOverview getOverview(String projectId, String range) {
    // 查询并组装...
}
```

---

## 7. 数据生命周期管理

### 7.1 数据流转图

```
分钟级数据 (MySQL)
  │
  ├─ 实时看板 (< 24h)
  └─ 24h 后删除

小时级数据 (MySQL / ClickHouse)
  │
  ├─ 趋势分析 (24h - 30d)
  └─ 30d 后: MySQL 删除, ClickHouse 保留到 90d

天级数据 (ClickHouse)
  │
  ├─ 长期趋势 (30d - 90d)
  └─ 90d 后删除

慢请求明细 (ES)
  │
  ├─ 热数据 (0-7d): 高性能节点
  ├─ 温数据 (8-30d): 普通节点, 副本减为 0
  ├─ 冷数据 (31-90d): 冻结索引
  └─ 90d+: 删除 (已归档到 S3)

告警事件 (MySQL)
  │
  └─ 保留 365d (合规)

审计日志 (MySQL)
  │
  └─ 保留 365d (合规)
```

### 7.2 归档与清理策略

```java
@Component
public class DataLifecycleManager {
    
    // 每日 03:00 执行
    @Scheduled(cron = "0 0 3 * * ?")
    public void cleanup() {
        // 1. 清理 MySQL 分钟级数据
        jdbcTemplate.update("DELETE FROM interface_stats_minute WHERE stat_time < DATE_SUB(NOW(), INTERVAL 24 HOUR)");
        
        // 2. 清理 MySQL 过期分区
        partitionManager.dropPartitionsBefore("slow_request_log", 30);
        
        // 3. ES ILM 自动执行 (由 ES 自身管理)
        
        // 4. ClickHouse TTL 自动清理
    }
    
    // 每日 04:00 归档
    @Scheduled(cron = "0 0 4 * * ?")
    public void archive() {
        LocalDate archiveDate = LocalDate.now().minusDays(31);
        
        // 归档 MySQL 慢请求到 S3 (Parquet)
        archiveSlowRequestsToS3(archiveDate);
        
        // 归档 ES 索引到 S3 (快照)
        archiveEsIndexToS3(archiveDate);
    }
}
```

---

## 8. 配置说明

### 8.1 存储层 Spring Boot 配置

```yaml
spring:
  datasource:
    primary:
      url: jdbc:mysql://mysql-primary:3306/perfscope?useSSL=true
      username: ${DB_USER}
      password: ${DB_PASSWORD}
      hikari:
        maximum-pool-size: 50
        minimum-idle: 10
        connection-timeout: 30000
    secondary:
      url: jdbc:mysql://mysql-secondary:3306/perfscope?useSSL=true
      username: ${DB_USER}
      password: ${DB_PASSWORD}
      hikari:
        maximum-pool-size: 20
        read-only: true
  
  elasticsearch:
    uris: https://es-node1:9200,https://es-node2:9200
    username: ${ES_USER}
    password: ${ES_PASSWORD}
    connection-timeout: 5s
    socket-timeout: 30s
  
  redis:
    sentinel:
      master: mymaster
      nodes: sentinel-1:26379,sentinel-2:26379,sentinel-3:26379
    password: ${REDIS_PASSWORD}
    lettuce:
      pool:
        max-active: 50
        max-idle: 20

clickhouse:
  url: jdbc:clickhouse://clickhouse:8123/perfscope
  username: default
  password: ${CLICKHOUSE_PASSWORD}
  connection-timeout: 10s

# 加密配置
encryption:
  kms:
    provider: aws-kms  # aws-kms / aliyun-kms / vault
    key-id: ${KMS_KEY_ID}
  fields:
    - table: slow_request_log
      column: request_params
      algorithm: AES-256-GCM
```

---

## 9. 实现要点

### 9.1 查询路由层实现

```java
@Component
public class QueryRouter {
    
    public QueryResult query(QueryRequest req) {
        String range = req.getTimeRange();
        
        // 缓存优先
        String cacheKey = buildCacheKey(req);
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            return deserialize(cached);
        }
        
        QueryResult result;
        
        if (req.getQueryType() == TRACE_DETAIL) {
            // trace_id 精确查询 → ES
            result = esRepository.query(req);
        } else if (isRealtime(range)) {
            // 实时统计 (< 24h) → MySQL
            result = mysqlRepository.query(req);
        } else {
            // 趋势分析 (> 24h) → ClickHouse
            result = clickHouseRepository.query(req);
        }
        
        // 写入缓存
        redisTemplate.opsForValue().set(cacheKey, serialize(result), getCacheTtl(range), TimeUnit.MINUTES);
        
        return result;
    }
}
```

### 9.2 批量写入优化

```java
// MySQL 批量写入 (INSERT ... ON DUPLICATE KEY UPDATE)
public void batchUpsertMinuteStats(List<MinuteStat> stats) {
    String sql = """
        INSERT INTO interface_stats_minute 
        (project_id, interface_path, stat_time, total_count, slow_count, avg_ms, max_ms, p95_ms, p99_ms)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
        ON DUPLICATE KEY UPDATE
        total_count = total_count + VALUES(total_count),
        slow_count = slow_count + VALUES(slow_count),
        avg_ms = (avg_ms * total_count + VALUES(avg_ms) * VALUES(total_count)) / (total_count + VALUES(total_count)),
        max_ms = GREATEST(max_ms, VALUES(max_ms)),
        p95_ms = VALUES(p95_ms),
        p99_ms = VALUES(p99_ms)
        """;
    
    jdbcTemplate.batchUpdate(sql, stats, 500, (ps, stat) -> {
        ps.setString(1, stat.getProjectId());
        ps.setString(2, stat.getInterfacePath());
        // ...
    });
}

// ES 批量索引
public void bulkIndexSlowRequests(List<SlowRequest> requests) {
    BulkRequest.Builder bulkBuilder = new BulkRequest.Builder();
    
    for (SlowRequest req : requests) {
        bulkBuilder.operations(op -> op
            .index(idx -> idx
                .index(getIndexName(req.getCreatedAt()))
                .id(req.getTraceId())
                .document(req)
            )
        );
    }
    
    esClient.bulk(bulkBuilder.build());
}
```

### 9.3 关键设计决策

| 决策点 | 选择 | 理由 |
|--------|------|------|
| MySQL 分区键 | RANGE COLUMNS(created_at) | 避免 TO_DAYS 函数分区，支持更灵活的日期范围 |
| ES 索引策略 | 按天切分 + ILM | 便于按时间范围查询和生命周期管理 |
| ClickHouse 引擎 | MergeTree | 标准 OLAP 场景，支持 TTL |
| 缓存策略 | Cache-Aside | 简单可控，避免缓存与数据库不一致 |
| 敏感字段加密 | AES-256-GCM + KMS | 字段级加密，密钥托管在 KMS |
| 查询路由 | 按时间范围 + 查询类型 | 简单有效，避免过度设计 |

---

## 10. 验收标准

### 10.1 功能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| STORE-001 | MySQL 表创建 | 所有表按 DDL 成功创建，分区策略正确 |
| STORE-002 | 分钟级聚合 | 1 分钟数据准确聚合，延迟 < 5s |
| STORE-003 | 小时级聚合 | Flink 聚合结果与离线计算误差 < 0.1% |
| STORE-004 | ES 全文检索 | trace_id 精确查询 < 100ms，关键词搜索 < 1s |
| STORE-005 | ClickHouse 趋势 | 30 天趋势查询 < 2s |
| STORE-006 | 数据生命周期 | 过期数据自动清理，冷数据自动归档 |
| STORE-007 | 缓存一致性 | 配置变更后缓存 1h 内失效 |
| STORE-008 | 字段加密 | 敏感字段 AES 加密，KMS 密钥轮换正常 |
| STORE-009 | 查询路由 | 按时间范围正确路由到不同引擎 |
| STORE-010 | 故障切换 | MySQL MGR 主从切换 < 30s，数据零丢失 |

### 10.2 性能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| PERF-S01 | MySQL 写入 | 批量写入 > 10k rows/s |
| PERF-S02 | ES 索引 | Bulk 索引 > 50k docs/s |
| PERF-S03 | ClickHouse 写入 | INSERT > 100k rows/s |
| PERF-S04 | ES 查询 | trace_id 查询 < 100ms |
| PERF-S05 | 趋势查询 | 30 天聚合 < 2s |
| PERF-S06 | 并发查询 | 200 并发下，P99 延迟 < 3s |

---

## 11. 附录

### 11.1 与总方案对照表

| 本文档章节 | 总方案章节 | 说明 |
|-----------|-----------|------|
| 3.2 slow_request_log | 4.1 | 改为 RANGE COLUMNS 分区，补充索引 |
| 3.3 interface_stats_minute | 4.2 | 取消分区（仅 24h 数据） |
| 3.4 interface_stats_hourly | 4.3 | 保留 30d，长期走 ClickHouse |
| 3.8 analysis_task | 4.7 | 增加 helpful/feedback 字段 |
| 4.1 ES 索引模板 | 3.3.2 | 补充完整 Mapping |
| 4.2 ILM 策略 | 3.3.2 | 细化 hot/warm/cold/delete |
| 5.0 ClickHouse | — | 新增 OLAP 设计 |
| 6.0 Redis | 3.3.5 | 补充 HyperLogLog 和分布式锁 |
| 7.0 生命周期 | 3.3.1 | 细化流转图 |
| 9.1 查询路由 | — | 新增 |

### 11.2 相关文档

- [02 — 数据传输层细化方案](02-data-transport-layer.md)
- [04 — API 服务与看板细化方案](04-api-and-dashboard.md)
- [07 — 安全与权限体系细化方案](07-security-and-compliance.md)
