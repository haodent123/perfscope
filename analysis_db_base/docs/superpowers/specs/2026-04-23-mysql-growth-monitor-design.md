# MySQL 数据库增长监控分析工具 - 设计文档

## 1. 项目概述

### 1.1 背景
用户在阿里云购买了 MySQL 5.7.x 数据库，观察到每月约 40GB 的异常增长。需要一个部署在本地、通过远程连接进行分析的定时监控工具。

### 1.2 目标
- 定时采集远程 MySQL 数据库的表级统计信息
- 追踪数据库整体及各表的增长趋势
- 提供环比/同比对比分析
- 识别增长最快的表（TOP N）
- 关联慢查询分析
- 给出数据归档建议
- 支持命令行报告输出和 Web 仪表盘查看
- 支持报告导出（Excel/CSV）

### 1.3 非目标
- 不修改远程数据库任何数据（只读）
- 不实现告警通知（未来可扩展）
- 不支持多数据库实例（架构预留，第一版只支持单库）
- 不使用数据库存储历史数据（使用 JSON/CSV 文件）

---

## 2. 系统架构

### 2.1 整体架构图

```
┌─────────────────────────────────────────────────────────────┐
│                      用户本地机器                            │
│  ┌──────────────┐    ┌──────────────┐    ┌──────────────┐  │
│  │   CLI 命令行  │    │ FastAPI Web  │    │  APScheduler │  │
│  │   报告输出    │◄──►│   服务       │◄──►│  定时调度     │  │
│  └──────────────┘    └──────┬───────┘    └──────────────┘  │
│                             │                               │
│                        ┌────┴────┐                         │
│                        │ 核心采集  │                         │
│                        │ 引擎     │                         │
│                        └────┬────┘                         │
│         ┌───────────────────┼───────────────────┐           │
│         ▼                   ▼                   ▼           │
│    ┌─────────┐       ┌──────────┐      ┌──────────┐       │
│    │历史数据 │       │ 远程阿里云 │      │ 报告文件 │       │
│    │JSON/CSV│       │  MySQL 5.7│      │Excel/CSV │       │
│    └─────────┘       └──────────┘      └──────────┘       │
└─────────────────────────────────────────────────────────────┘
```

### 2.2 模块划分

| 模块 | 文件 | 职责 |
|------|------|------|
| **config** | `config.py` | 读取 `config.yaml`，管理所有配置项，提供全局配置访问 |
| **collector** | `collector.py` | 连接远程 MySQL，执行采集 SQL，获取表统计信息 |
| **storage** | `storage.py` | 历史快照的读写、增量检测、保留策略清理 |
| **analyzer** | `analyzer.py` | 环比/同比计算、TOP N 排行、归档建议、慢查询分析 |
| **reporter** | `reporter.py` | CLI 报告渲染、Excel/CSV 导出 |
| **web** | `web/app.py` | FastAPI 应用、路由定义、前端模板渲染 |
| **scheduler** | `scheduler.py` | APScheduler 定时触发采集任务 |
| **logger** | `logger.py` | 统一日志配置（文件轮询 + 控制台输出） |

---

## 3. 数据模型

### 3.1 历史快照格式（JSON）

每个快照一个文件：`data/history/{db_name}_{YYYY-MM-DD_HHMMSS}.json`

```json
{
  "snapshot_id": "2026-04-23T10:00:00",
  "db_name": "mydb",
  "total_size_mb": 40960,
  "tables": [
    {
      "table_name": "orders",
      "engine": "InnoDB",
      "row_count": 15000000,
      "data_size_mb": 20480,
      "index_size_mb": 5120,
      "total_size_mb": 25600
    }
  ],
  "slow_queries": [
    {
      "digest": "abc123",
      "query_sample": "SELECT * FROM orders WHERE created_at > ?",
      "count": 125,
      "avg_time_sec": 2.5,
      "max_time_sec": 8.3
    }
  ]
}
```

### 3.2 内存数据结构

```python
@dataclass
class TableStats:
    table_name: str
    engine: str
    row_count: int
    data_size_mb: float
    index_size_mb: float
    total_size_mb: float

@dataclass
class SlowQuery:
    digest: str
    query_sample: str
    count: int
    avg_time_sec: float
    max_time_sec: float

@dataclass
class Snapshot:
    snapshot_id: str
    db_name: str
    total_size_mb: float
    tables: list[TableStats]
    slow_queries: list[SlowQuery]
```

---

## 4. 采集策略

### 4.1 数据源

| 数据项 | SQL 来源 | 说明 |
|--------|----------|------|
| 表大小/行数 | `information_schema.TABLES` | `data_length`, `index_length`, `table_rows` |
| 索引详情 | `information_schema.STATISTICS` | 索引列信息（可选，第一版暂不采集） |
| 慢查询 | `performance_schema.events_statements_summary_by_digest` | MySQL 5.7 默认开启，需确认用户实例是否启用 |

### 4.2 增量采集逻辑

**首次执行**：全量采集所有表信息

**后续执行**：
1. 读取最近一次快照
2. 全量查询当前表信息
3. 对比筛选出需要更新的表：
   - `total_size_mb` 变化 > 1 MB
   - `row_count` 变化 > 1000
   - 新增表（上次不存在）
   - 删除表（本次不存在）
4. 保留未变化表的旧数据，仅更新变化表的数据
5. 慢查询每次都全量采集（数据量小，且需要最新）

### 4.3 采集流程

```
开始采集
  │
  ▼
连接远程 MySQL
  │
  ▼
查询 information_schema.TABLES 获取所有表信息
  │
  ▼
查询 performance_schema.events_statements_summary_by_digest 获取慢查询
  │
  ▼
读取最近一次历史快照
  │
  ▼
对比并筛选变化表
  │
  ▼
组装新快照
  │
  ▼
写入历史文件
  │
  ▼
结束
```

---

## 5. 分析功能

### 5.1 环比/同比对比

- **环比**：与上一周期（7天前/30天前）对比，计算增长量和增长率
- **同比**：与去年同期对比（历史数据足够时）
- 计算粒度：数据库总大小、单表大小、单表行数

### 5.2 TOP N 增长表排行

- 按指定周期内的增长量排序
- 返回排名、表名、当前大小、增长量、增长率
- 支持周期参数：`7d`, `30d`, `90d`

### 5.3 数据归档建议

触发条件（同时满足）：
- 表总大小 > `archive_threshold_gb`（默认 10GB）
- 周期内增长 > `archive_growth_threshold_gb`（默认 1GB）

建议内容：
- 表名和当前大小
- 近期增长趋势
- 建议操作（如"按日期分表"、"清理历史数据"）

### 5.4 慢查询关联分析

- 从 performance_schema 读取慢查询摘要
- 过滤执行时间 > `threshold_seconds` 的查询
- 按执行次数或平均耗时排序
- 尝试关联到具体表（从 SQL 中解析表名）

---

## 6. Web API 设计

| 接口 | 方法 | 参数 | 说明 |
|------|------|------|------|
| `GET /` | - | - | 仪表盘首页（渲染 HTML 模板） |
| `GET /api/dashboard` | 读取 | - | 汇总数据：总大小、表数、本月增长、TOP 3 增长表 |
| `GET /api/tables` | 读取 | `?sort=size\|growth\|rows&order=asc\|desc` | 所有表最新统计，支持排序 |
| `GET /api/tables/{name}/trend` | 读取 | `?days=30\|90` | 单表历史趋势数据 |
| `GET /api/growth/top` | 读取 | `?period=7d\|30d\|90d&n=10` | TOP N 增长表排行 |
| `GET /api/slow-queries` | 读取 | `?threshold=1.0` | 慢查询列表 |
| `GET /api/archive-suggestions` | 读取 | - | 数据归档建议列表 |
| `POST /api/collect` | 写入 | - | 手动触发一次采集 |
| `GET /api/export` | 读取 | `?format=excel\|csv` | 导出最新报告 |

---

## 7. 前端仪表盘

### 7.1 页面布局

单页应用，纯 HTML + Chart.js（CDN 引入，无需构建工具）：

```
┌─────────────────────────────────────────────────────────────┐
│  [数据库: mydb]  [总大小: 40.0 GB ▲+5.2GB]  [表数: 128]    │
├─────────────────────────────────────────────────────────────┤
│  [整体增长趋势折线图 - 近90天]    [索引/数据占比饼图]        │
├─────────────────────────────────────────────────────────────┤
│  [表详情表格 - 支持按大小/行数/增长率排序, 支持搜索]         │
├─────────────────────────────────────────────────────────────┤
│  [Tab: TOP增长表]  [Tab: 慢查询]  [Tab: 归档建议]           │
└─────────────────────────────────────────────────────────────┘
```

### 7.2 图表说明

- **整体增长趋势**：折线图，X 轴日期，Y 轴总大小（GB），显示近 90 天每日快照
- **索引/数据占比**：饼图，当前数据库的数据空间 vs 索引空间占比
- **单表趋势**：点击表格中的表名，弹出/跳转到该表的历史趋势图

---

## 8. 命令行报告

### 8.1 执行方式

```bash
python main.py --report
```

### 8.2 输出示例

```text
========== 数据库增长分析报告 ==========
数据库: mydb
快照时间: 2026-04-23 10:00:00
总大小: 40.0 GB (较上月 +5.2 GB, 环比 +14.9%)

---------- TOP 10 增长表 (近30天) ----------
排名  表名            当前大小    增长量      增长率
─────────────────────────────────────────────────
1     orders          25.0 GB     +3.2 GB     +14.7%   ⚠️ 建议归档
2     logs            8.5 GB      +1.1 GB     +14.9%
3     user_actions    3.2 GB      +0.5 GB     +18.5%

---------- 慢查询 TOP 5 ----------
1. SELECT * FROM orders WHERE created_at > ?
   次数: 125 | 平均: 2.5s | 最大: 8.3s

---------- 归档建议 ----------
- orders 表已达 25 GB，近30天增长 3.2 GB，建议按日期分表
- logs 表无时间索引，建议添加 idx_created_at

================ 报告已保存: ./data/reports/report_20260423.xlsx
```

---

## 9. 配置文件

### 9.1 配置项说明

```yaml
# 数据库连接配置
database:
  host: "rm-xxxx.mysql.rds.aliyuncs.com"
  port: 3306
  username: "readonly_user"
  password: "xxxx"
  database_name: "mydb"

# 定时调度配置
scheduler:
  enabled: true
  cron: "0 2 * * *"  # 每天凌晨2点执行

# 历史数据存储配置
storage:
  history_dir: "./data/history"    # 快照文件存放目录
  retention_days: 90               # 保留90天的历史数据

# 分析配置
analysis:
  top_n: 10                        # TOP N 增长表数量
  archive_threshold_gb: 10.0       # 超过此大小给出归档建议
  archive_growth_threshold_gb: 1.0 # 月增长超过此值给出建议

# 慢查询配置
slow_query:
  enabled: true
  threshold_seconds: 1.0           # 慢查询时间阈值
  top_n: 20                        # 返回前 N 条慢查询

# 报告导出配置
export:
  output_dir: "./data/reports"
  formats: ["excel", "csv"]        # 支持的导出格式

# 日志配置
logging:
  level: "INFO"                    # DEBUG/INFO/WARNING/ERROR
  file: "./logs/app.log"           # 日志文件路径
  max_size_mb: 10                  # 单个日志文件最大大小
  backup_count: 5                  # 保留的备份文件数量
```

---

## 10. 部署方式

| 方式 | 命令 | 说明 |
|------|------|------|
| 完整模式 | `python main.py` | 启动 Web 服务 + 定时调度 |
| 仅执行报告 | `python main.py --report` | 执行一次采集并输出报告 |
| 仅启动 Web | `python main.py --web-only` | 启动 Web 服务，不启动定时调度 |
| 手动采集 | `python main.py --collect` | 手动触发一次采集 |

### 10.1 环境要求

- Python 3.10+
- 依赖包：`fastapi`, `uvicorn`, `pymysql`, `apscheduler`, `pandas`, `openpyxl`, `pyyaml`

### 10.2 目录结构

```
mysql-growth-monitor/
├── main.py
├── config.yaml
├── requirements.txt
├── README.md
├── core/
│   ├── __init__.py
│   ├── config.py
│   ├── collector.py
│   ├── storage.py
│   ├── analyzer.py
│   ├── reporter.py
│   ├── scheduler.py
│   └── logger.py
├── web/
│   ├── __init__.py
│   ├── app.py
│   └── templates/
│       ├── base.html
│       └── dashboard.html
├── data/
│   ├── history/          # 历史快照 JSON 文件
│   └── reports/          # 导出的报告文件
└── logs/
    └── app.log           # 运行日志
```

---

## 11. 错误处理

| 场景 | 处理方式 |
|------|----------|
| 数据库连接失败 | 记录 ERROR 日志，退出程序，CLI 显示友好错误信息 |
| 采集过程中部分表查询失败 | 记录 WARNING，跳过该表，继续采集其他表 |
| 历史文件损坏/格式错误 | 记录 WARNING，跳过该文件，不影响其他文件 |
| 慢查询功能未启用 | 记录 INFO，跳过慢查询采集，其他功能正常 |
| Web 服务端口被占用 | 记录 ERROR，提示用户更换端口 |

---

## 12. 安全考虑

- 数据库账号应使用**只读权限**账号
- 密码存储在本地 `config.yaml` 中，文件权限应设为仅当前用户可读
- 不向远程数据库写入任何数据
- Web 服务默认只绑定 `127.0.0.1`，不对外开放

---

## 13. 未来扩展（不在本版本）

- 多数据库实例支持
- 告警通知（邮件/钉钉/Webhook）
- 数据库存储历史数据（替代 JSON/CSV）
- 更丰富的图表和交互
- 数据库性能指标采集（连接数、QPS、TPS）
