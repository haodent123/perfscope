# 01 — Agent 采集层细化方案

> 模块: Agent Collection Layer  
> 对应总方案: [3.1 无侵入式拦截层](../性能监控平台设计方案-v2.1.md#31-无侵入式拦截层)  
> 版本: v1.0 | 日期: 2026-05-17

---

## 目录

1. [概述](#1-概述)
2. [架构设计](#2-架构设计)
3. [Java Agent 详细设计](#3-java-agent-详细设计)
4. [多语言 SDK 设计](#4-多语言-sdk-设计)
5. [网关插件设计](#5-网关插件设计)
6. [数据模型与消息格式](#6-数据模型与消息格式)
7. [核心流程](#7-核心流程)
8. [配置说明](#8-配置说明)
9. [实现要点与性能优化](#9-实现要点与性能优化)
10. [验收标准](#10-验收标准)
11. [附录](#11-附录)

---

## 1. 概述

### 1.1 模块职责

Agent 采集层负责在被监控应用运行时**无侵入地**拦截 HTTP 请求，记录请求耗时、状态码、堆栈等元数据，并通过异步缓冲 + 批量上报的方式将数据发送到下游 Kafka。

### 1.2 设计目标

| 目标 | 指标 |
|------|------|
| 零侵入 | 不修改业务代码，通过 JVM Agent / Middleware / 装饰器注入 |
| 低开销 | p99 额外延迟 < 1ms，Agent CPU < 5%，内存 < 128MB |
| 高可靠 | Agent 故障不影响业务，支持本地 spill 文件兜底 |
| 可灰度 | 支持项目级、实例级灰度，配置秒级热更新 |
| 多语言 | Java（主力）、Python、Go、Node.js、网关层 Lua |

### 1.3 模块边界

```
┌──────────────────────────────────────────────┐
│           Agent 采集层 (本模块)               │
│  ┌─────────┐  ┌─────────┐  ┌─────────────┐  │
│  │ Java    │  │ Python  │  │ Nginx/网关  │  │
│  │ Agent   │  │ SDK     │  │ Lua 插件    │  │
│  └────┬────┘  └────┬────┘  └──────┬──────┘  │
│       │            │              │         │
│       └────────────┴──────────────┘         │
│                  │                          │
│       ┌─────────┴──────────┐               │
│       │ 本地缓冲 + 批量上报 │               │
│       │ (Kafka / spill 文件)│               │
│       └────────────────────┘               │
└──────────────────────────────────────────────┘
                  │
                  ▼
┌──────────────────────────────────────────────┐
│      下游模块: 数据传输层 (02)                │
│      Kafka / OTel Collector                  │
└──────────────────────────────────────────────┘
```

**输入**: HTTP 请求 / 响应（被监控应用运行时产生）  
**输出**: `PerformanceEvent` JSON 消息 → Kafka Topic  
**不处理**: 数据聚合、告警判断、LLM 分析、看板展示

---

## 2. 架构设计

### 2.1 组件架构图

```
┌────────────────────────────────────────────────────────────────┐
│                        被监控应用进程                           │
│  ┌────────────────────────────────────────────────────────┐   │
│  │                    Java Agent (JVM)                     │   │
│  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐    │   │
│  │  │ ClassFile   │  │  Interceptor│  │  Context    │    │   │
│  │  │ Transformer │  │  (计时逻辑)  │  │  Manager    │    │   │
│  │  │ (ByteBuddy) │  │             │  │ (ThreadLocal│    │   │
│  │  │             │  │             │  │  + 透传)    │    │   │
│  │  └──────┬──────┘  └──────┬──────┘  └──────┬──────┘    │   │
│  │         │                │                │           │   │
│  │         └────────────────┴────────────────┘           │   │
│  │                          │                            │   │
│  │         ┌────────────────┴────────────────┐           │   │
│  │         │          Event Builder          │           │   │
│  │         │  (构造 PerformanceEvent JSON)   │           │   │
│  │         └────────────────┬────────────────┘           │   │
│  │                          │                            │   │
│  │         ┌────────────────┴────────────────┐           │   │
│  │         │         Local Ring Buffer        │           │   │
│  │         │   (Disruptor / ArrayBlockingQueue)│         │   │
│  │         │   size=4096, drop-head on full   │           │   │
│  │         └────────────────┬────────────────┘           │   │
│  │                          │                            │   │
│  │         ┌────────────────┴────────────────┐           │   │
│  │         │      Async Sender (独立线程)      │           │   │
│  │         │  ┌────────────┐  ┌────────────┐  │           │   │
│  │         │  │ Kafka      │  │ Spill File │  │           │   │
│  │         │  │ Producer   │  │ (降级兜底)  │  │           │   │
│  │         │  └────────────┘  └────────────┘  │           │   │
│  │         └─────────────────────────────────┘            │   │
│  └────────────────────────────────────────────────────────┘   │
│                           │                                    │
│  ┌────────────────────────┴────────────────────────┐          │
│  │           业务应用 (Spring Boot / WebFlux)        │          │
│  │  HTTP Request → Controller → Service → DB        │          │
│  └─────────────────────────────────────────────────┘          │
└────────────────────────────────────────────────────────────────┘
```

### 2.2 核心时序图

```
HTTP Request          Servlet Filter      Agent Interceptor     Ring Buffer      Kafka Sender
     │                      │                    │                   │                │
     │ ───────────────────> │                    │                   │                │
     │                      │ ─────────────────> │                   │                │
     │                      │                    │ record start_ts   │                │
     │                      │                    │ (System.nanoTime) │                │
     │                      │ ─────────────────> │                   │                │
     │                      │    执行业务逻辑      │                   │                │
     │                      │ <───────────────── │                   │                │
     │                      │                    │ calc duration     │                │
     │                      │                    │ build Event       │                │
     │                      │                    │ ────────────────> │                │
     │                      │                    │                   │ offer(event)   │
     │                      │                    │                   │ ──────────────>│
     │                      │                    │                   │                │ batch flush
     │                      │ <───────────────── │                   │                │ (interval/大小)
     │ <─────────────────── │                    │                   │                │
```

---

## 3. Java Agent 详细设计

### 3.1 技术选型决策

| 方案 | 性能 | 维护性 | 兼容性 | 结论 |
|------|------|--------|--------|------|
| 纯 ASM 手写 | ⭐⭐⭐ | ⭐ | ⭐ | 仅作极端性能备用 |
| **Byte Buddy** | ⭐⭐⭐ | ⭐⭐⭐ | ⭐⭐⭐ | **主路径** |
| Spring AOP | ⭐⭐ | ⭐⭐⭐ | ⭐⭐ | 降级方案 |
| Java Instrumentation API | ⭐⭐ | ⭐⭐ | ⭐⭐ | 底层支撑 |

**结论**: 以 Byte Buddy 为主路径，ASM 作为极端性能敏感场景（如每秒 10 万+ QPS 接口）的可选降级。

### 3.2 Byte Buddy 插桩点

```java
// 核心 Transformer 注册
new AgentBuilder.Default()
    .with(AgentBuilder.Listener.StreamWriting.toSystemError())
    .type(
        // 匹配 Servlet Filter / DispatcherServlet / Controller
        namedOneOf(
            "javax.servlet.Filter",
            "jakarta.servlet.Filter",
            "org.springframework.web.servlet.DispatcherServlet",
            "org.springframework.web.reactive.DispatcherHandler"
        )
    )
    .transform((builder, typeDescription, classLoader, module, protectionDomain) ->
        builder.method(
            namedOneOf("doFilter", "service", "handle")
                .and(isPublic())
                .and(takesArguments(2).or(takesArguments(3)))
        ).intercept(
            MethodDelegation.to(PerfInterceptor.class)
                .appendParameterBinder(
                    Morph.Binder.install(Morpher.class)
                )
        )
    )
    .installOn(instrumentation);
```

### 3.3 拦截器实现

```java
public class PerfInterceptor {
    
    @RuntimeType
    public static Object intercept(
            @Morph Morpher morpher,
            @Origin Method method,
            @AllArguments Object[] args,
            @SuperCall Callable<?> callable) throws Exception {
        
        // 1. 采样判断（前置过滤，避免不必要的上下文创建）
        if (!Sampler.shouldSample()) {
            return callable.call();
        }
        
        // 2. 创建上下文
        PerfContext ctx = ContextManager.create();
        ctx.setStartNano(System.nanoTime());
        ctx.setInterface(extractPath(args));
        
        try {
            // 3. 执行业务方法
            Object result = callable.call();
            
            // 4. 记录成功
            ctx.setStatusCode(extractStatus(args, result, null));
            return result;
            
        } catch (Exception e) {
            // 5. 记录异常
            ctx.setStatusCode(500);
            ctx.setException(e);
            throw e;
            
        } finally {
            // 6. 计算耗时并上报
            long durationNanos = System.nanoTime() - ctx.getStartNano();
            long durationMs = TimeUnit.NANOSECONDS.toMillis(durationNanos);
            
            ctx.setDurationMs(durationMs);
            
            // 堆栈采集判断
            if (durationMs >= Config.getStacktraceThresholdMs()) {
                ctx.setStackTrace(captureStackTrace());
            }
            
            // 构建事件并入队
            PerformanceEvent event = EventBuilder.build(ctx);
            Buffer.offer(event);
            
            // 清理上下文
            ContextManager.clear();
        }
    }
}
```

### 3.4 异步上下文透传

```java
/**
 * 支持以下异步场景的 trace 上下文透传：
 * 1. Executor / ThreadPoolExecutor
 * 2. CompletableFuture
 * 3. Spring WebFlux (Reactor)
 * 4. Virtual Threads (JDK 21+)
 */

// Executor 包装
public class PerfExecutorWrapper implements Executor {
    private final Executor delegate;
    private final PerfContext parentContext;
    
    @Override
    public void execute(Runnable command) {
        delegate.execute(() -> {
            ContextManager.set(parentContext);
            try {
                command.run();
            } finally {
                ContextManager.clear();
            }
        });
    }
}

// Reactor (WebFlux) Hook
Hooks.onEachOperator("perfscope", publisher -> {
    if (publisher instanceof Mono) {
        return ((Mono<?>) publisher).contextWrite(ctx -> {
            PerfContext perfCtx = ContextManager.get();
            if (perfCtx != null) {
                return ctx.put(PerfContext.class, perfCtx);
            }
            return ctx;
        });
    }
    return publisher;
});
```

### 3.5 版本管理与灰度发布

```
┌─────────────────────────────────────────┐
│           平台配置中心                   │
│  ┌─────────────────────────────────┐   │
│  │  project: order-service          │   │
│  │  ├─ agent_version: "1.2.3"       │   │
│  │  ├─ rollout_strategy: "gradual"  │   │
│  │  │   ├─ stage: 1 (10% instances) │   │
│  │  │   ├─ stage: 2 (50% instances) │   │
│  │  │   └─ stage: 3 (100%)          │   │
│  │  └─ ip_whitelist: ["10.0.1.*"]   │   │
│  └─────────────────────────────────┘   │
└──────────────────┬──────────────────────┘
                   │ SSE 推送
                   ▼
┌─────────────────────────────────────────┐
│            Agent 端                       │
│  ├─ 启动时注册：上报 {project, ip,       │
│  │   hostname, current_version}         │
│  ├─ 建立 SSE 长连接接收配置变更           │
│  ├─ 收到新版本时，下载 JAR 到本地缓存      │
│  ├─ 按 rollout_strategy 判断是否切换     │
│  ├─ 切换失败自动回滚上一版本               │
│  └─ 紧急回滚：收到 "version=rollback"     │
│     5s 内恢复上一版本逻辑                  │
└─────────────────────────────────────────┘
```

---

## 4. 多语言 SDK 设计

### 4.1 统一消息格式

所有语言 SDK 使用同一 JSON Schema（见总方案 3.2.2），确保消费者端语言无关。

### 4.2 Python SDK

```python
# perfscope-python
# 安装: pip install perfscope-python

# FastAPI 中间件
from perfscope import PerfScopeMiddleware

app.add_middleware(PerfScopeMiddleware,
    project="order-service",
    threshold_ms=1000,
    kafka_brokers="kafka:9092"
)

# 装饰器方式（Django/Flask）
from perfscope import monitor

@monitor(path="/api/order/create")
def create_order(request):
    ...
```

### 4.3 Go Middleware

```go
// perfscope/go
// go get github.com/perfscope/go

package main

import (
    _ "github.com/perfscope/go/autoinject"  // init() 自动注册
)

// 或手动包装 Handler
http.Handle("/api/", perfscope.Wrap(mux, &perfscope.Config{
    Project: "order-service",
    ThresholdMs: 1000,
}))
```

### 4.4 Node.js 中间件

```javascript
// npm install perfscope-node

const perfscope = require('perfscope-node');

// Express
app.use(perfscope({
    project: 'order-service',
    thresholdMs: 1000,
    kafkaBrokers: 'kafka:9092'
}));

// Fastify
fastify.register(require('perfscope-node/fastify'), {
    project: 'order-service'
});
```

### 4.5 各语言 SDK 功能对照

| 功能 | Java Agent | Python SDK | Go SDK | Node.js SDK |
|------|-----------|------------|--------|-------------|
| 自动拦截 | ✅ Byte Buddy | ✅ Middleware | ✅ Handler wrap | ✅ Middleware |
| 异步上报 | ✅ Kafka Producer | ✅ Kafka / 直写 | ✅ Kafka | ✅ Kafka |
| 本地缓冲 | ✅ Ring Buffer | ✅ Queue | ✅ Channel | ✅ Queue |
| Spill 文件 | ✅ | ✅ | ✅ | ✅ |
| 堆栈采集 | ✅ | ✅ cProfile | ✅ pprof | ✅ async_hooks |
| 上下文透传 | ✅ Executor/WebFlux | ✅ asyncio | ✅ goroutine | ✅ AsyncLocalStorage |

---

## 5. 网关插件设计

### 5.1 Nginx OpenResty Lua

```lua
-- perfscope.lua
-- 在 access 阶段记录开始时间，在 log 阶段计算耗时并上报

local perfscope = require "perfscope"

function perfscope.access()
    ngx.ctx.perf_start = ngx.now()
end

function perfscope.log()
    local duration_ms = (ngx.now() - ngx.ctx.perf_start) * 1000
    local event = {
        trace_id = ngx.var.request_id or uuid(),
        project_id = ngx.var.perf_project or "default",
        interface_path = ngx.var.uri,
        http_method = ngx.var.request_method,
        status_code = tonumber(ngx.var.status),
        duration_ms = math.floor(duration_ms),
        client_ip = ngx.var.remote_addr,
        timestamp = os.date("!%Y-%m-%dT%H:%M:%SZ")
    }
    
    -- 异步发送到 Kafka (通过 lua-resty-kafka)
    perfscope.send(event)
end
```

### 5.2 Kong Plugin

```lua
-- kong/plugins/perfscope/handler.lua
local PerfScopeHandler = {
    VERSION = "1.0.0",
    PRIORITY = 1000,
}

function PerfScopeHandler:access(conf)
    kong.ctx.plugin.perf_start = ngx.now()
end

function PerfScopeHandler:log(conf)
    local duration = (ngx.now() - kong.ctx.plugin.perf_start) * 1000
    -- 上报逻辑...
end

return PerfScopeHandler
```

---

## 6. 数据模型与消息格式

### 6.1 Agent 注册消息

Agent 启动时向平台发送注册消息：

```json
{
  "type": "agent.register",
  "project_id": "order-service",
  "agent_version": "1.2.3",
  "hostname": "pod-xxx",
  "ip": "10.0.1.15",
  "language": "java",
  "language_version": "17.0.8",
  "framework": "spring-boot-3.2.0",
  "timestamp": "2026-05-17T08:00:00Z"
}
```

### 6.2 Agent 心跳消息

每 30s 发送一次：

```json
{
  "type": "agent.heartbeat",
  "project_id": "order-service",
  "agent_version": "1.2.3",
  "ip": "10.0.1.15",
  "metrics": {
    "buffer_size": 4096,
    "buffer_used": 128,
    "dropped_count": 0,
    "send_success": 15000,
    "send_failed": 2,
    "avg_send_latency_ms": 5
  },
  "timestamp": "2026-05-17T08:00:30Z"
}
```

### 6.3 性能事件消息 (PerformanceEvent)

见总方案 [3.2.2 消息格式](../性能监控平台设计方案-v2.1.md#322-消息格式-json-schema)。

---

## 7. 核心流程

### 7.1 采样决策流程

```
HTTP 请求完成
  │
  ▼
┌─────────────────────┐
│ duration >= threshold? │
└─────────────────────┘
  │
  ├─ Yes ──→ 100% 采集 ──→ slow-requests Topic
  │              │
  │              ├─ duration >= stacktrace_threshold_ms?
  │              │   ├─ Yes ──→ 附带 stack_trace
  │              │   └─ No  ──→ 不附带 stack_trace
  │
  └─ No ───→ 自适应采样判断
               │
               ├─ QPS < 100 ──→ 采样率 100%
               ├─ QPS 100-1000 ──→ 采样率 10%
               ├─ QPS 1000-10000 ──→ 采样率 1%
               └─ QPS > 10000 ──→ 采样率 0.1%
               │
               ├─ random() < rate? ──→ requests Topic
               └─ 否则 ──→ 丢弃
```

### 7.2 故障隔离流程

```
拦截逻辑执行
  │
  ├─ 正常完成 ──→ 正常上报
  │
  └─ 发生异常 ──→ catch(Throwable t)
       │
       ├─ 记录异常到 JMX / 日志 (DEBUG 级别)
       ├─ 丢弃本次采集（不抛给业务）
       └─ 连续异常计数 +1
            │
            └─ 连续异常 >= 10?
                 ├─ Yes ──→ 自动降级 60s（停止采集，仅计数）
                 └─ No  ──→ 继续运行
```

### 7.3 发送降级流程

```
事件入队 Ring Buffer
  │
  ├─ 队列未满 ──→ 等待批量刷新
  │
  └─ 队列满 ──→ drop-head 丢弃最旧事件
       │
       ├─ dropped_count + 1
       └─ 记录到 JMX

批量刷新触发条件:
  1. 数量达到 batch_size (默认 200)
  2. 时间达到 flush_interval_ms (默认 1000ms)
  3. JVM shutdown hook

发送 Kafka:
  ├─ 成功 ──→ 清空批次
  ├─ 网络超时 ──→ 重试 3 次 (指数退避)
  └─ 持续失败 ──→ 写入 Spill File (.perfscope/spill/)
       │
       └─ 重启时检测 Spill File ──→ 重传
```

---

## 8. 配置说明

### 8.1 Agent 配置文件 (agent.yaml)

```yaml
# Agent 基础配置
agent:
  # 应用标识
  project:
    id: "order-service"           # 项目唯一标识
    name: "订单服务"               # 项目显示名称
    env: "production"             # 环境: dev/staging/production
  
  # Agent 版本与更新
  version: "1.2.3"
  update:
    enabled: true                 # 允许热更新
    check_interval_sec: 30        # 配置检查间隔（SSE 连接断开后回退）
    rollback_on_failure: true     # 更新失败自动回滚
  
  # 性能阈值
  threshold:
    default_ms: 1000              # 默认阈值
    stacktrace_ms: 3000           # 堆栈采集阈值
    interfaces:                   # 接口级阈值
      - path: "/api/export/**"
        threshold_ms: 5000
      - path: "/api/health"
        threshold_ms: 100
        enabled: false            # 排除健康检查接口
  
  # 采样策略
  sampling:
    base_rate: 0.01               # 基础采样率 (1%)
    adaptive: true                # 启用自适应采样
    adaptive_rules:               # 自适应规则
      - qps_max: 100
        rate: 1.0
      - qps_max: 1000
        rate: 0.1
      - qps_max: 10000
        rate: 0.01
      - qps_max: 100000
        rate: 0.001
  
  # 数据传输
  transport:
    type: "kafka"                 # kafka / http / file
    kafka:
      bootstrap_servers: "kafka:9092"
      topic_requests: "perf.requests.v1"
      topic_slow: "perf.slow-requests.v1"
      acks: "1"                   # 0/1/all
      compression: "lz4"
      retries: 3
      batch_size: 200
      linger_ms: 100
    http:                         # HTTP 直写（降级场景）
      endpoint: "https://perfscope.internal/api/v1/agent/report"
      timeout_ms: 5000
  
  # 本地缓冲
  buffer:
    type: "disruptor"             # disruptor / array_blocking_queue
    size: 4096
    strategy: "drop_head"         # drop_head / drop_tail / block
    flush_interval_ms: 1000
    batch_size: 200
  
  # Spill 文件（Kafka 不可用时兜底）
  spill:
    enabled: true
    dir: ".perfscope/spill"
    max_size_mb: 500
    max_files: 100
    flush_interval_sec: 60
  
  # 上下文透传
  context:
    async_propagation: true       # 异步上下文透传
    max_depth: 100                # 调用链最大深度
  
  # 自我保护
  self_protection:
    enabled: true
    max_cpu_percent: 5.0          # CPU 超过则降级
    max_memory_mb: 128            # 内存超过则降级
    degrade_duration_sec: 60      # 降级持续时间
  
  # 健康检查
  health:
    enabled: true
    port: 0                       # 0 = 复用业务端口
    path: "/perfscope/health"
  
  # 日志
  logging:
    level: "INFO"                 # TRACE/DEBUG/INFO/WARN/ERROR
    file: ".perfscope/agent.log"
    max_size_mb: 100
    max_files: 5
```

### 8.2 JVM 启动参数

```bash
# 方式 A: JVM 参数启动
java \
  -javaagent:/opt/perfscope/perf-agent.jar=config=/opt/perfscope/agent.yaml \
  -Dperfscope.project=order-service \
  -jar app.jar

# 方式 B: Attach API 动态挂载（无需重启）
jcmd <pid> PerfScope.attach config=/opt/perfscope/agent.yaml

# 方式 C: K8s Init Container
# 在 Pod spec 中注入环境变量:
# JAVA_TOOL_OPTIONS=-javaagent:/opt/perfscope/perf-agent.jar
```

---

## 9. 实现要点与性能优化

### 9.1 性能基准

| 操作 | p50 | p95 | p99 | 测试条件 |
|------|-----|-----|-----|---------|
| nanoTime × 2 | < 0.001ms | < 0.001ms | < 0.001ms | x86_64, JDK 17 |
| 元数据提取 | 0.02ms | 0.05ms | 0.1ms | Spring Boot, 100 并发 |
| Ring Buffer offer | 0.01ms | 0.02ms | 0.05ms | Disruptor, 4096 容量 |
| **合计额外开销** | **< 0.05ms** | **< 0.1ms** | **< 0.2ms** | — |
| 堆栈采集 | 1-3ms | 5ms | 10ms | 仅 >stacktrace_threshold_ms |

### 9.2 关键技术难点

| 难点 | 方案 |
|------|------|
| Byte Buddy 与类加载器隔离 | Agent 使用独立 ClassLoader，避免与业务依赖冲突；shade 所有第三方依赖 |
| WebFlux 异步链路透传 | 通过 Reactor Hooks + Context 传递，避免 ThreadLocal |
| Virtual Threads 兼容性 | JDK 21+ 使用 `ScopedValue`（JEP 446）替代 ThreadLocal |
| Spring Boot 3.x (Jakarta) | 同时匹配 `javax.servlet` 和 `jakarta.servlet` 包名 |
| 大量接口的阈值配置 | 支持 Ant 风格路径匹配 (`/api/**`)，内存中构建 Trie 树加速匹配 |
| Kafka Producer 启动延迟 | 使用异步初始化，首次发送时才创建 Producer，避免应用启动变慢 |

### 9.3 内存优化

```
对象池复用:
  - PerformanceEvent 对象使用 Recycler 对象池
  - StringBuilder 复用（线程局部缓存）
  - 避免在热路径创建临时对象

堆栈采集优化:
  - 使用 Throwable.getStackTrace() 而非 new Exception().getStackTrace()
  - 限制堆栈深度（默认 50 帧）
  - 异步格式化（发送线程中再做字符串拼接）
```

---

## 10. 验收标准

### 10.1 功能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| AGENT-001 | Spring Boot 2.x 拦截 | MVC 接口正常采集，数据完整 |
| AGENT-002 | Spring Boot 3.x 拦截 | Jakarta Servlet 兼容，数据完整 |
| AGENT-003 | WebFlux 异步透传 | Mono/Flux 链路透传正确，trace 不中断 |
| AGENT-004 | 异常场景 | Agent 异常不抛给业务，业务正常响应 |
| AGENT-005 | 故障降级 | Kafka 断开时写入 Spill File，恢复后重传 |
| AGENT-006 | 配置热更新 | 平台修改采样率后 5s 内 Agent 生效 |
| AGENT-007 | 灰度发布 | 按 IP 段灰度，新版本只影响目标实例 |
| AGENT-008 | 自我保护 | Agent CPU > 5% 时自动降级，业务无感知 |
| AGENT-009 | 多项目隔离 | 同一 JVM 内不同项目配置互不干扰 |
| AGENT-010 | 卸载能力 | Attach 方式挂载后，支持 detach 卸载 |

### 10.2 性能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| PERF-001 | 基准延迟 | p99 额外延迟 < 1ms（不含堆栈采集） |
| PERF-002 | 高并发 | 10000 QPS 下，Agent 不丢数据 |
| PERF-003 | 内存占用 | Agent 内存 < 128MB |
| PERF-004 | CPU 占用 | Agent CPU < 5% |
| PERF-005 | 启动影响 | 应用启动时间增加 < 5% |

### 10.3 兼容性矩阵

| 框架 | 最低版本 | 最高版本 | 状态 |
|------|---------|---------|------|
| Spring Boot (MVC) | 2.0 | 3.2 | ✅ 已验证 |
| Spring Boot (WebFlux) | 2.0 | 3.2 | 🚧 待验证 |
| Tomcat | 8.5 | 10.1 | ✅ 已验证 |
| Jetty | 9.4 | 12.0 | ⏳ 计划中 |
| Undertow | 2.0 | 2.3 | ⏳ 计划中 |
| WebLogic | 12c | 14c | ⏳ 计划中 |
| JDK | 8 | 21 | ✅ 已验证 |

---

## 11. 附录

### 11.1 与总方案对照表

| 本文档章节 | 总方案章节 | 说明 |
|-----------|-----------|------|
| 3.1 技术选型 | 3.1.1 | 明确 Byte Buddy 为主路径 |
| 3.4 异步上下文 | 3.1.1 | 新增 WebFlux / Virtual Threads |
| 3.5 灰度发布 | 3.1.1 | 细化 SSE 推送 + 实例级灰度 |
| 4.x 多语言 SDK | 3.1.2 | 补充具体接入代码 |
| 5.x 网关插件 | 3.1.2 | 新增 Kong Plugin |
| 7.1 采样决策 | 3.2.3 | 细化自适应采样规则 |
| 7.2 故障隔离 | 3.1.1 | 新增连续异常降级 |
| 8.1 配置说明 | 3.1.1 | 完整 YAML 配置项 |
| 9.2 技术难点 | — | 新增 |
| 10.3 兼容性 | — | 新增 |

### 11.2 相关文档

- [02 — 数据传输层细化方案](02-data-transport-layer.md)
- [08 — 部署与运维手册](08-deployment-and-operations.md)
