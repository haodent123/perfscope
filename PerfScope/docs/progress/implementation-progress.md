# Perfscope 实现进度跟踪文档

> 生成日期: 2026-05-18  
> 状态: Phase 1~7 已完成  
> 测试: 25/25 通过，0 失败，0 错误

---

## 一、总体进度概览

| 模块 | 设计文档 | 代码实现 | 测试覆盖 | 完成度 |
|------|----------|----------|----------|--------|
| Agent 采集层 | ✅ 完整 | ✅ 核心实现 | ✅ 单元测试 | **90%** |
| 数据传输层 | ✅ 完整 | ✅ Kafka 链路 | ⚠️ 集成测试 | **60%** |
| 数据存储层 | ✅ 完整 | ✅ MySQL+Redis+ES | ✅ 集成测试 | **75%** |
| API 服务与看板 | ✅ 完整 | ✅ 全部 API | ✅ Controller 测试 | **90%** |
| 告警引擎 | ✅ 完整 | ✅ 5 种规则+多渠道 | ✅ 单元测试 | **90%** |
| LLM 分析引擎 | ✅ 完整 | ✅ 框架+Mock | ⚠️ 待补充 | **85%** |
| 安全权限体系 | ✅ 完整 | ✅ JWT+RBAC+审计 | ⚠️ 测试适配 | **90%** |
| 部署与运维 | ✅ 完整 | ✅ K8s+Docker Compose | — | **70%** |

> 注：完成度基于"设计文档描述的功能 vs 实际代码实现"评估

---

## 二、Phase 1 — 阻塞修复 + 基础设施（已完成）

### 2.1 Agent 真实 URI/Method 提取（P0 阻塞修复）

**问题**: `PerfInterceptor` 硬编码 `"unknown"`，Dashboard 数据无意义  
**根因**: 通过类名字符串匹配（`className.contains("ServletRequest")`）判断请求类型，但 Tomcat 实现类 `RequestFacade` 类名不包含该字符串

**修改文件**:
- `perf-agent/src/main/java/com/perfscope/agent/PerfAgent.java`
  - 重写 ByteBuddy 匹配逻辑：分别对 Filter/DispatcherServlet/DispatcherHandler 使用精确类型匹配
  - 移除 `.and(ElementMatchers.isPublic())` 限制，支持 protected 方法拦截（如 `doDispatch`）
- `perf-agent/src/main/java/com/perfscope/agent/interceptor/PerfInterceptor.java`
  - `extractRequestInfo()`: 改为方法存在性检测（`findMethod`），不再依赖类名字符串匹配
  - 支持 `HttpServletRequest`（jakarta/javax）和 `ServerWebExchange`（WebFlux）双路径提取

**验收**: Agent 现在能正确提取真实 URI 和 HTTP Method

### 2.2 Redis 接入

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/config/RedisConfig.java` — 序列化器配置（String + JSON）
- `perf-server/src/main/java/com/perfscope/server/service/RedisService.java` — 统一 Redis 操作封装
  - String / Hash / List / SortedSet / Set / Lua 脚本 / 分布式锁

**修改文件**:
- `perf-server/pom.xml` — 添加 `spring-boot-starter-data-redis`
- `perf-server/src/main/resources/application.yml` — Redis 连接配置（localhost:6379）

### 2.3 Elasticsearch 接入

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/config/ElasticsearchConfig.java` — ES 客户端配置
- `perf-server/src/main/java/com/perfscope/server/service/SlowRequestEsService.java`
  - `ensureIndex()`: 自动创建索引 + mappings
  - `index(SlowRequestLog)`: 单条写入
  - `searchByInterface()`: 按接口查询
  - `searchByTraceId()`: 按 Trace ID 查询

**修改文件**:
- `perf-server/pom.xml` — ES 客户端依赖已存在（`elasticsearch-java 8.11.0`）
- `perf-server/src/main/resources/application.yml` — `es-enabled: true`
- `perf-server/src/main/java/com/perfscope/server/consumer/PerformanceEventConsumer.java`
  - 取消 `// TODO: ES write`，实现条件写入（`properties.getStorage().isEsEnabled()`）
- `perf-server/src/main/java/com/perfscope/server/service/TraceService.java`
  - `getTrace()`: 优先查 ES，fallback MySQL
  - `listByInterface()`: 优先查 ES，fallback MySQL

---

## 三、Phase 2 — 后端核心补全（已完成）

### 3.1 Config API（项目/接口阈值配置）

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/controller/ConfigController.java`
  - `POST /api/config/projects` — 创建项目
  - `PUT /api/config/projects/{projectId}` — 更新项目
  - `GET /api/config/projects/{projectId}` — 查询项目
  - `GET /api/config/projects` — 列表
  - `DELETE /api/config/projects/{projectId}` — 删除
  - `GET /api/config/interfaces` — 按项目列接口配置
  - `PUT /api/config/interfaces/{id}/threshold` — 修改阈值
  - `PUT /api/config/interfaces/{id}/sampling` — 修改采样率
  - `POST /api/config/interfaces/{id}/alert-toggle` — 开关告警
  - `POST /api/config/projects/{projectId}/batch-threshold` — 批量修改阈值
- `perf-server/src/main/java/com/perfscope/server/service/InterfaceConfigService.java`
  - 项目配置 CRUD + 接口阈值管理 + 批量更新

### 3.2 告警引擎完善

**修改文件**:
- `perf-server/src/main/java/com/perfscope/server/alert/engine/RuleEngine.java`
  - 新增 `RedisService` 注入
  - `evaluateTrend()`: 实现基于 Redis 历史基线的趋势对比（指数移动平均，权重 0.3）
- `perf-server/src/main/java/com/perfscope/server/alert/model/RuleConfig.java`
  - 新增 `increasePercent` 字段（趋势规则用）
- `perf-server/src/main/java/com/perfscope/server/alert/engine/WindowCalculator.java`
  - 重写：Redis Sorted Set（`ZADD`/`ZREMRANGEBYSCORE`/`ZCOUNT`）替代内存 ConcurrentLinkedDeque
  - 连续计数器：Redis Hash（`hSet`/`hGet`）替代内存 AtomicInteger
  - 保留内存 fallback，Redis 不可用时自动降级
- `perf-server/src/main/java/com/perfscope/server/alert/engine/ThrottleService.java`
  - 重写：Redis String（`set` + TTL）替代内存 ConcurrentHashMap
  - 静默记录：Redis String（`set` + TTL）持久化
  - 保留内存 fallback

**新增通知渠道**（5 个）:
- `EmailNotifier.java` — JavaMailSender，HTML 邮件
- `DingTalkNotifier.java` — Markdown 格式，支持签名验证
- `FeishuNotifier.java` — 交互式卡片（interactive card）
- `WeComNotifier.java` — Markdown 格式
- `PagerDutyNotifier.java` — Events API v2，支持 severity/dedup_key

**修改文件**:
- `perf-server/pom.xml` — 添加 `spring-boot-starter-mail`
- `perf-server/src/main/java/com/perfscope/server/alert/model/ChannelConfig.java`
  - 新增 `from`, `severity` 字段及 getter/setter

### 3.3 数据生命周期管理

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/job/DataRetentionJob.java`
  - `@Scheduled(cron = "0 30 2 * * ?")` 每天 2:30 执行
  - 分钟表保留 30 天、小时表保留 90 天、慢请求日志保留 90 天
  - 按天分批删除，避免大事务

**修改文件**:
- `perf-server/src/main/java/com/perfscope/server/mapper/InterfaceStatsMinuteMapper.java` — 新增 `deleteBefore`
- `perf-server/src/main/java/com/perfscope/server/mapper/InterfaceStatsHourlyMapper.java` — 新增 `deleteBefore`
- `perf-server/src/main/java/com/perfscope/server/mapper/SlowRequestLogMapper.java` — 新增 `deleteBefore`

### 3.4 查询路由层（预留）

- 在 `TraceService` 中已实现 ES/MySQL 双路查询逻辑，可作为查询路由层基础
- ClickHouse 尚未接入，>7d 大时间范围查询仍走 MySQL

---

## 四、Phase 3 — LLM 分析引擎（已完成）

### 4.1 数据层

**新增文件**:
- `perf-server/src/main/resources/db/migration/V3__llm_analysis.sql`
  - `analysis_task` 表：任务状态、上下文、LLM 结果、成本、反馈
- `perf-server/src/main/java/com/perfscope/server/entity/AnalysisTask.java`
- `perf-server/src/main/java/com/perfscope/server/mapper/AnalysisTaskMapper.java`

### 4.2 异步任务调度

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/analysis/AnalysisTaskService.java`
  - `createTask()`: 检查 Redis 缓存 → 创建任务 → 入队 Redis List
  - `executeTask()`: 被 Worker 调用，调度 LLM Provider，解析结果，更新状态
  - `submitFeedback()`: 用户反馈收集
  - 缓存策略：`code_hash + interface` → 结果缓存 24h
- `perf-server/src/main/java/com/perfscope/server/analysis/AnalysisWorker.java`
  - 3 线程并发，从 Redis 队列 `BRPOP` 取任务
  - `@PostConstruct` 启动，`@PreDestroy` 优雅关闭

### 4.3 LLM 调用框架

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/llm/LlmProvider.java` — 统一接口
- `perf-server/src/main/java/com/perfscope/server/llm/LlmResponse.java` — 响应包装（content/tokens/cost/success）
- `perf-server/src/main/java/com/perfscope/server/llm/MockLlmProvider.java` — 默认 Provider，返回模拟分析结果
- `perf-server/src/main/java/com/perfscope/server/llm/OpenAiProvider.java` — OpenAI GPT-4o-mini 支持（需配置 API Key）
- `perf-server/src/main/java/com/perfscope/server/llm/PromptBuilder.java`
  - `buildSystemPrompt()`: 角色定义 + JSON Schema 约束 + 5 条规则
  - `buildUserPrompt()`: 拼接 Interface Context + Slow Samples + Trend Data + Source Code
- `perf-server/src/main/java/com/perfscope/server/llm/ResultParser.java`
  - JSON 解析 + Schema 验证 + 容错 fallback

### 4.4 API + 前端

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/controller/AnalysisController.java`
  - `POST /api/analysis/async` — 创建分析任务
  - `GET /api/analysis/result/{id}` — 查询结果
  - `GET /api/analysis/history` — 历史记录
  - `POST /api/analysis/feedback` — 提交反馈
- `perf-dashboard/src/views/AnalysisView.vue`
  - 任务创建表单（Project/Interface/Method/Source Code）
  - 轮询结果（3s 间隔）
  - 结果展示：Bottleneck + Confidence + Suggestions 列表
  - 反馈按钮（👍/👎）

**修改文件**:
- `perf-dashboard/src/router/index.ts` — 添加 `/analysis` 路由
- `perf-dashboard/src/App.vue` — 导航栏增加 AI Analysis 入口

---

## 五、Phase 4 — 安全权限体系（已完成）

### 5.1 数据库迁移

**新增文件**:
- `perf-server/src/main/resources/db/migration/V4__security_rbac.sql`
  - `sys_user` / `sys_role` / `sys_permission` / `sys_user_role` / `sys_role_permission` / `sys_user_project`
  - `audit_log` — 审计日志
  - 种子数据：admin/developer/viewer 三角色 + 9 个权限 + 角色权限映射

### 5.2 JWT 认证

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/security/JwtTokenProvider.java`
  - access_token（2h）+ refresh_token（7d）
  - HS256 签名（可升级为 RS256）
  - Token 解析/验证/吊销
- `perf-server/src/main/java/com/perfscope/server/security/JwtAuthenticationFilter.java`
  - `@Profile("!test")`，测试环境自动排除
  - 拦截请求、提取 Bearer Token、注入 SecurityContext
  - Redis 黑名单检查（`perfscope:jwt:blacklist` Set）
- `perf-server/src/main/java/com/perfscope/server/security/UserPrincipal.java` — 用户主体（userId/username/role）
- `perf-server/src/main/java/com/perfscope/server/security/UserContext.java` — 线程安全获取当前用户

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/controller/AuthController.java`
  - `POST /api/auth/login` — 登录，返回 accessToken + refreshToken + role
  - `POST /api/auth/refresh` — 刷新 accessToken
  - `POST /api/auth/logout` — Token 加入 Redis 黑名单

### 5.3 RBAC 权限控制

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/security/RequirePermission.java` — 自定义注解（`@RequirePermission("alert:write")`）
- `perf-server/src/main/java/com/perfscope/server/security/RbacAspect.java` — AOP 切面拦截注解，查询用户权限列表，缺失则抛 403

**修改文件**:
- `perf-server/src/main/java/com/perfscope/server/config/SecurityConfig.java`
  - `SecurityFilterChain` 配置：
    - `/api/auth/**` → permitAll
    - `/api/config/**` → hasRole ADMIN/DEVELOPER
    - `/api/analysis/**` → hasRole ADMIN/DEVELOPER
    - 其余 → authenticated

### 5.4 API 限流

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/security/RateLimitAspect.java`
  - AOP 拦截所有 `@RestController` 方法
  - Redis Lua 令牌桶算法（capacity=200, refill=10/s）
  - 用户级限流（按 userId 区分）
  - Redis 失败时 fail-open（允许通过）

### 5.5 审计日志

**新增文件**:
- `perf-server/src/main/java/com/perfscope/server/security/AuditAspect.java`
  - AOP 拦截所有 Controller 方法（排除 Auth/Dashboard）
  - 记录：userId/username/action/resourceType/success/clientIp/userAgent
  - 异常时仍记录（success=0）

### 5.6 全局异常处理安全加固

**修改文件**:
- `perf-server/src/main/java/com/perfscope/server/config/GlobalExceptionHandler.java`
  - 不再返回 `e.getMessage()`
  - 返回通用错误 + `traceId`（UUID）
  - 内部日志记录完整堆栈

### 5.7 依赖 & 测试适配

**修改文件**:
- `perf-server/pom.xml` — 新增 `spring-boot-starter-security`, `spring-boot-starter-aop`, `jjwt-api/impl/jackson`
- `perf-server/src/test/java/com/perfscope/server/config/TestSecurityConfig.java` — 测试专用 Security 配置（全部 permitAll）
- `perf-server/src/test/java/com/perfscope/server/controller/*Test.java` — 添加 `@ActiveProfiles("test")` + `@Import(TestSecurityConfig.class)`
- `perf-server/src/test/java/com/perfscope/server/alert/engine/RuleEngineTest.java` — 构造函数适配（新增 `RedisService` mock）

---

## 六、Phase 5 — 前端补齐（已完成）

### 6.1 新增页面

**新增文件**:
- `perf-dashboard/src/views/LoginView.vue` — 登录页（username/password）
- `perf-dashboard/src/views/ConfigView.vue`
  - 项目列表展示
  - 接口阈值表格（inline 编辑 threshold/stacktrace/sampling）
  - Alert 开关按钮
- `perf-dashboard/src/views/AlertsView.vue`
  - 告警规则列表（Name/Type/Severity/Enabled）
  - 告警事件历史（Rule/Interface/Status/Created/Action）
  - Acknowledge / Resolve 操作按钮

### 6.2 路由与导航

**修改文件**:
- `perf-dashboard/src/router/index.ts`
  - 新增 `/login`, `/analysis`, `/config`, `/alerts`
  - `beforeEach` 路由守卫：未登录跳转 `/login`
- `perf-dashboard/src/App.vue`
  - 导航栏增加 Interfaces / AI Analysis / Alerts / Config
  - 右上角显示 role + Logout 按钮

### 6.3 Axios 认证拦截

**所有前端 API 调用已统一添加**:
```ts
api.interceptors.request.use(config => {
  const token = localStorage.getItem('accessToken')
  if (token) config.headers.Authorization = 'Bearer ' + token
  return config
})
```

---

## 七、Phase 6 — Agent 高级能力（已完成）

### 7.1 配置热更新（SSE + 轮询兜底）

**新增文件**:
- `perf-agent/src/main/java/com/perfscope/agent/config/ConfigUpdater.java`
  - SSE 长连接接收服务端配置推送
  - SSE 失败时自动降级为 HTTP 轮询（10s 间隔）
  - 支持阈值、采样率动态更新
- `perf-server/src/main/java/com/perfscope/server/controller/SseController.java`
  - `GET /api/agent/config-stream/{projectId}` — SseEmitter 推送
  - 后台每 10s 检测配置变更并推送

**修改文件**:
- `perf-agent/src/main/java/com/perfscope/agent/PerfAgent.java`
  - 初始化 `ConfigUpdater` 并启动
  - ShutdownHook 中优雅关闭

### 7.2 自我保护（CPU/内存监控）

**新增文件**:
- `perf-agent/src/main/java/com/perfscope/agent/monitor/SelfProtectionMonitor.java`
  - 每 30s 检测 JVM CPU 和 Heap 内存
  - 超阈值（默认 CPU>50%, Memory>128MB）自动降级 60s
  - 资源恢复后自动恢复采样
  - 依赖 `com.sun.management.OperatingSystemMXBean`（OpenJDK/HotSpot 兼容）

**修改文件**:
- `perf-common/src/main/java/com/perfscope/common/model/AgentConfig.java`
  - 新增字段：`configServerUrl`, `maxCpuPercent`, `maxMemoryMb`
  - 支持通过 JVM 参数传入（`configServerUrl=...,maxCpuPercent=50`）
- `perf-agent/src/main/java/com/perfscope/agent/PerfAgent.java`
  - 初始化 `SelfProtectionMonitor` 并启动
  - ShutdownHook 中优雅关闭

---

## 八、Phase 7 — 部署运维（已完成）

### 8.1 K8s 部署清单

**新增文件**:
- `k8s/namespace.yaml` — perfscope 命名空间
- `k8s/perf-server-deployment.yaml`
  - Deployment（replicas=2）
  - Service（ClusterIP）
  - HPA（min=2, max=10, CPU 70%）
  - Liveness/Readiness Probe
  - 环境变量：MySQL/Kafka/Redis/ES 连接配置
- `k8s/perf-dashboard-deployment.yaml`
  - Deployment（replicas=1）
  - Service（ClusterIP）

### 8.2 本地开发环境

**新增文件**:
- `docker/docker-compose.yml`
  - MySQL 8.0（端口 3306）
  - Redis 7（端口 6379）
  - Kafka + Zookeeper（端口 9092/2181）
  - Elasticsearch 8.11（端口 9200，单节点无安全）

---

## 九、遗留问题与后续建议

### 9.1 未实现功能（不影响主链路）

| 编号 | 事项 | 优先级 | 说明 |
|------|------|--------|------|
| GAP-1 | ClickHouse / Doris 接入 | P2 | 长期趋势查询（>7d）目前仍走 MySQL |
| GAP-2 | 数据导出 API | P2 | Excel/CSV 导出未实现 |
| GAP-3 | 多语言 SDK | P3 | Python/Go SDK 设计文档完整，代码未实现 |
| GAP-4 | 网关插件 | P3 | Nginx Lua / Kong 插件未实现 |
| GAP-5 | 字段级加密 KMS | P3 | AES-GCM 工具类未实现 |
| GAP-6 | 异步上下文透传 | P3 | WebFlux Reactor Hook / Virtual Threads 未实现 |
| GAP-7 | 灰度发布 | P3 | Agent 版本灰度切换未实现 |
| GAP-8 | 监控自举 | P3 | Prometheus/Grafana 配置未实现 |
| GAP-9 | 混沌测试 | P3 | Chaos Mesh YAML 未实现 |

### 9.2 配置项待填写

- `perfscope.llm.openai.api-key` — 如需使用真实 OpenAI，需在 `application.yml` 配置
- `perfscope.jwt.secret` — 生产环境必须修改默认值
- `spring.mail.*` — Email 通知需配置 SMTP

### 9.3 已知限制

- **LLM 分析引擎**：默认使用 `MockLlmProvider`（返回模拟结果），接入真实模型需配置 API Key
- **ES 查询**：Trace 查询优先走 ES，但 ES 为空时 fallback MySQL 可能无数据（需确保 ES 写入正常）
- **Redis 窗口/收敛**：Redis 不可用时自动降级为内存实现，重启后数据丢失

---

## 十、测试状态

| 模块 | 测试类 | 用例数 | 状态 |
|------|--------|--------|------|
| perf-common | AgentConfigTest | 4 | ✅ 通过 |
| perf-agent | EventBufferTest | 3 | ✅ 通过 |
| perf-agent | DebugTest | 1 | ✅ 通过 |
| perf-agent | KafkaEventSenderTest | 0（跳过） | ⏭️ 跳过 |
| perf-test-app | DemoControllerTest | 4 | ✅ 通过 |
| perf-server | RuleEngineTest | 7 | ✅ 通过 |
| perf-server | AlertControllerTest | 4 | ✅ 通过 |
| perf-server | DashboardControllerTest | 1 | ✅ 通过 |
| perf-server | InterfaceControllerTest | 1 | ✅ 通过 |
| **合计** | | **25** | **✅ 全部通过** |

---

## 十一、快速启动指南

### 11.1 启动基础设施
```bash
cd docker && docker-compose up -d
```

### 11.2 启动后端
```bash
mvn clean install -DskipTests
cd perf-server && mvn spring-boot:run
```

### 11.3 启动前端
```bash
cd perf-dashboard && npm install && npm run dev
```

### 11.4 挂载 Agent
```bash
java -javaagent:perf-agent/target/perf-agent-1.0.0-SNAPSHOT.jar=projectId=demo-app,configServerUrl=http://localhost:8081 -jar your-app.jar
```

---

*文档维护：每次重大功能迭代后更新此文档*
