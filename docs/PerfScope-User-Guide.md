# PerfScope 用户使用手册

> 版本: v1.0 | 日期: 2026-05-19
> 适用版本: PerfScope Phase 1~7 完整版

---

## 目录

1. [产品简介](#一产品简介)
2. [系统架构](#二系统架构)
3. [环境要求](#三环境要求)
4. [快速安装](#四快速安装)
5. [Agent 接入指南](#五agent-接入指南)
6. [Dashboard 使用指南](#六dashboard-使用指南)
7. [告警配置](#七告警配置)
8. [LLM 智能分析](#八llm-智能分析)
9. [生产环境安全配置](#九生产环境安全配置)
10. [常见问题排查](#十常见问题排查)

---

## 一、产品简介

PerfScope 是一个面向微服务架构的**性能监控平台**，通过 Java Agent 无侵入地采集应用性能数据，提供实时监控、智能告警、AI 分析等能力。

### 核心能力

| 能力 | 说明 |
|------|------|
| **无侵入采集** | Java Agent 自动插桩，无需修改业务代码 |
| **实时大盘** | 接口 QPS、P99、错误率实时刷新 |
| **调用链追踪** | 按 Trace ID 查询单次请求全链路 |
| **智能告警** | 5 种规则 + 6 种通知渠道 |
| **AI 分析** | 接入 GPT-4o 自动分析性能瓶颈 |
| **配置热更新** | 阈值、采样率动态调整，无需重启 |
| **自我保护** | Agent CPU/内存超标自动降级 |

---

## 二、系统架构

```
┌─────────────────────────────────────────────┐
│  Dashboard (Vue3 + ECharts)                  │
│  http://localhost:5173                       │
└──────────────────────┬──────────────────────┘
                       │ REST API
┌──────────────────────┴──────────────────────┐
│  API Service (Spring Boot)                   │
│  Port: 8081                                  │
└──────────────────────┬──────────────────────┘
                       │
    ┌──────────────────┼──────────────────┐
    │                  │                  │
┌───┴───┐      ┌──────┴──────┐    ┌──────┴──────┐
│ MySQL │      │    Redis    │    │ Elasticsearch│
│ 3306  │      │   6379      │    │    9200      │
└───────┘      └─────────────┘    └─────────────┘
                       │
               ┌───────┴───────┐
│              Kafka 9092       │
│         Zookeeper 2181        │
└───────────────────────────────┘
                       │
         ┌─────────────┴─────────────┐
         │     Java Agent (JVM)      │
         │  -javaagent:perf-agent.jar │
         └───────────────────────────┘
```

### 数据流

```
业务请求 → Java Agent 拦截 → Kafka → Server 消费
                                      ↓
                                ┌─────┴─────┐
                                ↓           ↓
                              MySQL       Elasticsearch
                              (聚合统计)    (明细检索)
                                ↓
                              Redis (缓存/队列)
                                ↓
                              Dashboard 展示
```

---

## 三、环境要求

### 3.1 开发环境

| 组件 | 版本 | 用途 |
|------|------|------|
| JDK | 17+ | 后端 + Agent 编译运行 |
| Maven | 3.8+ | 项目构建 |
| Node.js | 18+ | 前端构建 |
| Docker | 20+ | 基础设施 |
| Docker Compose | 2+ | 一键启动依赖 |

### 3.2 端口占用

| 端口 | 服务 | 说明 |
|------|------|------|
| 3306 | MySQL | 数据存储 |
| 6379 | Redis | 缓存 + 队列 |
| 9092 | Kafka | 消息队列 |
| 9200 | Elasticsearch | 日志检索 |
| 8081 | PerfScope Server | API 服务 |
| 5173 | PerfScope Dashboard | 前端（开发模式）|

> 确保以上端口未被占用，或修改对应配置文件。

---

## 四、快速安装

### 4.1 克隆项目

```bash
git clone https://gitee.com/haodent/perfscope.git
cd perfscope
```

### 4.2 启动基础设施

```bash
cd docker
docker-compose up -d
```

等待约 30 秒，验证服务状态：

```bash
docker ps
# 应看到 mysql、redis、kafka、zookeeper、elasticsearch 5 个容器
```

### 4.3 编译项目

```bash
# 在项目根目录
mvn clean install -DskipTests
```

首次编译约需 3~5 分钟（下载依赖）。

### 4.4 启动后端

```bash
cd perf-server

# 方式一：命令行指定密码（推荐本地开发）
export DATABASE_PASSWORD=haodent
mvn spring-boot:run

# 方式二：修改 application.yml（不推荐提交到仓库）
```

启动成功后，日志应显示：

```
Started PerfServerApplication in x.x seconds
Flyway: Successfully applied X migrations
```

> 后端地址: `http://localhost:8081`

### 4.5 启动前端

```bash
cd perf-dashboard
npm install
npm run dev
```

> 前端地址: `http://localhost:5173`

### 4.6 验证安装

1. 打开浏览器访问 `http://localhost:5173`
2. 使用默认账号登录：
   - **管理员**: `admin` / `admin123`
   - **开发者**: `developer` / `dev123`
   - **只读**: `viewer` / `view123`
3. 登录后应看到概览页面

---

## 五、Agent 接入指南

Agent 是 PerfScope 的数据采集端，以 Java Agent 形式挂载到目标 JVM。

### 5.1 获取 Agent JAR

编译后位于：

```
perf-agent/target/perf-agent-1.0.0-SNAPSHOT.jar
```

### 5.2 基础挂载命令

```bash
java -javaagent:/path/to/perf-agent-1.0.0-SNAPSHOT.jar=\
projectId=demo-app,\
configServerUrl=http://localhost:8081 \
-jar your-application.jar
```

### 5.3 完整参数说明

| 参数 | 必填 | 默认值 | 说明 |
|------|------|--------|------|
| `projectId` | ✅ | — | 项目唯一标识，Dashboard 中按此分组展示 |
| `configServerUrl` | ✅ | — | 后端服务地址，Agent 拉取配置和上报数据 |
| `maxCpuPercent` | ❌ | 50 | Agent 自我保护：CPU 使用率超过此值自动降级 |
| `maxMemoryMb` | ❌ | 128 | Agent 自我保护：Heap 内存超过此值自动降级 |

### 5.4 多参数组合示例

```bash
java -javaagent:/opt/perfscope/perf-agent-1.0.0-SNAPSHOT.jar=\
projectId=order-service,\
configServerUrl=http://192.168.1.100:8081,\
maxCpuPercent=60,\
maxMemoryMb=256 \
-Xms512m -Xmx2g \
-jar order-service.jar
```

### 5.5 验证 Agent 是否生效

1. 启动目标应用后，查看应用日志，应出现：
   ```
   [Perfscope] Agent attached to PID=xxxx
   [Perfscope] Config updater started, server=http://localhost:8081
   ```

2. 在 Dashboard 中进入对应 `projectId`，应能看到接口数据

3. 发送几个请求到目标应用，数据通常在 **10~30 秒** 后出现在 Dashboard

### 5.6 Agent 自我保护机制

| 场景 | 行为 | 恢复 |
|------|------|------|
| CPU > 阈值 | 停止采样，降低为 1% 采样率 | 连续 2 次检测正常后恢复 |
| 内存 > 阈值 | 同上 | 同上 |
| 连续 10 次拦截异常 | 自动降级 60 秒 | 60 秒后自动恢复 |
| Kafka 不可达 | 写入本地 Spill File | Kafka 恢复后重传 |

### 5.7 Spring Boot 应用接入示例

```bash
# 直接启动
java -javaagent:/opt/perfscope/perf-agent.jar=projectId=myservice,configServerUrl=http://localhost:8081 -jar app.jar

# 或写入启动脚本 start.sh
#!/bin/bash
AGENT="-javaagent:/opt/perfscope/perf-agent.jar=projectId=myservice,configServerUrl=http://localhost:8081"
java $AGENT -Xms1g -Xmx2g -jar app.jar
```

---

## 六、Dashboard 使用指南

### 6.1 页面总览

| 页面 | 路径 | 功能 | 权限要求 |
|------|------|------|----------|
| **概览** | `/overview` | 项目总览、核心指标趋势图 | 登录即可 |
| **接口列表** | `/interfaces` | 所有接口的性能指标排名 | 登录即可 |
| **Trace 查询** | `/traces` | 按 Trace ID 或接口名查调用链 | 登录即可 |
| **AI 分析** | `/analysis` | 提交代码让 LLM 分析瓶颈 | ADMIN / DEVELOPER |
| **告警管理** | `/alerts` | 规则配置、事件历史、处理操作 | ADMIN / DEVELOPER |
| **配置中心** | `/config` | 项目/接口阈值、采样率管理 | ADMIN / DEVELOPER |

### 6.2 概览页（Overview）

展示选中项目的核心指标：

- **QPS**: 每秒请求数（1 分钟滑动平均）
- **P99 延迟**: 99% 请求响应时间低于此值
- **错误率**: 5xx 异常占比
- **慢请求数**: 超过阈值接口的调用次数

**操作**：
- 顶部 Project 下拉框切换项目
- 时间范围选择器：最近 1h / 6h / 24h / 7d
- 点击具体指标卡片可下钻到接口列表

### 6.3 接口列表（Interfaces）

按接口维度展示性能数据：

| 字段 | 说明 |
|------|------|
| 接口路径 | HTTP Method + Path |
| QPS | 近 1 分钟请求量 |
| P95 / P99 | 分位延迟 |
| 错误率 | 异常比例（标红 > 1%）|
| 阈值 | 告警阈值（可 inline 编辑）|
| 采样率 | 慢请求采样百分比 |

**操作**：
- 点击 **Trace** 图标 → 查看该接口的慢请求列表
- 点击 **Analysis** 图标 → 进入 AI 分析页面
- inline 编辑阈值 / 采样率 → 实时生效（Agent 10 秒内热更新）

### 6.4 Trace 查询（Traces）

查询单次请求的详细信息：

- **按 Trace ID**: 精确查询
- **按接口**: 查看某接口最近 100 条慢请求
- **详情**: 请求耗时分解、入参、响应、异常堆栈

> 慢请求数据优先从 Elasticsearch 查询，ES 不可用时 fallback 到 MySQL。

### 6.5 配置中心（Config）

**项目配置**：
- 新建 / 编辑 / 删除项目
- 每个项目对应一个 `projectId`

**接口配置**：
- 告警阈值（ms）：超过此值的请求视为慢请求
- 采样率（%）：慢请求采样存储到 ES 的比例
- 告警开关：开启/关闭该接口的告警
- 批量修改：选中多个接口统一修改阈值

> 所有配置变更通过 SSE 推送到 Agent，**无需重启应用**。

---

## 七、告警配置

### 7.1 告警规则类型

| 规则类型 | 说明 | 适用场景 |
|----------|------|----------|
| **响应时间阈值** | 单次请求耗时超过设定值 | 接口突然变慢 |
| **错误率阈值** | 错误率超过设定百分比 | 服务异常 |
| **连续错误** | 连续 N 次请求失败 | 下游依赖故障 |
| **趋势突增** | 相比历史基线突增 X% | 发布新版本性能退化 |
| **QPS 阈值** | 流量超过/低于设定值 | 流量突增或服务不可用 |

### 7.2 创建告警规则

1. 进入 **告警管理** → **规则列表**
2. 点击 **新建规则**
3. 填写表单：
   - 规则名称、所属项目
   - 规则类型及阈值
   - 严重程度：CRITICAL / WARNING / INFO
   - 通知渠道：勾选要推送的渠道
   - 抑制时间（分钟）：同一规则触发后多久不再重复通知
   - 静默窗口：夜间免打扰时段

### 7.3 通知渠道配置

进入 **告警管理** → **渠道配置**：

| 渠道 | 配置项 | 说明 |
|------|--------|------|
| **钉钉** | Webhook URL、加签 Secret | 群机器人 |
| **飞书** | Webhook URL | 交互式卡片消息 |
| **企业微信** | Webhook URL | Markdown 格式 |
| **邮件** | SMTP 服务器、发件人 | 需配置 `spring.mail.*` |
| **PagerDuty** | Integration Key | 企业级告警 |
| **Webhook** | 自定义 URL | 推送 JSON 到任意地址 |

> ⚠️ **安全提示**：Webhook URL 会经过 SSRF 校验，禁止配置内网地址。

### 7.4 告警事件处理

告警触发后出现在 **事件历史**：

| 操作 | 说明 |
|------|------|
| **Acknowledge** | 确认收到，停止重复通知 |
| **Resolve** | 标记已解决 |
| **Mute** | 静默该规则 1 小时 |

---

## 八、LLM 智能分析

### 8.1 功能说明

将接口的慢请求样本 + 趋势数据 + 源码提交给 LLM，自动输出：

- 性能瓶颈定位
- 根因分析（Confidence 评分）
- 优化建议列表

### 8.2 使用步骤

1. 进入 **AI 分析** 页面
2. 选择 **Project**、**Interface**、**HTTP Method**
3. 粘贴该接口的 **源码**（支持 Java/Go/Python）
4. 点击 **开始分析**
5. 等待 10~60 秒，查看分析报告
6. 可对结果点赞 / 点踩，帮助改进模型

### 8.3 LLM Provider 切换

默认使用 **MockLlmProvider**（返回模拟分析结果），接入真实模型需配置：

```yaml
# perf-server/src/main/resources/application.yml
perfscope:
  llm:
    openai:
      api-key: sk-your-key-here
      model: gpt-4o-mini    # 可选: gpt-4o, gpt-4-turbo, gpt-3.5-turbo
      base-url: https://api.openai.com/v1   # 可替换为代理地址
```

或设置环境变量：

```bash
export PERFSCOPE_LLM_OPENAI_API_KEY=sk-your-key-here
```

> 成本参考：gpt-4o-mini 约 $0.15/百万 tokens，一次典型分析消耗 2~5K tokens。

---

## 九、生产环境安全配置

部署到生产前，**必须修改**以下配置：

### 9.1 数据库密码

```bash
# 环境变量方式（推荐）
export DATABASE_USERNAME=perfscope
export DATABASE_PASSWORD=<强密码>
```

### 9.2 JWT Secret

```bash
export PERFSCOPE_JWT_SECRET=<至少32字节的随机字符串>
# 示例: openssl rand -base64 32
```

### 9.3 CORS 来源

```bash
export PERFSCOPE_CORS_ORIGINS=https://perfscope.company.com
# 多域名用逗号分隔: https://a.com,https://b.com
```

### 9.4 关闭开发日志

```bash
export MYBATIS_LOG_IMPL=org.apache.ibatis.logging.nologging.NoLoggingImpl
```

### 9.5 配置检查清单

```bash
# 启动前确认
[ ] 数据库密码不是默认值
[ ] JWT Secret >= 32 字节
[ ] CORS 只允许生产域名
[ ] Kafka 有认证（生产环境建议 SASL/SSL）
[ ] ES 开启安全认证
[ ] Redis 有密码
[ ] LLM API Key 已配置（如使用真实模型）
[ ] 邮件 SMTP 已配置（如使用邮件告警）
```

---

## 十、常见问题排查

### Q1: Agent 挂载后 Dashboard 看不到数据

**排查步骤**：

1. 检查 Agent 日志是否成功 attach
   ```
   [Perfscope] Agent attached to PID=xxx
   ```

2. 确认 `projectId` 与 Dashboard 中选择的项目一致

3. 检查 Kafka 是否可达
   ```bash
   docker exec -it perfscope-kafka kafka-topics --bootstrap-server localhost:9092 --list
   # 应看到 perf.requests.v1
   ```

4. 检查后端是否在消费 Kafka
   ```bash
   docker logs perfscope-server | grep "Kafka"
   ```

5. 确认应用确实有流量（发送几个请求）

### Q2: 告警没有触发通知

**排查步骤**：

1. 检查规则是否启用（Enabled = true）
2. 检查接口告警开关是否打开（Config 页面）
3. 检查通知渠道配置是否正确（测试 Webhook）
4. 检查是否处于抑制/静默窗口
5. 查看后端日志：`grep "Notifier" perf-server.log`

### Q3: LLM 分析一直显示"分析中"

1. 确认使用的是 Mock Provider 还是真实 OpenAI
2. 如使用 OpenAI，检查 API Key 和网络连通性
3. 查看后端日志是否有 `LlmProvider` 相关错误
4. 检查 Redis 队列是否有积压：`LLEN perfscope:analysis:queue`

### Q4: Agent 导致应用启动变慢

1. 正常现象：首次加载类时 ByteBuddy 会插桩，启动增加约 1~3 秒
2. 如增加超过 5 秒，检查是否拦截了过多类（查看 `PerfAgent.java` 的匹配规则）
3. 临时关闭 Agent 对比验证：移除 `-javaagent` 参数启动

### Q5: Kafka 断开时数据会丢吗？

不会。Agent 会自动：
1. 检测到 Kafka 不可达
2. 写入本地 Spill File（`{tmp}/perfscope-spill/`）
3. Kafka 恢复后，自动读取并发送 Spill File 中的数据

### Q6: 如何升级 Agent？

1. 编译新版本：`mvn clean install`
2. 替换目标服务器上的 JAR 文件
3. 重启业务应用（Agent 不支持运行时热替换）

> 未来版本将支持 Agent 灰度发布和动态版本切换。

---

## 附录

### A. 默认端口速查

| 服务 | 端口 | 配置位置 |
|------|------|----------|
| MySQL | 3306 | `docker-compose.yml` |
| Redis | 6379 | `docker-compose.yml` |
| Kafka | 9092 | `docker-compose.yml` |
| Elasticsearch | 9200 | `docker-compose.yml` |
| PerfScope Server | 8081 | `application.yml` |
| PerfScope Dashboard | 5173 | `vite.config.ts` |

### B. 关键日志位置

```bash
# 后端日志
cd perf-server && tail -f logs/perf-server.log

# Agent 日志（在目标应用日志中）
grep "\[Perfscope\]" app.log

# Kafka 消费情况
docker exec perfscope-kafka kafka-consumer-groups.sh \
  --bootstrap-server localhost:9092 \
  --describe --group perfscope-server
```

### C. 数据库迁移

Flyway 自动执行，脚本位置：

```
perf-server/src/main/resources/db/migration/
├── V1__init_schema.sql      # 核心表
├── V2__alert_engine.sql     # 告警模块
├── V3__llm_analysis.sql     # AI 分析模块
└── V4__security_rbac.sql    # 权限体系 + 种子数据
```

如需回滚或修复，手动操作数据库后更新 `flyway_schema_history` 表。

---

*本文档随版本迭代更新，如有问题请提交 Issue 或联系维护团队。*
