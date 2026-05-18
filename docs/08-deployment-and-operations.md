# 08 — 部署与运维手册

> 模块: Deployment & Operations  
> 对应总方案: [第六章 高可用与运维](../性能监控平台设计方案-v2.1.md#六高可用与运维) + [第八章 实施计划](../性能监控平台设计方案-v2.1.md#八实施计划)  
> 版本: v1.0 | 日期: 2026-05-17

---

## 目录

1. [概述](#1-概述)
2. [部署架构](#2-部署架构)
3. [K8s 部署清单](#3-k8s-部署清单)
4. [高可用方案](#4-高可用方案)
5. [监控自举](#5-监控自举)
6. [混沌测试](#6-混沌测试)
7. [容量规划](#7-容量规划)
8. [灰度发布](#8-灰度发布)
9. [日常运维](#9-日常运维)
10. [实施计划](#10-实施计划)
11. [应急预案](#11-应急预案)
12. [附录](#12-附录)

---

## 1. 概述

### 1.1 文档范围

本文档涵盖 Perfscope 平台从开发到生产的**全生命周期运维指南**，包括：

1. **部署架构**: K8s 集群规划、命名空间设计、服务拓扑
2. **部署清单**: 各组件的 Deployment/Service/ConfigMap/Secret 定义
3. **高可用**: 各组件的 HA 方案、故障切换流程
4. **监控自举**: 平台自身的可观测性建设
5. **混沌测试**: 故障演练计划与执行
6. **容量规划**: 资源估算与扩容策略
7. **灰度发布**: Agent 版本的渐进式发布
8. **日常运维**: 巡检、备份、清理等 SOP

### 1.2 环境定义

| 环境 | 用途 | 规模 | 数据保留 |
|------|------|------|---------|
| dev | 开发联调 | 最小化部署 (1 副本) | 7 天 |
| staging | 集成测试 | 接近生产 (2 副本) | 14 天 |
| production | 生产环境 | 完整 HA (2+ 副本) | 按策略 |

---

## 2. 部署架构

### 2.1 K8s 集群拓扑

```
┌─────────────────────────────────────────────────────────────┐
│                    K8s Cluster (生产)                        │
│  ┌───────────────────────────────────────────────────────┐  │
│  │ Namespace: perfscope                                   │  │
│  │                                                        │  │
│  │  ┌─────────────────────────────────────────────────┐   │  │
│  │  │  Ingress (Nginx Ingress Controller)             │   │  │
│  │  │  - SSL 终止 / 路由分发 / 限流                    │   │  │
│  │  └─────────────────────────────────────────────────┘   │  │
│  │                                                        │  │
│  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐   │  │
│  │  │  API Svc    │  │  API Svc    │  │  HPA        │   │  │
│  │  │  (Pod × 2)  │  │  (Pod × 2)  │  │  CPU > 70%  │   │  │
│  │  └─────────────┘  └─────────────┘  └─────────────┘   │  │
│  │                                                        │  │
│  │  ┌─────────────┐  ┌─────────────┐  ┌─────────────┐   │  │
│  │  │  Analysis   │  │  Analysis   │  │  Analysis   │   │  │
│  │  │  Worker     │  │  Worker     │  │  Worker     │   │  │
│  │  └─────────────┘  └─────────────┘  └─────────────┘   │  │
│  │                                                        │  │
│  │  ┌─────────────────────────────────────────────────┐   │  │
│  │  │  Kafka StatefulSet (×3 Brokers)                 │   │  │
│  │  │  - PVC: 500GB / Broker                          │   │  │
│  │  └─────────────────────────────────────────────────┘   │  │
│  │                                                        │  │
│  │  ┌─────────────────────────────────────────────────┐   │  │
│  │  │  ZooKeeper StatefulSet (×3)                     │   │  │
│  │  └─────────────────────────────────────────────────┘   │  │
│  │                                                        │  │
│  │  ┌─────────────────────────────────────────────────┐   │  │
│  │  │  MySQL MGR StatefulSet (×3)                     │   │  │
│  │  │  - Primary + 2 Secondary                        │   │  │
│  │  └─────────────────────────────────────────────────┘   │  │
│  │                                                        │  │
│  │  ┌─────────────────────────────────────────────────┐   │  │
│  │  │  ES StatefulSet (×3)                            │   │  │
│  │  │  - hot/warm/cold 节点标签                       │   │  │
│  │  └─────────────────────────────────────────────────┘   │  │
│  │                                                        │  │
│  │  ┌─────────────────────────────────────────────────┐   │  │
│  │  │  Redis Sentinel                                 │   │  │
│  │  │  - Master + 2 Slave + 3 Sentinel                │   │  │
│  │  └─────────────────────────────────────────────────┘   │  │
│  │                                                        │  │
│  │  ┌─────────────────────────────────────────────────┐   │  │
│  │  │  ClickHouse StatefulSet (×2)                   │   │  │
│  │  │  - 2 Shard × 1 Replica                          │   │  │
│  │  └─────────────────────────────────────────────────┘   │  │
│  └───────────────────────────────────────────────────────┘  │
└─────────────────────────────────────────────────────────────┘
```

### 2.2 命名空间设计

```yaml
# 命名空间规划
namespaces:
  perfscope:
    description: "核心服务"
    services: [api, analysis-worker, collector]
  
  perfscope-data:
    description: "数据存储"
    services: [kafka, mysql, es, redis, clickhouse]
  
  perfscope-monitoring:
    description: "监控自举"
    services: [prometheus, grafana, alertmanager]
  
  perfscope-ingress:
    description: "入口网关"
    services: [nginx-ingress]
```

---

## 3. K8s 部署清单

### 3.1 API 服务

```yaml
# api-deployment.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: perfscope-api
  namespace: perfscope
  labels:
    app: perfscope-api
spec:
  replicas: 2
  strategy:
    type: RollingUpdate
    rollingUpdate:
      maxSurge: 1
      maxUnavailable: 0
  selector:
    matchLabels:
      app: perfscope-api
  template:
    metadata:
      labels:
        app: perfscope-api
    spec:
      containers:
        - name: api
          image: registry.company.com/perfscope/api:latest
          ports:
            - containerPort: 8080
              name: http
          env:
            - name: SPRING_PROFILES_ACTIVE
              value: "production"
            - name: DB_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: perfscope-secrets
                  key: DB_PASSWORD
            - name: JVM_OPTS
              value: "-Xms1g -Xmx2g -XX:+UseG1GC"
          resources:
            requests:
              memory: "1Gi"
              cpu: "500m"
            limits:
              memory: "2Gi"
              cpu: "2000m"
          livenessProbe:
            httpGet:
              path: /actuator/health/liveness
              port: 8080
            initialDelaySeconds: 60
            periodSeconds: 10
          readinessProbe:
            httpGet:
              path: /actuator/health/readiness
              port: 8080
            initialDelaySeconds: 30
            periodSeconds: 5
---
apiVersion: autoscaling/v2
kind: HorizontalPodAutoscaler
metadata:
  name: perfscope-api-hpa
  namespace: perfscope
spec:
  scaleTargetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: perfscope-api
  minReplicas: 2
  maxReplicas: 10
  metrics:
    - type: Resource
      resource:
        name: cpu
        target:
          type: Utilization
          averageUtilization: 70
  behavior:
    scaleUp:
      stabilizationWindowSeconds: 60
      policies:
        - type: Percent
          value: 100
          periodSeconds: 60
    scaleDown:
      stabilizationWindowSeconds: 300
      policies:
        - type: Percent
          value: 10
          periodSeconds: 60
```

### 3.2 Kafka

```yaml
# kafka-statefulset.yaml
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: kafka
  namespace: perfscope-data
spec:
  serviceName: kafka-headless
  replicas: 3
  selector:
    matchLabels:
      app: kafka
  template:
    metadata:
      labels:
        app: kafka
    spec:
      containers:
        - name: kafka
          image: confluentinc/cp-kafka:7.5.0
          ports:
            - containerPort: 9092
              name: broker
          env:
            - name: KAFKA_BROKER_ID
              valueFrom:
                fieldRef:
                  fieldPath: metadata.name
            - name: KAFKA_ZOOKEEPER_CONNECT
              value: "zookeeper:2181"
            - name: KAFKA_ADVERTISED_LISTENERS
              value: "PLAINTEXT://$(POD_NAME).kafka-headless:9092"
            - name: KAFKA_DEFAULT_REPLICATION_FACTOR
              value: "3"
            - name: KAFKA_MIN_INSYNC_REPLICAS
              value: "2"
            - name: KAFKA_LOG_RETENTION_HOURS
              value: "168"
            - name: KAFKA_LOG_DIRS
              value: "/var/lib/kafka/data"
          volumeMounts:
            - name: kafka-data
              mountPath: /var/lib/kafka/data
  volumeClaimTemplates:
    - metadata:
        name: kafka-data
      spec:
        accessModes: ["ReadWriteOnce"]
        storageClassName: standard
        resources:
          requests:
            storage: 500Gi
```

### 3.3 MySQL MGR

```yaml
# mysql-mgr-statefulset.yaml
apiVersion: apps/v1
kind: StatefulSet
metadata:
  name: mysql-mgr
  namespace: perfscope-data
spec:
  serviceName: mysql-mgr-headless
  replicas: 3
  selector:
    matchLabels:
      app: mysql-mgr
  template:
    metadata:
      labels:
        app: mysql-mgr
    spec:
      containers:
        - name: mysql
          image: mysql:8.0.32
          ports:
            - containerPort: 3306
              name: mysql
          env:
            - name: MYSQL_ROOT_PASSWORD
              valueFrom:
                secretKeyRef:
                  name: perfscope-secrets
                  key: MYSQL_ROOT_PASSWORD
            - name: MYSQL_DATABASE
              value: "perfscope"
          args:
            - --server-id=$(($POD_INDEX + 1))
            - --log-bin=mysql-bin
            - --binlog-format=ROW
            - --enforce-gtid-consistency=ON
            - --gtid-mode=ON
            - --plugin-load=group_replication.so
            - --group-replication-start-on-boot=OFF
            - --group-replication-group-name=aaaaaaaa-bbbb-cccc-dddd-eeeeeeeeeeee
            - --group-replication-local-address=$(POD_NAME).mysql-mgr-headless:33061
            - --group-replication-group-seeds=mysql-mgr-0.mysql-mgr-headless:33061,mysql-mgr-1.mysql-mgr-headless:33061,mysql-mgr-2.mysql-mgr-headless:33061
          volumeMounts:
            - name: mysql-data
              mountPath: /var/lib/mysql
  volumeClaimTemplates:
    - metadata:
        name: mysql-data
      spec:
        accessModes: ["ReadWriteOnce"]
        storageClassName: fast-ssd
        resources:
          requests:
            storage: 500Gi
```

### 3.4 前端静态资源

```yaml
# dashboard-deployment.yaml
apiVersion: apps/v1
kind: Deployment
metadata:
  name: perfscope-dashboard
  namespace: perfscope
spec:
  replicas: 2
  selector:
    matchLabels:
      app: perfscope-dashboard
  template:
    metadata:
      labels:
        app: perfscope-dashboard
    spec:
      containers:
        - name: nginx
          image: registry.company.com/perfscope/dashboard:latest
          ports:
            - containerPort: 80
          resources:
            requests:
              memory: "64Mi"
              cpu: "50m"
            limits:
              memory: "128Mi"
              cpu: "200m"
---
apiVersion: v1
kind: Service
metadata:
  name: perfscope-dashboard
  namespace: perfscope
spec:
  selector:
    app: perfscope-dashboard
  ports:
    - port: 80
      targetPort: 80
```

---

## 4. 高可用方案

### 4.1 各组件 HA 矩阵

| 组件 | 部署方式 | 副本数 | 故障切换 | RTO | RPO |
|------|---------|--------|---------|-----|-----|
| API 服务 | Deployment + HPA | 2-10 | K8s 自动重启 | < 30s | 0 |
| Analysis Worker | Deployment | 3 | K8s 自动重启 | < 60s | 任务重试 |
| Kafka | StatefulSet | 3 | 自动 Leader 选举 | < 10s | 0 (min.insync=2) |
| MySQL | StatefulSet MGR | 3 | 自动主从切换 | < 30s | 0 (同步复制) |
| ES | StatefulSet | 3 | 自动分片迁移 | < 60s | 0 (1 replica) |
| Redis | Sentinel | 1M+2S+3Sen | 自动主从切换 | < 10s | < 1s |
| ClickHouse | StatefulSet | 2 | 手动切换 | < 5min | 0 (2 replica) |
| Nginx Ingress | DaemonSet | 2+ | K8s 自动重启 | < 30s | 0 |

### 4.2 故障切换流程

```
MySQL MGR 主节点故障
  │
  ├─ 1. MGR 检测到 Primary 失联 (心跳超时 5s)
  ├─ 2. 剩余节点进行选举 (权重: 数据最新 > 节点 ID)
  ├─ 3. 新 Primary 产生
  ├─ 4. K8s Service Endpoints 自动更新
  ├─ 5. 应用连接池检测失败，重连到新 Primary
  └─ 6. 告警通知 DBA

Kafka Broker 故障
  │
  ├─ 1. Controller 检测到 Broker 失联
  ├─ 2. 受影响的 Partition 重新选举 Leader
  ├─ 3. Consumer 自动重平衡到新 Leader
  ├─ 4. Producer 重试发送 (enable.idempotence)
  └─ 5. 修复后 Broker 重新加入 ISR
```

---

## 5. 监控自举

### 5.1 Prometheus 采集配置

```yaml
# prometheus-config.yaml
apiVersion: v1
kind: ConfigMap
metadata:
  name: prometheus-config
  namespace: perfscope-monitoring
data:
  prometheus.yml: |
    global:
      scrape_interval: 15s
      evaluation_interval: 15s
    
    scrape_configs:
      # API 服务
      - job_name: 'perfscope-api'
        kubernetes_sd_configs:
          - role: pod
            namespaces:
              names: [perfscope]
        relabel_configs:
          - source_labels: [__meta_kubernetes_pod_label_app]
            regex: perfscope-api
            action: keep
          - source_labels: [__meta_kubernetes_pod_annotation_prometheus_io_scrape]
            regex: "true"
            action: keep
        metrics_path: /actuator/prometheus
        port: http
      
      # Kafka
      - job_name: 'kafka'
        static_configs:
          - targets: ['kafka-0.kafka-headless:9092', 'kafka-1.kafka-headless:9092', 'kafka-2.kafka-headless:9092']
      
      # MySQL
      - job_name: 'mysql'
        static_configs:
          - targets: ['mysql-exporter:9104']
      
      # ES
      - job_name: 'elasticsearch'
        static_configs:
          - targets: ['es-exporter:9114']
      
      # Redis
      - job_name: 'redis'
        static_configs:
          - targets: ['redis-exporter:9121']
```

### 5.2 关键告警规则

```yaml
# alert-rules.yaml
groups:
  - name: perfscope-platform
    rules:
      # API 延迟
      - alert: APIHighLatency
        expr: histogram_quantile(0.99, rate(http_server_requests_seconds_bucket[5m])) > 2
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "API P99 延迟过高"
          description: "{{ $labels.instance }} P99 延迟 > 2s"
      
      # Consumer Lag
      - alert: KafkaConsumerLagHigh
        expr: kafka_consumer_records_lag_max > 10000
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "Kafka Consumer Lag 过高"
          description: "Consumer Group {{ $labels.group }} Lag > 10000"
      
      # ES 集群状态
      - alert: ESClusterYellow
        expr: elasticsearch_cluster_health_status{color="yellow"} == 1
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "ES 集群状态 Yellow"
      
      - alert: ESClusterRed
        expr: elasticsearch_cluster_health_status{color="red"} == 1
        for: 1m
        labels:
          severity: critical
        annotations:
          summary: "ES 集群状态 Red"
      
      # MySQL 主从延迟
      - alert: MySQLReplicationLag
        expr: mysql_slave_lag_seconds > 10
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "MySQL 主从延迟过高"
      
      # LLM API 错误率
      - alert: LLMAPIErrorRate
        expr: rate(llm_api_requests_total{status="error"}[5m]) / rate(llm_api_requests_total[5m]) > 0.05
        for: 5m
        labels:
          severity: warning
        annotations:
          summary: "LLM API 错误率过高"
```

### 5.3 Grafana 看板

```
Perfscope 平台监控看板
  │
  ├─ API 性能
  │   ├─ QPS / 延迟分布 (P50/P95/P99)
  │   ├─ 错误率趋势
  │   └─ JVM 内存 / GC
  │
  ├─ Kafka
  │   ├─ 吞吐 (In/Out)
  │   ├─ Consumer Lag
  │   └─ 分区分布
  │
  ├─ 数据存储
  │   ├─ MySQL QPS / 连接数 / 主从延迟
  │   ├─ ES 集群状态 / 索引速率 / 查询延迟
  │   └─ Redis 内存 / 命中率 / 连接数
  │
  ├─ LLM 分析
  │   ├─ 调用量 / 成功率
  │   ├─ Token 消耗 / 成本趋势
  │   └─ 队列长度 / 处理延迟
  │
  └─ 基础设施
      ├─ CPU / 内存 / 磁盘
      └─ 网络 IO
```

---

## 6. 混沌测试

### 6.1 测试计划

| 编号 | 场景 | 目标组件 | 注入方式 | 预期结果 | 验收标准 |
|------|------|---------|---------|---------|---------|
| CHAOS-001 | Broker 单点故障 | Kafka | kubectl delete pod kafka-0 | 生产消费不中断 | 消息零丢失 |
| CHAOS-002 | MySQL 主节点故障 | MySQL | 停止 Primary Pod | 自动切主 | 切主 < 30s，数据一致 |
| CHAOS-003 | ES 节点故障 | ES | 停止 es-0 | 集群 Green | 查询正常 |
| CHAOS-004 | Redis 主节点故障 | Redis | 停止 Redis Master | Sentinel 切主 | 切主 < 10s |
| CHAOS-005 | API Pod 故障 | API 服务 | 随机删除 API Pod | HPA 自动扩容 | 请求无失败 |
| CHAOS-006 | Agent 故障注入 | Java Agent | 模拟 Agent CPU 100% | 业务无影响 | 业务延迟增加 < 0.1ms |
| CHAOS-007 | 网络分区 | Agent → Kafka | iptables 断开连接 | Spill 文件兜底 | 恢复后数据重传 |
| CHAOS-008 | 高负载压测 | 全链路 | 10x 正常流量 | 系统不崩溃 | 核心功能可用 |

### 6.2 混沌工程工具

```bash
# Chaos Mesh 安装
helm repo add chaos-mesh https://charts.chaos-mesh.org
helm install chaos-mesh chaos-mesh/chaos-mesh -n chaos-testing --create-namespace

# 定义混沌实验
apiVersion: chaos-mesh.org/v1alpha1
kind: PodChaos
metadata:
  name: kafka-broker-failure
  namespace: chaos-testing
spec:
  action: pod-failure
  mode: one
  selector:
    namespaces: [perfscope-data]
    labelSelectors:
      app: kafka
  duration: 5m
  scheduler:
    cron: '@every 24h'
```

---

## 7. 容量规划

### 7.1 资源估算

| 组件 | CPU (核) | 内存 (GB) | 磁盘 (GB) | 副本 | 合计 CPU | 合计内存 | 合计磁盘 |
|------|---------|----------|----------|------|---------|---------|---------|
| API 服务 | 0.5-2 | 1-2 | - | 2 | 1-4 | 2-4 | - |
| Analysis Worker | 1 | 2 | - | 3 | 3 | 6 | - |
| Kafka | 2 | 4 | 500 | 3 | 6 | 12 | 1500 |
| ZooKeeper | 0.5 | 1 | 50 | 3 | 1.5 | 3 | 150 |
| MySQL | 2 | 8 | 500 | 3 | 6 | 24 | 1500 |
| ES | 2 | 8 | 300 | 3 | 6 | 24 | 900 |
| Redis | 1 | 4 | - | 3+3 | 6 | 12 | - |
| ClickHouse | 2 | 8 | 200 | 2 | 4 | 16 | 400 |
| Nginx Ingress | 0.5 | 0.5 | - | 2 | 1 | 1 | - |
| **总计** | | | | | **~30** | **~100** | **~3500** |

### 7.2 成本估算 (月度)

| 项目 | 数量 | 单价 | 月费用 |
|------|------|------|--------|
| K8s 节点 (16c64g) | 6 | ¥3000 | ¥18,000 |
| 对象存储 (归档) | 500GB | ¥0.12/GB | ¥60 |
| LLM API (Claude) | 6000 次 | $0.05/次 | $300 (~¥2100) |
| 带宽 | 1TB | ¥100 | ¥100 |
| **总计** | | | **~¥20,260** |

### 7.3 扩容策略

```
触发条件:
  CPU > 70% 持续 5min → HPA 扩容
  内存 > 85% 持续 5min → 告警 + 手动扩容
  磁盘 > 80% → 告警 + 清理 / 扩容 PVC
  Consumer Lag > 10000 → 扩容 Consumer 实例
  ES 索引大小 > 50GB/天 → 增加数据节点

扩容顺序:
  1. 水平扩容 (HPA) — 无状态服务
  2. 增加 Partition — Kafka
  3. 增加数据节点 — ES / ClickHouse
  4. 垂直扩容 — 有状态服务 (需停机维护窗口)
```

---

## 8. 灰度发布

### 8.1 Agent 灰度发布流程

```
新版本 Agent (v1.3.0) 发布
  │
  ├─ Step 1: 构建 + 测试
  │   ├─ CI 构建 JAR
  │   ├─ 单元测试 + 集成测试
  │   └─ 性能基准测试
  │
  ├─ Step 2: 内部验证
  │   ├─ 部署到 staging 环境
  │   ├─ 运行 24h 监控
  │   └─ 对比 v1.2.3 性能数据
  │
  ├─ Step 3: 灰度发布
  │   ├─ 阶段 1: 1 个项目 (10% 实例) — 运行 24h
  │   ├─ 阶段 2: 3 个项目 (50% 实例) — 运行 48h
  │   ├─ 阶段 3: 全部项目 (100%) — 运行 72h
  │   └─ 每个阶段检查: 错误率、性能、业务指标
  │
  ├─ Step 4: 全量发布
  │   └─ 所有项目升级到 v1.3.0
  │
  └─ Step 5: 观察期
      ├─ 7 天观察
      ├─ 保留 v1.2.3 回滚包
      └─ 发现问题 → 紧急回滚

回滚策略:
  - 紧急回滚: 平台下发 "version=rollback"，Agent 5s 内恢复
  - 逐步回滚: 按灰度阶段反向回滚
```

### 8.2 平台服务灰度发布

```yaml
# 金丝雀发布 (K8s)
apiVersion: flagger.app/v1beta1
kind: Canary
metadata:
  name: perfscope-api
  namespace: perfscope
spec:
  targetRef:
    apiVersion: apps/v1
    kind: Deployment
    name: perfscope-api
  service:
    port: 8080
  analysis:
    interval: 1m
    threshold: 5
    maxWeight: 50
    stepWeight: 10
    metrics:
      - name: request-success-rate
        thresholdRange:
          min: 99
        interval: 1m
      - name: request-duration
        thresholdRange:
          max: 500
        interval: 1m
```

---

## 9. 日常运维

### 9.1 定时任务清单

| 时间 | 任务 | 执行者 | 检查项 |
|------|------|--------|--------|
| 每小时 | 分钟级 → 小时级聚合 | CronJob | 数据准确性 |
| 每日 02:00 | 创建次日分区/索引 | CronJob | 分区创建成功 |
| 每日 03:00 | 清理过期数据 | CronJob | 清理量正常 |
| 每日 04:00 | 冷数据归档 | CronJob | 归档完整性 |
| 每日 05:00 | ES ILM 执行 | ES 自动 | 索引状态 |
| 每周一 | 全量备份 | CronJob | 备份文件大小 |
| 每月 25 日 | 预创建下月分区 | Event Scheduler | 分区创建成功 |

### 9.2 巡检清单

```bash
#!/bin/bash
# daily-check.sh

echo "=== Perfscope 每日巡检 ==="

# 1. K8s Pod 状态
echo "[1/8] Pod 状态..."
kubectl get pods -n perfscope -n perfscope-data

# 2. Kafka 集群状态
echo "[2/8] Kafka 集群..."
kafka-broker-api-versions.sh --bootstrap-server kafka:9092 | grep broker

# 3. Consumer Lag
echo "[3/8] Consumer Lag..."
kafka-consumer-groups.sh --bootstrap-server kafka:9092 --describe --group perf-scope-consumers

# 4. MySQL MGR 状态
echo "[4/8] MySQL MGR..."
mysql -e "SELECT * FROM performance_schema.replication_group_members;"

# 5. ES 集群状态
echo "[5/8] ES 集群..."
curl -s http://es:9200/_cluster/health | jq .

# 6. Redis 状态
echo "[6/8] Redis..."
redis-cli -h redis-master info replication

# 7. 磁盘使用
echo "[7/8] 磁盘使用..."
df -h | grep -E "kafka|mysql|es"

# 8. 告警检查
echo "[8/8] 今日告警..."
kubectl logs -n perfscope-monitoring deployment/alertmanager --since=24h | grep "alert="

echo "=== 巡检完成 ==="
```

### 9.3 备份策略

| 数据 | 备份方式 | 频率 | 保留期 | 存储位置 |
|------|---------|------|--------|---------|
| MySQL | mysqldump + xtrabackup | 每日 | 30 天 | S3 |
| ES | 快照 (snapshot) | 每日 | 14 天 | S3 |
| Redis | RDB + AOF | 每小时 | 7 天 | 本地 + S3 |
| Kafka | 副本冗余 | 实时 | 7 天 | 集群内 |
| 配置 | Git 版本控制 | 每次变更 | 永久 | GitLab |

---

## 10. 实施计划

### 10.1 Phase 1 — MVP 验证 (4 周)

| 周 | 任务 | 交付物 | 验收标准 |
|----|------|--------|---------|
| W1 | Java Agent 原型 | 可运行 Agent JAR | Spring Boot Demo 注入成功，p99 < 1ms |
| W1 | Agent 兼容性测试 | 兼容性矩阵 | Tomcat/Jetty/Undertow/WebLogic 通过 |
| W2 | Kafka + MySQL + ES 联通 | 端到端数据流 | 1min 压测 10k 请求，零丢失 |
| W2 | 简单看板 | /overview + /interfaces | 实时数据刷新 |
| W3 | 性能基准 | 压测报告 | Agent 开销、吞吐对比 |
| W3 | 故障降级测试 | 测试报告 | Kafka 断开时 spill 文件正常 |
| W4 | 集成测试 + 文档 | 测试报告 + 接入指南 | 3 个项目接入验证 |

### 10.2 Phase 2 — 功能完善 (3 周)

| 周 | 任务 | 交付物 | 验收标准 |
|----|------|--------|---------|
| W1 | 完整看板 | 所有页面可用 | 接口分析、调用链、配置管理 |
| W1 | 告警模块 | 规则引擎 + Webhook | 触发后 30s 内通知 |
| W2 | 权限体系 | RBAC + 审计日志 | 不同角色看到不同内容 |
| W2 | 多项目支持 | project 选择器 | 3 个项目同时接入 |
| W3 | ClickHouse 聚合 | 小时/天级表 | 30 天趋势 < 1s |
| W3 | 集成测试 | 全链路测试报告 | 所有功能通过 |

### 10.3 Phase 3 — LLM 集成 (3 周)

| 周 | 任务 | 交付物 | 验收标准 |
|----|------|--------|---------|
| W1 | 异步分析引擎 | Worker 队列 | 并发 3 任务不掉队 |
| W1 | AST 代码切片 | 调用链提取 | 准确率 > 90% |
| W2 | Few-shot CoT Prompt | 分层 Prompt | JSON 解析率 > 95% |
| W2 | 前端交互 | 按钮状态机 + 报告 | 全流程 < 60s |
| W3 | 安全与成本 | 限流 + 脱敏 + 本地模型 | 合规审查通过 |
| W3 | 反馈收集 | 反馈接口 | 用户可提交 helpful/unhelpful |

### 10.4 Phase 4 — 生产加固 (3 周)

| 周 | 任务 | 交付物 | 验收标准 |
|----|------|--------|---------|
| W1 | HA 部署 | K8s + MGR + Kafka Cluster | 单节点故障不影响服务 |
| W1 | 监控自举 | Prometheus + Grafana | 平台自身可观测 |
| W2 | 容量规划验证 | 7 天压测报告 | 满足 6 个月容量 |
| W2 | 灰度发布方案 | Agent 灰度流程 | 1 个项目灰度 24h 后全量 |
| W3 | 混沌测试 | 故障演练报告 | SLA > 99.9% |
| W3 | 文档 | 部署/运维/接入指南 | 新项目 1h 内接入 |

---

## 11. 应急预案

### 11.1 故障分级

| 级别 | 定义 | 响应时间 | 处理目标 |
|------|------|---------|---------|
| P0 | 平台完全不可用 | 5min | 1h 内恢复 |
| P1 | 核心功能受损 | 15min | 2h 内恢复 |
| P2 | 非核心功能异常 | 1h | 4h 内恢复 |
| P3 | 轻微问题 | 4h | 24h 内修复 |

### 11.2 常见故障处理

```
故障: Kafka Consumer Lag 持续增长
  │
  ├─ 1. 检查 Consumer 实例数
  │   └─ 不足 ──→ 扩容 Consumer
  │
  ├─ 2. 检查 Consumer 日志
  │   └─ 异常 ──→ 重启 Consumer / 修复代码
  │
  ├─ 3. 检查 MySQL/ES 写入性能
  │   └─ 慢 ──→ 优化批量写入 / 扩容存储
  │
  └─ 4. 检查是否有死锁或阻塞
      └─ 有 ──→ 杀掉阻塞进程

故障: MySQL Primary 宕机
  │
  ├─ 1. MGR 自动切主 (通常 < 30s)
  ├─ 2. 检查新 Primary 状态
  ├─ 3. 修复旧 Primary
  └─ 4. 重新加入集群作为 Secondary

故障: Agent 导致业务延迟升高
  │
  ├─ 1. 检查 Agent 自我保护是否触发
  ├─ 2. 未触发 ──→ 手动降级 Agent
  ├─ 3. 收集 Agent 日志和 JMX 指标
  └─ 4. 回滚到上一版本 Agent
```

---

## 12. 附录

### 12.1 与总方案对照表

| 本文档章节 | 总方案章节 | 说明 |
|-----------|-----------|------|
| 3.x K8s 清单 | 第六章 | 补充完整 YAML |
| 4.x HA 方案 | 6.1 | 细化 RTO/RPO |
| 5.x 监控自举 | 6.2 | 补充 Prometheus/Grafana 配置 |
| 6.x 混沌测试 | — | 新增 |
| 7.x 容量规划 | 6.3 | 细化资源估算 |
| 8.x 灰度发布 | 6.1 / 第八章 | 细化 Agent 灰度流程 |
| 9.x 日常运维 | 6.3 | 补充巡检脚本 |
| 10.x 实施计划 | 第八章 | 细化每周任务 |
| 11.x 应急预案 | — | 新增 |

### 12.2 相关文档

- [01 — Agent 采集层细化方案](01-agent-collection-layer.md)
- [02 — 数据传输层细化方案](02-data-transport-layer.md)
- [03 — 数据存储层细化方案](03-data-storage-layer.md)
- [07 — 安全与权限体系细化方案](07-security-and-compliance.md)
