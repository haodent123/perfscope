# 05 — 告警引擎细化方案

> 模块: Alert Engine  
> 对应总方案: [3.5 告警模块](../性能监控平台设计方案-v2.1.md#35-告警模块)  
> 版本: v1.0 | 日期: 2026-05-17

---

## 目录

1. [概述](#1-概述)
2. [架构设计](#2-架构设计)
3. [告警规则模型](#3-告警规则模型)
4. [规则引擎实现](#4-规则引擎实现)
5. [告警收敛与通知](#5-告警收敛与通知)
6. [告警状态管理](#6-告警状态管理)
7. [核心流程](#7-核心流程)
8. [配置说明](#8-配置说明)
9. [实现要点](#9-实现要点)
10. [验收标准](#10-验收标准)
11. [附录](#11-附录)

---

## 1. 概述

### 1.1 模块职责

告警引擎负责**实时检测性能异常**，根据预定义规则触发告警，并通过多渠道通知相关方。核心职责：

1. **规则匹配**: 从 Kafka 消费慢请求事件，匹配告警规则
2. **窗口计算**: 支持滑动窗口、连续计数、趋势对比等复杂条件
3. **告警收敛**: 防止告警风暴，支持静默、防抖、聚合
4. **状态管理**: 告警生命周期（FIRING → ACKNOWLEDGED → RESOLVED）
5. **通知发送**: 邮件、钉钉/飞书/企微、PagerDuty、Webhook

### 1.2 设计目标

| 目标 | 指标 |
|------|------|
| 检测延迟 | 事件产生到告警触发 < 30s |
| 准确率 | 误报率 < 5%，漏报率 < 1% |
| 收敛效果 | 同规则同目标 10min 内只发 1 条 |
| 通知可靠 | 通知发送成功率 > 99.9% |
| 扩展性 | 支持 10000+ 规则并发匹配 |

### 1.3 模块边界

```
上游: 数据传输层 (02)
  │
  └─ Kafka (perf.slow-requests.v1)
  │
  ▼
┌─────────────────────────────────────────────────────────────┐
│                    告警引擎 (本模块)                         │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐ │
│  │  Alert      │  │  Rule       │  │  Notification       │ │
│  │  Consumer   │  │  Engine     │  │  Service            │ │
│  │  (Kafka)    │  │             │  │                     │ │
│  │             │  │ ├─ Threshold│  │ ├─ Email            │ │
│  │             │  │ ├─ Window   │  │ ├─ DingTalk         │ │
│  │             │  │ ├─ Trend    │  │ ├─ Feishu           │ │
│  │             │  │ └─ Dead     │  │ ├─ WeCom            │ │
│  └──────┬──────┘  └──────┬──────┘  │ ├─ PagerDuty        │ │
│         │                │         │ └─ Webhook          │ │
│         └────────────────┴─────────┘                     │ │
│                          │                               │ │
│                   ┌──────┴──────┐                        │ │
│                   │  State      │                        │ │
│                   │  Manager    │                        │ │
│                   │ (MySQL +    │                        │ │
│                   │  Redis)     │                        │ │
│                   └─────────────┘                        │ │
└─────────────────────────────────────────────────────────────┘
                              │
                              ▼
下游: 数据存储层 (03) ←────── 告警事件写入 MySQL
```

---

## 2. 架构设计

### 2.1 整体架构

```
Kafka (perf.slow-requests.v1)
  │
  ├─ AlertConsumer (×2 实例)
  │   │
  │   ├─ 消费消息批次
  │   ├─ 按 project + interface 分组
  │   ├─ 加载匹配的规则列表
  │   ├─ 规则引擎逐条匹配
  │   │   ├─ 命中规则?
  │   │   │   ├─ 检查收敛 (Redis throttle)
  │   │   │   │   ├─ 通过 ──→ 生成 AlertEvent
  │   │   │   │   └─ 未通过 ──→ 计数但不发送
  │   │   │   └─ 写入 MySQL (alert_event)
  │   │   └─ 未命中 ──→ 丢弃
  │   │
  │   └─ 批量提交 Kafka offset
  │
  ├─ Flink CEP (可选，复杂模式匹配)
  │   │
  │   └─ 连续 N 次异常、同比突增等复杂规则
  │
  └─ perf.alerts.v1 ←──── AlertEvent
       │
       └─ Notifier Consumer
            │
            ├─ 读取 AlertEvent
            ├─ 按渠道分组
            ├─ 渲染消息模板
            └─ 发送通知
```

### 2.2 组件职责

| 组件 | 职责 | 技术选型 |
|------|------|---------|
| AlertConsumer | 消费慢请求，触发规则匹配 | Spring Kafka Listener |
| RuleEngine | 执行规则判断 | 内存规则树 + Redis 窗口 |
| WindowCalculator | 滑动窗口统计 | Redis Sorted Set / HyperLogLog |
| ThrottleService | 告警收敛控制 | Redis SETEX + Lua 脚本 |
| StateManager | 告警生命周期管理 | MySQL + Redis 缓存 |
| Notifier | 多渠道通知发送 | 策略模式 + 异步线程池 |
| TemplateEngine | 消息模板渲染 | Mustache / 自定义模板 |

---

## 3. 告警规则模型

### 3.1 规则类型详解

#### threshold — 单次阈值

```json
{
  "rule_type": "threshold",
  "rule_config": {
    "conditions": [
      {
        "field": "duration_ms",
        "operator": ">",
        "value": 3000,
        "severity": "WARNING"
      },
      {
        "field": "duration_ms",
        "operator": ">",
        "value": 5000,
        "severity": "CRITICAL"
      }
    ]
  }
}
```

#### consecutive — 连续超时

```json
{
  "rule_type": "consecutive",
  "rule_config": {
    "field": "duration_ms",
    "operator": ">",
    "value": 1000,
    "consecutive_count": 5,
    "severity": "WARNING",
    "window_seconds": 300
  }
}
```

#### window — 窗口统计

```json
{
  "rule_type": "window",
  "rule_config": {
    "window_type": "sliding",
    "window_seconds": 300,
    "field": "duration_ms",
    "operator": ">",
    "value": 1000,
    "threshold_type": "percentage",
    "threshold_value": 10,
    "severity": "WARNING"
  }
}
```

#### trend — 趋势异常

```json
{
  "rule_type": "trend",
  "rule_config": {
    "metric": "p95_duration_ms",
    "compare_with": "yesterday_same_time",
    "operator": ">",
    "ratio": 2.0,
    "severity": "WARNING"
  }
}
```

#### dead — 静默检测

```json
{
  "rule_type": "dead",
  "rule_config": {
    "window_seconds": 600,
    "min_requests": 1,
    "severity": "WARNING"
  }
}
```

### 3.2 规则配置表 (alert_rule)

```sql
CREATE TABLE alert_rule (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)   NOT NULL,
    name            VARCHAR(128)  NOT NULL,
    description     VARCHAR(512)  DEFAULT '',
    rule_type       VARCHAR(32)   NOT NULL COMMENT 'threshold|consecutive|window|trend|dead',
    rule_config     JSON          NOT NULL COMMENT '规则参数',
    severity        VARCHAR(16)   DEFAULT 'WARNING' COMMENT 'WARNING|CRITICAL',
    channels        JSON          NOT NULL COMMENT '通知渠道配置',
    
    -- 收敛配置
    throttle_minutes INT          DEFAULT 10 COMMENT '同规则同目标最小间隔(分钟)',
    silence_enabled  TINYINT      DEFAULT 0 COMMENT '是否支持静默',
    silence_max_hours INT         DEFAULT 24 COMMENT '最大静默时长',
    
    -- 生效时间
    schedule_type   VARCHAR(16)   DEFAULT 'ALWAYS' COMMENT 'ALWAYS|WORKING_HOURS|CUSTOM',
    schedule_config JSON          DEFAULT NULL COMMENT '生效时间配置',
    
    enabled         TINYINT       DEFAULT 1,
    created_by      VARCHAR(64)   NOT NULL,
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_project (project_id),
    INDEX idx_enabled (enabled)
);
```

---

## 4. 规则引擎实现

### 4.1 内存规则树

```java
@Component
public class RuleEngine {
    
    // 内存中的规则索引: project_id -> List<AlertRule>
    private final ConcurrentHashMap<String, List<AlertRule>> ruleIndex = 
        new ConcurrentHashMap<>();
    
    // 按项目加载规则
    @PostConstruct
    public void loadRules() {
        List<AlertRule> allRules = alertRuleMapper.selectAllEnabled();
        ruleIndex.putAll(
            allRules.stream().collect(Collectors.groupingBy(AlertRule::getProjectId))
        );
    }
    
    // 规则变更时刷新
    @EventListener
    public void onRuleChange(RuleChangeEvent event) {
        reloadRulesForProject(event.getProjectId());
    }
    
    public List<AlertEvent> evaluate(String projectId, List<PerformanceEvent> events) {
        List<AlertRule> rules = ruleIndex.getOrDefault(projectId, Collections.emptyList());
        List<AlertEvent> alerts = new ArrayList<>();
        
        for (AlertRule rule : rules) {
            if (!isInSchedule(rule)) continue;
            
            boolean matched = switch (rule.getRuleType()) {
                case "threshold" -> evaluateThreshold(rule, events);
                case "consecutive" -> evaluateConsecutive(rule, events);
                case "window" -> evaluateWindow(rule, events);
                case "trend" -> evaluateTrend(rule, events);
                case "dead" -> evaluateDead(rule, events);
                default -> false;
            };
            
            if (matched) {
                alerts.add(buildAlertEvent(rule, events));
            }
        }
        
        return alerts;
    }
}
```

### 4.2 滑动窗口计算

```java
@Component
public class WindowCalculator {
    
    @Autowired
    private StringRedisTemplate redisTemplate;
    
    /**
     * 滑动窗口计数
     * 使用 Redis Sorted Set，score 为时间戳
     */
    public boolean checkWindow(String ruleKey, String targetKey, 
                                int windowSeconds, int threshold) {
        String redisKey = String.format("perf:alert:window:%s:%s", ruleKey, targetKey);
        long now = System.currentTimeMillis();
        long windowStart = now - windowSeconds * 1000L;
        
        // 移除窗口外的数据
        redisTemplate.opsForZSet().removeRangeByScore(redisKey, 0, windowStart);
        
        // 添加当前事件
        redisTemplate.opsForZSet().add(redisKey, String.valueOf(now), now);
        
        // 设置过期时间
        redisTemplate.expire(redisKey, windowSeconds + 60, TimeUnit.SECONDS);
        
        // 获取窗口内计数
        Long count = redisTemplate.opsForZSet().zCard(redisKey);
        
        return count != null && count >= threshold;
    }
    
    /**
     * 连续计数 (使用 Redis String + Lua 原子操作)
     */
    public boolean checkConsecutive(String ruleKey, String targetKey,
                                     int consecutiveCount, int windowSeconds) {
        String redisKey = String.format("perf:alert:consecutive:%s:%s", ruleKey, targetKey);
        
        String lua = """
            local key = KEYS[1]
            local maxCount = tonumber(ARGV[1])
            local ttl = tonumber(ARGV[2])
            
            local current = redis.call('INCR', key)
            if current == 1 then
                redis.call('EXPIRE', key, ttl)
            end
            
            return current >= maxCount and 1 or 0
            """;
        
        Long result = redisTemplate.execute(
            new DefaultRedisScript<>(lua, Long.class),
            Collections.singletonList(redisKey),
            String.valueOf(consecutiveCount),
            String.valueOf(windowSeconds)
        );
        
        return result != null && result == 1;
    }
}
```

### 4.3 趋势对比计算

```java
@Component
public class TrendCalculator {
    
    @Autowired
    private ClickHouseRepository clickHouseRepository;
    
    public boolean checkTrend(String projectId, String interfacePath,
                               String metric, double ratio) {
        // 当前值
        double current = clickHouseRepository.queryMetric(
            projectId, interfacePath, metric, "now-1h", "now"
        );
        
        // 昨日同时段
        double yesterday = clickHouseRepository.queryMetric(
            projectId, interfacePath, metric, "now-25h", "now-24h"
        );
        
        if (yesterday == 0) return false;
        
        return current / yesterday >= ratio;
    }
}
```

---

## 5. 告警收敛与通知

### 5.1 收敛策略

```java
@Component
public class ThrottleService {
    
    @Autowired
    private StringRedisTemplate redisTemplate;
    
    /**
     * 检查是否可以通过收敛
     * 同规则同目标在 throttleMinutes 内只发一次
     */
    public boolean shouldSend(String ruleId, String targetKey, int throttleMinutes) {
        String redisKey = String.format("perf:alert:throttle:%s:%s", ruleId, targetKey);
        
        Boolean set = redisTemplate.opsForValue()
            .setIfAbsent(redisKey, "1", throttleMinutes, TimeUnit.MINUTES);
        
        return Boolean.TRUE.equals(set);
    }
    
    /**
     * 静默检查
     */
    public boolean isSilenced(String ruleId, String targetKey) {
        String redisKey = String.format("perf:alert:silence:%s:%s", ruleId, targetKey);
        return Boolean.TRUE.equals(redisTemplate.hasKey(redisKey));
    }
    
    /**
     * 设置静默
     */
    public void setSilence(String ruleId, String targetKey, int hours) {
        String redisKey = String.format("perf:alert:silence:%s:%s", ruleId, targetKey);
        redisTemplate.opsForValue().set(redisKey, "1", hours, TimeUnit.HOURS);
    }
}
```

### 5.2 通知渠道实现

```java
public interface Notifier {
    boolean send(AlertEvent alert, ChannelConfig config);
}

// 钉钉通知
@Component
public class DingTalkNotifier implements Notifier {
    
    @Override
    public boolean send(AlertEvent alert, ChannelConfig config) {
        String webhook = config.getWebhook();
        String secret = config.getSecret();
        
        DingMessage msg = DingMessage.builder()
            .msgtype("markdown")
            .markdown(Markdown.builder()
                .title(String.format("[%s] %s", alert.getSeverity(), alert.getRuleName()))
                .text(renderTemplate(alert))
                .build())
            .build();
        
        return sendToWebhook(webhook, secret, msg);
    }
}

// 邮件通知
@Component
public class EmailNotifier implements Notifier {
    
    @Autowired
    private JavaMailSender mailSender;
    
    @Override
    public boolean send(AlertEvent alert, ChannelConfig config) {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
        
        helper.setTo(config.getEmails().toArray(new String[0]));
        helper.setSubject(String.format("[%s] Perfscope 告警: %s", 
            alert.getSeverity(), alert.getRuleName()));
        helper.setText(renderHtmlTemplate(alert), true);
        
        mailSender.send(message);
        return true;
    }
}

// PagerDuty (CRITICAL 级别)
@Component
public class PagerDutyNotifier implements Notifier {
    
    @Override
    public boolean send(AlertEvent alert, ChannelConfig config) {
        if (!"CRITICAL".equals(alert.getSeverity())) {
            return false;  // 只发送 CRITICAL
        }
        
        PagerDutyEvent event = PagerDutyEvent.builder()
            .routingKey(config.getIntegrationKey())
            .eventAction("trigger")
            .payload(Payload.builder()
                .summary(alert.getSummary())
                .severity(alert.getSeverity().toLowerCase())
                .source(alert.getProjectId())
                .build())
            .build();
        
        return sendToPagerDuty(event);
    }
}

// Webhook 自定义
@Component
public class WebhookNotifier implements Notifier {
    
    @Override
    public boolean send(AlertEvent alert, ChannelConfig config) {
        WebhookPayload payload = WebhookPayload.builder()
            .eventType("alert.firing")
            .timestamp(alert.getCreatedAt())
            .data(alert)
            .build();
        
        return sendToUrl(config.getUrl(), payload, config.getHeaders());
    }
}
```

### 5.3 消息模板

```markdown
## 🔴 [{{severity}}] {{rule_name}}

**项目**: {{project_id}}
**接口**: {{http_method}} {{interface_path}}
**时间**: {{created_at}}
**耗时**: {{duration_ms}}ms (阈值 {{threshold_ms}}ms)
**近 5 分钟**: {{slow_count}} 次慢请求 / {{total_count}} 次总请求 ({{slow_rate}}%)
**规则**: {{rule_type}} - {{rule_description}}

---

[查看详情]({{detail_url}})
[确认告警]({{ack_url}})
[静默 1 小时]({{silence_url}}?duration=1h)
[静默 4 小时]({{silence_url}}?duration=4h)
```

---

## 6. 告警状态管理

### 6.1 状态机

```
                    ┌─────────────┐
                    │   FIRING    │
                    │  (触发中)    │
                    └──────┬──────┘
                           │
              ┌────────────┼────────────┐
              │            │            │
              ▼            ▼            ▼
       ┌──────────┐ ┌──────────┐ ┌──────────┐
       │ACKNOWLEDGED│ │RESOLVED  │ │ SILENCED │
       │ (已确认)  │ │ (已恢复)  │ │ (已静默)  │
       └──────────┘ └──────────┘ └──────────┘
              │            │            │
              │            │            │
              └────────────┴────────────┘
                           │
                           ▼
                    ┌─────────────┐
                    │   CLOSED    │
                    │  (已关闭)    │
                    └─────────────┘
```

### 6.2 状态转换条件

| 从状态 | 到状态 | 触发条件 |
|--------|--------|---------|
| FIRING | ACKNOWLEDGED | 用户点击"确认告警" |
| FIRING | RESOLVED | 连续 2 个窗口周期无异常 |
| FIRING | SILENCED | 用户点击"静默"或 API 调用 |
| ACKNOWLEDGED | RESOLVED | 连续 2 个窗口周期无异常 |
| ACKNOWLEDGED | FIRING | 新的异常事件触发（升级） |
| SILENCED | FIRING | 静默时间到期 |
| 任意 | CLOSED | 用户手动关闭或 7 天自动关闭 |

### 6.3 自动恢复检测

```java
@Component
public class AutoRecoveryChecker {
    
    @Scheduled(fixedRate = 60000)  // 每分钟检查
    public void checkRecovery() {
        // 查询 FIRING/ACKNOWLEDGED 状态的告警
        List<AlertEvent> activeAlerts = alertEventMapper
            .selectByStatusIn(List.of("FIRING", "ACKNOWLEDGED"));
        
        for (AlertEvent alert : activeAlerts) {
            // 检查最近 2 个窗口周期是否有新事件
            boolean hasRecentEvents = checkRecentEvents(
                alert.getProjectId(),
                alert.getInterfacePath(),
                alert.getRuleId(),
                getWindowMinutes(alert.getRuleId()) * 2
            );
            
            if (!hasRecentEvents) {
                // 自动恢复
                resolveAlert(alert);
                
                // 发送恢复通知
                sendRecoveryNotification(alert);
            }
        }
    }
}
```

---

## 7. 核心流程

### 7.1 告警触发完整流程

```
慢请求事件到达 AlertConsumer
  │
  ├─ 1. 反序列化事件
  ├─ 2. 按 project_id + interface_path 分组
  ├─ 3. 加载匹配的告警规则列表
  │
  ├─ 4. 逐条匹配规则
  │   │
  │   ├─ 检查生效时间 (schedule)
  │   ├─ 执行规则逻辑
  │   │   ├─ threshold: duration > value?
  │   │   ├─ consecutive: 连续计数 >= N?
  │   │   ├─ window: 窗口内百分比 > threshold?
  │   │   ├─ trend: 环比 > ratio?
  │   │   └─ dead: 窗口内零请求?
  │   │
  │   └─ 命中?
  │       ├─ Yes ──→ 5. 检查收敛
  │       │           │
  │       │           ├─ 检查静默?
  │       │           │   ├─ Yes ──→ 跳过
  │       │           │   └─ No ──→ 继续
  │       │           │
  │       │           ├─ 检查 throttle?
  │       │           │   ├─ Yes ──→ 写入 alert_event (FIRING)
  │       │           │   │          发送到 perf.alerts.v1
  │       │           │   └─ No ──→ 计数但不发送
  │       │           │
  │       └─ No ──→ 丢弃
  │
  └─ 6. 提交 Kafka offset
```

### 7.2 通知发送流程

```
Notifier Consumer 消费 perf.alerts.v1
  │
  ├─ 1. 读取 AlertEvent
  ├─ 2. 查询规则配置 (channels)
  ├─ 3. 按渠道分组
  │
  ├─ 4. 并行发送通知 (线程池)
  │   │
  │   ├─ Email ──→ SMTP 发送
  │   ├─ DingTalk ──→ Webhook 发送
  │   ├─ Feishu ──→ Webhook 发送
  │   ├─ PagerDuty ──→ API 发送 (仅 CRITICAL)
  │   └─ Webhook ──→ HTTP POST
  │
  ├─ 5. 记录发送日志
  └─ 6. 失败重试 (最多 3 次，指数退避)
```

---

## 8. 配置说明

### 8.1 告警引擎配置

```yaml
alert:
  engine:
    # 消费者配置
    consumer:
      instances: 2
      batch-size: 100
      poll-timeout-ms: 1000
    
    # 规则缓存
    rule-cache:
      enabled: true
      refresh-interval-sec: 60
    
    # 窗口计算
    window:
      redis-ttl-multiplier: 2  # TTL = window_seconds * 2
    
    # 收敛默认配置
    throttle:
      default-minutes: 10
      max-minutes: 1440  # 24h
    
    # 自动恢复
    auto-recovery:
      enabled: true
      check-interval-sec: 60
      window-multiplier: 2  # 2 个窗口周期无事件则恢复
    
  # 通知配置
  notification:
    # 线程池
    executor:
      core-pool-size: 5
      max-pool-size: 20
      queue-capacity: 1000
    
    # 重试
    retry:
      max-attempts: 3
      backoff-ms: 1000
      multiplier: 2
    
    # 渠道默认配置
    channels:
      email:
        smtp-host: smtp.company.com
        smtp-port: 587
        username: ${SMTP_USER}
        password: ${SMTP_PASSWORD}
        from: perfscope@company.com
      
      dingtalk:
        timeout-ms: 5000
      
      feishu:
        timeout-ms: 5000
      
      pagerduty:
        timeout-ms: 5000
      
      webhook:
        timeout-ms: 10000
        max-body-size-bytes: 1048576
```

---

## 9. 实现要点

### 9.1 性能优化

| 优化点 | 方案 |
|--------|------|
| 规则加载 | 内存缓存 + 变更事件刷新，避免每次查库 |
| 窗口计算 | Redis Pipeline 批量操作，减少 RTT |
| 收敛检查 | Lua 脚本保证原子性 |
| 通知发送 | 异步线程池 + 批量合并（同渠道同窗口的通知合并为一条） |
| 告警去重 | 同一 trace_id 在窗口内只触发一次 |

### 9.2 常见问题

| 问题 | 现象 | 处理方案 |
|------|------|---------|
| 告警风暴 | 大量接口同时触发告警 | 1. 收敛时间延长 2. 聚合通知 3. 批量静默 |
| 误报 | 偶发慢请求触发告警 | 1. 提高 consecutive 阈值 2. 增加窗口时长 |
| 漏报 | 真实问题未触发告警 | 1. 检查规则配置 2. 检查 Agent 采样率 3. 检查 Consumer Lag |
| 通知失败 | Webhook 超时 | 1. 重试 3 次 2. 降级到邮件 3. 记录失败日志 |
| 规则过多 | 内存占用高 | 1. 按需加载 2. LRU 缓存 3. 分页查询 |

---

## 10. 验收标准

### 10.1 功能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| ALERT-001 | 阈值告警 | duration > threshold 时正确触发 |
| ALERT-002 | 连续告警 | 连续 N 次超时正确触发 |
| ALERT-003 | 窗口告警 | 5min 内慢请求率 > 10% 正确触发 |
| ALERT-004 | 趋势告警 | P95 环比 > 200% 正确触发 |
| ALERT-005 | 静默检测 | 10min 零请求正确触发 |
| ALERT-006 | 告警收敛 | 同规则 10min 内只发 1 条 |
| ALERT-007 | 静默功能 | 点击静默后 1h 内不再发送 |
| ALERT-008 | 自动恢复 | 异常消失后 2 个窗口周期自动恢复 |
| ALERT-009 | 多渠道通知 | 邮件/钉钉/飞书/企微/PagerDuty/Webhook 均正常 |
| ALERT-010 | 告警确认 | 用户确认后状态变为 ACKNOWLEDGED |

### 10.2 性能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| PERF-L01 | 规则匹配 | 单条事件匹配 100 条规则 < 10ms |
| PERF-L02 | 告警延迟 | 事件产生到通知发送 < 30s |
| PERF-L03 | 并发规则 | 10000 条规则并发匹配无阻塞 |
| PERF-L04 | 通知吞吐 | 每秒发送 100 条通知无积压 |

---

## 11. 附录

### 11.1 与总方案对照表

| 本文档章节 | 总方案章节 | 说明 |
|-----------|-----------|------|
| 3.1 规则类型 | 3.5.1 | 补充每种规则的完整 JSON 配置 |
| 3.2 规则表 | 4.5 | 增加收敛和生效时间字段 |
| 4.2 窗口计算 | 3.5.2 | 补充 Redis 实现 |
| 5.1 收敛策略 | 3.5.2 | 细化 Lua 脚本 |
| 5.3 消息模板 | 3.5.3 | 补充变量定义 |
| 6.1 状态机 | — | 新增 ACKNOWLEDGED 状态 |
| 6.3 自动恢复 | — | 新增 |
| 9.2 常见问题 | — | 新增 |

### 11.2 相关文档

- [02 — 数据传输层细化方案](02-data-transport-layer.md)
- [03 — 数据存储层细化方案](03-data-storage-layer.md)
- [04 — API 服务与看板细化方案](04-api-and-dashboard.md)
