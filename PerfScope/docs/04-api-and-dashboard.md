# 04 — API 服务与看板细化方案

> 模块: API Service & Dashboard  
> 对应总方案: [3.4 看板统计与 API 设计](../性能监控平台设计方案-v2.1.md#34-看板统计与-api-设计)  
> 版本: v1.0 | 日期: 2026-05-17

---

## 目录

1. [概述](#1-概述)
2. [架构设计](#2-架构设计)
3. [后端 API 详细设计](#3-后端-api-详细设计)
4. [前端看板设计](#4-前端看板设计)
5. [数据查询与聚合](#5-数据查询与聚合)
6. [导出功能](#6-导出功能)
7. [配置说明](#7-配置说明)
8. [实现要点](#8-实现要点)
9. [验收标准](#9-验收标准)
10. [附录](#10-附录)

---

## 1. 概述

### 1.1 模块职责

API 服务与看板是用户与性能监控平台的**主要交互入口**，负责：

1. **API 服务**: 提供 RESTful API，支撑看板数据查询、配置管理、分析任务调度
2. **看板前端**: 可视化展示性能数据，支持多维度钻取、趋势分析、调用链追踪
3. **导出功能**: 支持接口数据、告警记录的批量导出（Excel/CSV）
4. **限流与防护**: API 限流、防刷、鉴权

### 1.2 设计目标

| 目标 | 指标 |
|------|------|
| 看板加载 | 首页 < 2s，200 并发 |
| API 延迟 | p99 < 500ms（简单查询），p99 < 2s（聚合查询） |
| 实时性 | 数据延迟 < 10s（从请求发生到看板可见） |
| 并发 | 支持 200 并发用户同时访问 |
| 浏览器兼容 | Chrome 90+, Firefox 88+, Edge 90+, Safari 14+ |

### 1.3 模块边界

```
上游: 用户 (浏览器 / 脚本 / 第三方系统)
  │
  ├─ HTTP Request ──────────────────────────> API Gateway / Nginx
  │                                              │
  │                                              ▼
  │                              ┌───────────────────────────────┐
  │                              │      API 服务 (Spring Boot)    │
  │                              │  ┌─────────────────────────┐  │
  │                              │  │  DashboardController    │  │
  │                              │  │  InterfaceController    │  │
  │                              │  │  TraceController        │  │
  │                              │  │  AnalysisController     │  │
  │                              │  │  ConfigController       │  │
  │                              │  │  AlertController        │  │
  │                              │  │  ExportController       │  │
  │                              │  └─────────────────────────┘  │
  │                              │              │                 │
  │                              │  ┌───────────┴───────────┐   │
  │                              │  │  Service Layer         │   │
  │                              │  │  ├─ DashboardService   │   │
  │                              │  │  ├─ InterfaceService   │   │
  │                              │  │  ├─ TraceService       │   │
  │                              │  │  ├─ AnalysisService    │   │
  │                              │  │  └─ ExportService      │   │
  │                              │  └────────────────────────┘   │
  │                              └───────────────────────────────┘
  │                                              │
  │                              ┌───────────────┼───────────────┐
  │                              │               │               │
  │                              ▼               ▼               ▼
  │                         ┌────────┐  ┌─────────────┐  ┌────────────┐
  │                         │ MySQL  │  │     ES      │  │ ClickHouse │
  │                         │ 配置/分钟│  │  明细检索   │  │ 趋势聚合   │
  │                         └────────┘  └─────────────┘  └────────────┘
  │
  ▼
浏览器 ─────> Vue3 SPA (Dashboard)
  │
  ├─ /overview       总览仪表盘
  ├─ /interfaces     接口分析
  ├─ /interfaces/:path/traces  调用链
  ├─ /config         配置管理
  └─ /alerts         告警历史
```

---

## 2. 架构设计

### 2.1 后端架构

```
┌─────────────────────────────────────────────────────────────┐
│                      API Gateway (Nginx)                     │
│  - 静态资源服务                                              │
│  - API 反向代理                                              │
│  - 限流 (漏桶算法)                                           │
│  - SSL 终止                                                  │
└──────────────────────┬──────────────────────────────────────┘
                       │
┌──────────────────────┴──────────────────────────────────────┐
│                   Spring Boot 3.3.x (Java 17)               │
│  ┌─────────────┐  ┌─────────────┐  ┌─────────────────────┐  │
│  │   Web Layer │  │  Service    │  │   Repository        │  │
│  │  (Controllers)│  │   Layer     │  │   Layer             │  │
│  │             │  │             │  │                     │  │
│  │ Dashboard   │  │ Dashboard   │  │ MyBatis Plus        │  │
│  │ Interface   │──│ Interface   │──│ ES Client           │  │
│  │ Trace       │  │ Trace       │  │ ClickHouse JDBC     │  │
│  │ Analysis    │  │ Analysis    │  │ Redis Template      │  │
│  │ Config      │  │ Config      │  │                     │  │
│  │ Alert       │  │ Alert       │  │                     │  │
│  │ Export      │  │ Export      │  │                     │  │
│  └─────────────┘  └─────────────┘  └─────────────────────┘  │
│         │                │                  │                │
│  ┌──────┴────────────────┴──────────────────┴──────┐         │
│  │              Cross-cutting Concerns             │         │
│  │  ├─ JWT Auth Filter                             │         │
│  │  ├─ Rate Limit Interceptor                      │         │
│  │  ├─ Audit Log Aspect                            │         │
│  │  ├─ Global Exception Handler                    │         │
│  │  ├─ CORS Config                                 │         │
│  │  └─ Request/Response Logging                    │         │
│  └─────────────────────────────────────────────────┘         │
└─────────────────────────────────────────────────────────────┘
```

### 2.2 前端架构

```
┌─────────────────────────────────────────────────────────────┐
│                      Vue 3.4 + Vite 5                        │
│  ┌───────────────────────────────────────────────────────┐  │
│  │                    Pinia (状态管理)                     │  │
│  │  ├─ dashboardStore   │  interfaceStore               │  │
│  │  ├─ traceStore       │  configStore                  │  │
│  │  ├─ alertStore       │  authStore                    │  │
│  │  └─ analysisStore    │  exportStore                  │  │
│  └───────────────────────────────────────────────────────┘  │
│  ┌───────────────────────────────────────────────────────┐  │
│  │                    Vue Router 4                        │  │
│  │  /overview /interfaces /traces /config /alerts        │  │
│  └───────────────────────────────────────────────────────┘  │
│  ┌───────────────────────────────────────────────────────┐  │
│  │              Axios + 请求拦截器                        │  │
│  │  ├─ JWT 自动附加                                      │  │
│  │  ├─ Token 刷新                                        │  │
│  │  ├─ 错误统一处理 (401/403/500)                        │  │
│  │  └─ 请求取消 (页面切换时)                             │  │
│  └───────────────────────────────────────────────────────┘  │
│  ┌───────────────────────────────────────────────────────┐  │
│  │              UI Components (Ant Design Vue 4)         │  │
│  │  ├─ 图表: ECharts 5.5+                               │  │
│  │  ├─ 表格: ATable (虚拟滚动)                          │  │
│  │  ├─ 时间选择: ARangePicker                           │  │
│  │  └─ 加载状态: ASkeleton / ASpin                      │  │
│  └───────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

---

## 3. 后端 API 详细设计

### 3.1 通用规范

```yaml
Base URL: https://perfscope.internal/api/v1
Content-Type: application/json
Authentication: Bearer {access_token}

# 通用响应格式
success:
  {
    "code": 200,
    "data": { ... },
    "message": "success"
  }

error:
  {
    "code": 400,
    "error": "INVALID_PARAM",
    "message": "参数错误: project_id 不能为空"
  }

# 通用分页参数
page: 页码 (默认 1)
size: 每页大小 (默认 20, 最大 100)

# 通用时间范围参数
range: 1h / 6h / 24h / 7d / 30d / custom
start: ISO 8601 (range=custom 时必填)
end: ISO 8601 (range=custom 时必填)
```

### 3.2 Dashboard API

#### GET /dashboard/overview

**请求参数**:
```json
{
  "project_id": "order-service",
  "range": "24h"
}
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "project_id": "order-service",
    "range": "24h",
    "summary": {
      "total_requests": 1523400,
      "slow_count": 23456,
      "slow_rate": 1.54,
      "avg_duration_ms": 156,
      "p95_duration_ms": 890,
      "p99_duration_ms": 3200
    },
    "trend_5min": [
      {
        "timestamp": "2026-05-17T08:00:00Z",
        "total_count": 1200,
        "slow_count": 18,
        "avg_ms": 145,
        "p95_ms": 820,
        "p99_ms": 3100
      }
    ],
    "top_slow_interfaces": [
      {
        "interface_path": "POST /api/order/create",
        "slow_count": 5234,
        "slow_rate": 8.5,
        "avg_ms": 1200,
        "p95_ms": 3500
      }
    ]
  }
}
```

#### GET /dashboard/top-interfaces

**请求参数**:
```json
{
  "project_id": "order-service",
  "metric": "duration",  // duration | count | slow_rate
  "limit": 10,
  "range": "24h"
}
```

### 3.3 Interface API

#### GET /interfaces

**请求参数**:
```json
{
  "project_id": "order-service",
  "search": "order",      // 接口路径模糊搜索
  "page": 1,
  "size": 20,
  "sort": "slow_rate",    // duration | count | slow_rate
  "order": "desc"
}
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "total": 156,
    "page": 1,
    "size": 20,
    "list": [
      {
        "interface_path": "POST /api/order/create",
        "http_method": "POST",
        "total_count": 45000,
        "slow_count": 5234,
        "slow_rate": 11.63,
        "avg_ms": 1200,
        "p95_ms": 3500,
        "p99_ms": 6200,
        "threshold_ms": 1000,
        "trend": "up"   // up | down | stable
      }
    ]
  }
}
```

#### GET /interfaces/{path_encoded}/stats

**请求参数**:
```json
{
  "range": "7d",
  "granularity": "hour"  // hour | day
}
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "interface_path": "POST /api/order/create",
    "range": "7d",
    "granularity": "hour",
    "stats": [
      {
        "time": "2026-05-17T08:00:00Z",
        "total_count": 1200,
        "slow_count": 150,
        "avg_ms": 1100,
        "p95_ms": 3200,
        "p99_ms": 5800
      }
    ],
    "summary": {
      "total_count": 201600,
      "slow_count": 25200,
      "slow_rate": 12.5,
      "avg_ms": 1150,
      "p95_ms": 3400,
      "p99_ms": 6000
    }
  }
}
```

#### GET /interfaces/{path_encoded}/traces

**请求参数**:
```json
{
  "start": "2026-05-17T00:00:00Z",
  "end": "2026-05-17T23:59:59Z",
  "status_code": 500,       // 可选筛选
  "min_duration_ms": 3000,  // 可选筛选
  "page": 1,
  "size": 20,
  "sort": "duration_desc"   // duration_desc | duration_asc | time_desc
}
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "total": 5234,
    "page": 1,
    "size": 20,
    "list": [
      {
        "trace_id": "abc123def456",
        "duration_ms": 5230,
        "threshold_ms": 1000,
        "status_code": 200,
        "timestamp": "2026-05-17T14:32:00Z",
        "client_ip": "10.0.1.15",
        "has_stacktrace": true
      }
    ]
  }
}
```

### 3.4 Trace Detail API

#### GET /traces/{trace_id}

**响应**:
```json
{
  "code": 200,
  "data": {
    "trace_id": "abc123def456",
    "project_id": "order-service",
    "interface_path": "POST /api/order/create",
    "http_method": "POST",
    "status_code": 200,
    "duration_ms": 5230,
    "threshold_ms": 1000,
    "timestamp": "2026-05-17T14:32:00Z",
    "request_params": "{\"userId\": \"u_xxx\", ...}",
    "response_size": 2048,
    "client_ip": "10.0.1.15",
    "agent_version": "1.2.3",
    "stack_trace": "java.lang...",
    "timeline": [
      {
        "phase": "servlet",
        "start_ms": 0,
        "duration_ms": 2
      },
      {
        "phase": "controller",
        "start_ms": 2,
        "duration_ms": 50
      },
      {
        "phase": "service",
        "start_ms": 52,
        "duration_ms": 5120
      },
      {
        "phase": "db_query",
        "start_ms": 100,
        "duration_ms": 3000
      }
    ]
  }
}
```

### 3.5 LLM Analysis API

#### POST /analysis/async

**请求**:
```json
{
  "project_id": "order-service",
  "interface_path": "POST /api/order/create",
  "trace_id": "abc123def456"  // 可选
}
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "task_id": "task-uuid-123",
    "status": "queued",
    "estimated_seconds": 15,
    "queue_position": 3
  }
}
```

#### GET /analysis/result/{task_id}

**响应**:
```json
{
  "code": 200,
  "data": {
    "task_id": "task-uuid-123",
    "status": "completed",
    "created_at": "2026-05-17T14:32:00Z",
    "completed_at": "2026-05-17T14:32:18Z",
    "duration_ms": 18000,
    "model": "claude-sonnet-4-6",
    "tokens": {
      "input": 4200,
      "output": 1500
    },
    "result": {
      "bottlenecks": [...],
      "optimizations": [...],
      "quick_wins": [...],
      "confidence": "high",
      "needs_more_info": []
    },
    "cached": false
  }
}
```

#### POST /analysis/feedback

**请求**:
```json
{
  "task_id": "task-uuid-123",
  "helpful": true,
  "comment": "N+1 查询的优化建议很准确"
}
```

### 3.6 Config API

#### GET /config/thresholds

**请求参数**:
```json
{ "project_id": "order-service" }
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "project_id": "order-service",
    "default_threshold_ms": 1000,
    "interfaces": [
      {
        "id": 1,
        "path": "POST /api/order/create",
        "threshold_ms": 1000,
        "severity": "WARNING",
        "enabled": true
      },
      {
        "id": 2,
        "path": "/api/export/**",
        "threshold_ms": 5000,
        "severity": "WARNING",
        "enabled": true
      }
    ]
  }
}
```

#### PUT /config/thresholds/{id}

**请求**:
```json
{
  "threshold_ms": 2000,
  "severity": "CRITICAL"
}
```

### 3.7 Export API

#### POST /export/interfaces

**请求**:
```json
{
  "project_id": "order-service",
  "range": "7d",
  "format": "xlsx",
  "interfaces": ["POST /api/order/create", "GET /api/order/list"]
}
```

**响应**:
```json
{
  "code": 200,
  "data": {
    "task_id": "export-uuid-456",
    "status": "queued"
  }
}
```

#### GET /export/status/{task_id}

**响应**:
```json
{
  "code": 200,
  "data": {
    "task_id": "export-uuid-456",
    "status": "completed",
    "progress": 100,
    "download_url": "https://perfscope.internal/api/v1/export/download/export-uuid-456",
    "expires_at": "2026-05-18T14:32:00Z"
  }
}
```

### 3.8 错误码定义

| 错误码 | HTTP 状态 | 说明 |
|--------|----------|------|
| SUCCESS | 200 | 成功 |
| INVALID_PARAM | 400 | 参数错误 |
| UNAUTHORIZED | 401 | 未认证或 Token 过期 |
| FORBIDDEN | 403 | 无权限 |
| NOT_FOUND | 404 | 资源不存在 |
| RATE_LIMITED | 429 | 请求过于频繁 |
| INTERNAL_ERROR | 500 | 内部错误 |
| SERVICE_UNAVAILABLE | 503 | 服务暂不可用 |

---

## 4. 前端看板设计

### 4.1 页面路由

```typescript
// router/index.ts
const routes = [
  { path: '/', name: 'Overview', component: OverviewView },
  { path: '/interfaces', name: 'Interfaces', component: InterfaceListView },
  { path: '/interfaces/:path/traces', name: 'Traces', component: TraceListView },
  { path: '/traces/:traceId', name: 'TraceDetail', component: TraceDetailView },
  { path: '/config', name: 'Config', component: ConfigView, meta: { requiresAdmin: false } },
  { path: '/alerts', name: 'Alerts', component: AlertListView },
  { path: '/analysis/:taskId', name: 'AnalysisResult', component: AnalysisResultView }
];
```

### 4.2 总览仪表盘 (/overview)

```
┌─────────────────────────────────────────────────────────────┐
│  Perfscope 性能监控平台     [项目选择 ▼]  [时间范围 ▼]        │
├─────────────────────────────────────────────────────────────┤
│  ┌──────────┐ ┌──────────┐ ┌──────────┐ ┌──────────┐       │
│  │ 总请求量  │ │ 慢请求数  │ │ 超标率   │ │ P95 耗时  │       │
│  │ 1.52M   │ │ 23.4K   │ │ 1.54%   │ │ 890ms   │       │
│  │ ↑ 12%   │ │ ↑ 5%    │ │ ↓ 0.3%  │ │ ↑ 50ms  │       │
│  └──────────┘ └──────────┘ └──────────┘ └──────────┘       │
│                                                              │
│  ┌────────────────────────┐  ┌────────────────────────┐    │
│  │  请求趋势 (折线图)      │  │  TOP 10 慢接口 (柱状图) │    │
│  │  - 请求量               │  │                         │    │
│  │  - 慢请求率             │  │                         │    │
│  │  - P95 耗时             │  │                         │    │
│  └────────────────────────┘  └────────────────────────┘    │
│                                                              │
│  ┌────────────────────────┐  ┌────────────────────────┐    │
│  │  超标率分布 (环形图)    │  │  项目健康度 (表格)      │    │
│  │                         │  │  项目 | 状态 | 慢请求率  │    │
│  └────────────────────────┘  └────────────────────────┘    │
└─────────────────────────────────────────────────────────────┘
```

### 4.3 接口分析页 (/interfaces)

```
┌─────────────────────────────────────────────────────────────┐
│  [搜索接口... 🔍]  [按慢请求率排序 ▼]  [导出 Excel 📥]       │
├─────────────────────────────────────────────────────────────┤
│  接口路径          │ 请求量 │ 平均耗时 │ P95   │ P99   │ 超标率 │
│  ─────────────────────────────────────────────────────────  │
│  POST /api/order/create │ 45K │ 1200ms │ 3500ms│ 6200ms│ 11.6% │ [分析]│
│  GET  /api/order/list   │ 120K│  80ms  │  200ms│  500ms│ 0.2%  │ [分析]│
│  POST /api/pay/callback │ 30K │ 2500ms │ 5000ms│ 8000ms│ 15.3% │ [分析]│
├─────────────────────────────────────────────────────────────┤
│  分页: [<] 1 2 3 ... 8 [>]          共 156 个接口           │
└─────────────────────────────────────────────────────────────┘
```

### 4.4 调用链详情页 (/traces/:traceId)

```
┌─────────────────────────────────────────────────────────────┐
│  Trace: abc123def456                                        │
│  POST /api/order/create  |  5230ms  |  200 OK               │
├─────────────────────────────────────────────────────────────┤
│  时间线瀑布图:                                               │
│  ├─ [servlet]     0ms ─────── 2ms                           │
│  ├─ [controller]  2ms ─────── 52ms                          │
│  ├─ [service]     52ms ────── 5172ms  ████████████████████  │
│  │  ├─ [db_query] 100ms ───── 3100ms  ██████████████        │
│  │  ├─ [redis]    3102ms ──── 3105ms                        │
│  │  └─ [http_call] 3200ms ─── 5000ms  ████████              │
│  └─ [response]    5172ms ──── 5230ms                        │
├─────────────────────────────────────────────────────────────┤
│  请求参数 (已脱敏)                                           │
│  { "userId": "u_xxx", "items": [...] }                       │
├─────────────────────────────────────────────────────────────┤
│  堆栈信息                                                    │
│  com.example.OrderService.create(OrderService.java:42)      │
│  com.example.InventoryService.check(InventoryService.java:88)│
├─────────────────────────────────────────────────────────────┤
│  [🔍 AI 分析]  [📋 复制 Trace ID]  [🔗 分享]                 │
└─────────────────────────────────────────────────────────────┘
```

---

## 5. 数据查询与聚合

### 5.1 查询路由策略

```java
@Service
public class QueryRouterService {
    
    public InterfaceStats queryInterfaceStats(String projectId, String path, 
                                               String range, String granularity) {
        TimeRange tr = TimeRange.parse(range);
        
        if (tr.getHours() <= 24) {
            // 实时数据: MySQL 分钟级聚合
            return mysqlStatsRepository.queryMinuteStats(projectId, path, tr);
        } else if (tr.getDays() <= 30) {
            // 短期趋势: MySQL 小时级聚合
            return mysqlStatsRepository.queryHourlyStats(projectId, path, tr);
        } else {
            // 长期趋势: ClickHouse 小时/天级聚合
            return clickHouseRepository.queryTrend(projectId, path, tr, granularity);
        }
    }
}
```

### 5.2 缓存策略

```java
// 看板总览缓存 (1 分钟)
@Cacheable(value = "dashboard:overview", key = "#projectId + ':' + #range")
public DashboardOverview getOverview(String projectId, String range) {
    // 查询并组装...
}

// 接口列表缓存 (5 分钟)
@Cacheable(value = "interface:list", key = "#projectId + ':' + #search + ':' + #page")
public PageResult<InterfaceSummary> listInterfaces(String projectId, String search, int page) {
    // 查询...
}

// Trace 详情不缓存 (实时性要求高)
public TraceDetail getTraceDetail(String traceId) {
    return esRepository.findByTraceId(traceId);
}
```

---

## 6. 导出功能

### 6.1 异步导出架构

```
用户请求导出
  │
  ├─ 创建 ExportTask (MySQL)
  ├─ 发送任务到 Redis 队列
  ├─ 返回 task_id
  │
  └─ ExportWorker (独立线程池)
       │
       ├─ 从 Redis 取任务
       ├─ 分批查询数据
       ├─ 写入 Excel/CSV
       ├─ 上传到临时存储 (S3 / 本地)
       ├─ 更新任务状态为 completed
       └─ 发送通知 (可选)

用户轮询 /export/status/{task_id}
  │
  ├─ status=completed → 返回 download_url
  └─ status=failed    → 返回错误信息
```

### 6.2 导出限制

| 限制项 | 值 | 说明 |
|--------|-----|------|
| 最大时间范围 | 30 天 | 防止超大导出 |
| 最大并发 | 2 / 用户 | 防止资源占用 |
| 文件有效期 | 24h | 过期自动清理 |
| 最大文件大小 | 100MB | 超限分片导出 |
| 单次最大接口数 | 50 | 防止列过多 |

---

## 7. 配置说明

### 7.1 Spring Boot 应用配置

```yaml
server:
  port: 8080
  servlet:
    context-path: /api/v1

spring:
  application:
    name: perfscope-api
  
  jackson:
    date-format: yyyy-MM-dd'T'HH:mm:ss.SSS'Z'
    time-zone: UTC
    serialization:
      write-dates-as-timestamps: false

# JWT 配置
jwt:
  secret: ${JWT_SECRET}
  access-token-expiration: 7200    # 2h
  refresh-token-expiration: 604800  # 7d

# 限流配置
rate-limit:
  dashboard:
    qpm: 100
    burst: 20
  trace:
    qpm: 60
    burst: 10
  export:
    concurrent: 2
    qpm: 10

# 导出配置
export:
  max-range-days: 30
  max-file-size-mb: 100
  expire-hours: 24
  storage-path: /data/perfscope/exports

# CORS
cors:
  allowed-origins: "https://perfscope.internal"
  allowed-methods: "GET,POST,PUT,DELETE,OPTIONS"
  allowed-headers: "*"
  max-age: 3600
```

### 7.2 前端构建配置

```javascript
// vite.config.ts
export default defineConfig({
  base: '/',
  build: {
    target: 'es2020',
    outDir: 'dist',
    assetsDir: 'assets',
    rollupOptions: {
      output: {
        manualChunks: {
          'echarts': ['echarts'],
          'ant-design': ['ant-design-vue'],
          'vendor': ['vue', 'vue-router', 'pinia', 'axios']
        }
      }
    }
  },
  server: {
    proxy: {
      '/api': {
        target: 'http://localhost:8080',
        changeOrigin: true
      }
    }
  }
});
```

---

## 8. 实现要点

### 8.1 性能优化

| 优化点 | 方案 |
|--------|------|
| 大数据量列表 | 虚拟滚动 + 分页，避免一次性渲染 |
| 图表渲染 | ECharts `large` 模式，数据 > 1000 时启用采样 |
| API 响应 | 分页 + 字段筛选，只返回前端需要的数据 |
| 静态资源 | Nginx 缓存 + CDN (生产环境) |
| 首屏加载 | Vite 懒加载 + 骨架屏 |
| 重复请求 | Axios 请求去重 + 页面切换取消未完成的请求 |

### 8.2 安全前端

```typescript
// 敏感数据脱敏展示
function maskPhone(phone: string): string {
  return phone.replace(/(\d{3})\d{4}(\d{4})/, '$1****$2');
}

function maskIdCard(idCard: string): string {
  return idCard.replace(/(\d{4})\d{10}(\d{4})/, '$1**********$2');
}

// 路由守卫
router.beforeEach((to, from, next) => {
  const authStore = useAuthStore();
  
  if (to.meta.requiresAuth && !authStore.isAuthenticated) {
    next('/login');
  } else if (to.meta.requiresAdmin && !authStore.isAdmin) {
    next('/403');
  } else {
    next();
  }
});
```

---

## 9. 验收标准

### 9.1 功能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| API-001 | 总览仪表盘 | 正确显示请求量、慢请求率、P95、趋势图 |
| API-002 | 接口列表 | 支持搜索、排序、分页，数据准确 |
| API-003 | 接口详情 | 显示 7 天趋势图，粒度切换正常 |
| API-004 | 调用链列表 | 支持按状态码、耗时筛选，分页正常 |
| API-005 | Trace 详情 | 显示时间线瀑布图、堆栈、参数 |
| API-006 | AI 分析 | 异步任务创建、状态轮询、结果展示 |
| API-007 | 阈值配置 | 修改后 Agent 秒级生效 |
| API-008 | 数据导出 | Excel 格式正确，数据完整 |
| API-009 | 权限控制 | 不同角色看到不同页面和数据 |
| API-010 | Token 刷新 | access_token 过期前自动刷新 |

### 9.2 性能验收

| 编号 | 测试项 | 验收标准 |
|------|--------|---------|
| PERF-A01 | 首页加载 | < 2s (首次加载), < 500ms (缓存后) |
| PERF-A02 | 接口列表 | 20 条数据 < 500ms |
| PERF-A03 | 趋势查询 | 7 天小时级 < 1s, 30 天 < 2s |
| PERF-A04 | Trace 搜索 | trace_id 精确查询 < 100ms |
| PERF-A05 | 并发访问 | 200 并发下，P99 < 3s |
| PERF-A06 | 前端渲染 | 1000 条列表虚拟滚动无卡顿 |

---

## 10. 附录

### 10.1 与总方案对照表

| 本文档章节 | 总方案章节 | 说明 |
|-----------|-----------|------|
| 3.2 Dashboard API | 3.4.1 | 补充完整请求/响应示例 |
| 3.3 Interface API | 3.4.1 | 补充筛选、排序参数 |
| 3.5 LLM Analysis API | 3.4.1 | 增加 feedback 接口 |
| 3.7 Export API | 3.4.1 | 细化异步导出流程 |
| 4.x 前端设计 | 3.4.2 | 补充页面布局示意 |
| 5.1 查询路由 | — | 新增 |
| 6.x 导出功能 | — | 新增异步导出架构 |

### 10.2 相关文档

- [03 — 数据存储层细化方案](03-data-storage-layer.md)
- [05 — 告警引擎细化方案](05-alert-engine.md)
- [06 — LLM 分析引擎细化方案](06-llm-analysis-engine.md)
- [07 — 安全与权限体系细化方案](07-security-and-compliance.md)
