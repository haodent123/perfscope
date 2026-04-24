# MySQL 实例级多库监控设计文档

**日期**: 2026-04-24  
**作者**: AI Agent  
**状态**: 待评审

---

## 1. 背景与目标

当前项目按单个数据库维度监控（`config.yaml` 中配置 `database_name`）。用户希望扩展为**监控同一 MySQL 实例下的所有数据库**，并新增实例总览页面作为入口，点击数据库名可跳转到单库详情页。

### 成功标准
- 自动采集 MySQL 实例中所有非系统库
- `/` 页面展示实例总览（汇总卡片 + 趋势图 + 数据库列表）
- 点击数据库列表中的库名跳转到单库详情 `/db/{db_name}`
- 单库详情页中的表列表支持分页
- 现有单库监控能力向后兼容

---

## 2. 架构设计

### 2.1 数据流

```
Collector.collect()
  → SHOW DATABASES 获取所有库列表（排除系统库）
  → 遍历每个库执行 information_schema.TABLES 查询
  → 返回 list[Snapshot]（每个库一个 Snapshot）
  → Storage.save_snapshots() 批量保存
  → data/history/{db_name}_{timestamp}.json
```

### 2.2 关键决策

**方案选择**: 方案 A（`collect()` 返回 `list[Snapshot]`，每个库独立文件）
- 改动最小，向后兼容旧快照
- 单库 / 多库无缝切换
- 无需修改 Snapshot 数据模型

---

## 3. 模块设计

### 3.1 Collector（`core/collector.py`）

**新增常量**:
```python
SYSTEM_DATABASES = {"information_schema", "mysql", "performance_schema", "sys"}
```

**新增方法**:
```python
def _list_databases(self) -> list[str]:
    """执行 SHOW DATABASES 返回所有数据库名列表。"""

def collect(self) -> list[Snapshot]:
    """采集所有非系统库，返回 Snapshot 列表。"""
```

**修改**:
- `_build_table_stats_query()` 增加可选的 `db_name` 参数
- `collect_table_stats()` 增加 `db_name` 参数
- `collect()` 改为遍历所有库，每个库生成一个 Snapshot
- 慢查询保持实例级采集（`performance_schema` 数据不区分库）

### 3.2 Storage（`core/storage.py`）

**新增方法**:
```python
def save_snapshots(self, snapshots: list[Snapshot]) -> None:
    """批量保存多个 Snapshot。"""

def list_all_snapshots(self) -> list[Snapshot]:
    """返回所有库的所有 Snapshot（不按 db_name 过滤）。"""
```

**修改**:
- `list_snapshot_paths()` 支持可选的 `db_name` 参数，`None` 时返回所有

### 3.3 Analyzer（`core/analyzer.py`）

**新增方法**:
```python
def get_instance_summary(self, all_snapshots: list[Snapshot]) -> dict:
    """返回实例级汇总数据：
    {
        "total_size_mb": float,
        "total_size_gb": float,
        "db_count": int,
        "total_table_count": int,
        "growth_7d_mb": float,
        "growth_30d_mb": float,
        "growth_30d_percent": float,
        "data_size_mb": float,
        "index_size_mb": float,
        "snapshot_time": str,
    }
    """

def list_database_summaries(self, all_snapshots: list[Snapshot]) -> list[dict]:
    """返回所有数据库的当前状态列表（用于表格展示）：
    [
        {
            "db_name": str,
            "engine": str,          # 该库下主表的引擎（取最大表）
            "table_count": int,
            "data_size_mb": float,
            "index_size_mb": float,
            "total_size_mb": float,
            "growth_1d_mb": float,
            "growth_7d_mb": float,
            "growth_30d_mb": float,
        },
        ...
    ]
    """

def calculate_instance_trend(self, all_snapshots: list[Snapshot]) -> dict:
    """返回实例级增长趋势（所有库合并）：
    {"labels": [...], "data": [...]}
    """
```

### 3.4 Reporter（`core/reporter.py`）

**新增方法**:
```python
def generate_instance_cli_report(self, instance_summary: dict, db_summaries: list[dict]) -> str:
    """生成实例级 CLI 报告（中文）。"""
```

### 3.5 Web 路由（`web/app.py`）

**新增路由**:
```python
@app.get("/", response_class=HTMLResponse)
def overview(request: Request):
    """实例总览页"""

@app.get("/api/overview")
def api_overview():
    """实例汇总数据 JSON"""

@app.get("/api/databases")
def api_databases():
    """所有数据库列表 JSON，支持分页参数 page / page_size"""

@app.get("/db/{db_name}", response_class=HTMLResponse)
def db_dashboard(request: Request, db_name: str):
    """单库详情页（迁移现有 dashboard.html）"""
```

**修改现有路由**:
- `/api/dashboard` → 增加可选 `?db=` 参数，不指定时返回默认库
- `/api/tables` → 增加可选 `?db=` 参数，增加 `page` / `page_size` 分页参数
- `/api/growth/top` → 增加可选 `?db=` 参数
- `/api/slow-queries` → 增加可选 `?db=` 参数
- `/api/archive-suggestions` → 增加可选 `?db=` 参数
- `/api/export` → 增加可选 `?db=` 参数

### 3.6 模板（`web/templates/`）

**新增** `overview.html`：
- 继承 `base.html`
- 布局参考用户提供的图片：
  1. 顶部汇总卡片（总大小、数据库数量、表总数量、增长率日/周/年、数据/索引）
  2. 中间图表区（增长趋势 + 空间占比）
  3. 下方数据库详情表格（数据库名、引擎、表数量、数据大小、索引大小、总大小、日增长、周增长、月增长）
- 数据库名列带链接：`/db/{db_name}`
- 表格支持前端分页或后端分页

**修改** `dashboard.html`：
- 表详情区域增加分页组件
- `loadTables()` 函数增加 `page` / `page_size` 参数
- 分页按钮（上一页/下一页/页码）

### 3.7 CLI（`main.py`）

**修改**:
- `run_collect()` → 适配 `list[Snapshot]`
- `run_report()` → 输出实例级多库报告
- `run_web()` → 保持不变

**新增参数**:
```python
parser.add_argument("--db", help="指定单个数据库采集（默认采集所有库）")
```

---

## 4. 分页设计

### 4.1 数据库列表分页（实例总览页）

**后端分页**:
- `/api/databases?page=1&page_size=20`
- 返回格式：
```json
{
  "databases": [...],
  "total": 100,
  "page": 1,
  "page_size": 20
}
```

### 4.2 单库表列表分页（单库详情页）

**后端分页**:
- `/api/tables?db=aeo_smart&page=1&page_size=20`
- 返回格式：
```json
{
  "tables": [...],
  "total": 505,
  "page": 1,
  "page_size": 20
}
```

**前端交互**:
- 分页控件固定在表格底部
- 支持跳转页码输入框
- 切换 page_size（10/20/50/100）

---

## 5. Config 变更

```yaml
database:
  host: "192.168.1.153"
  port: 3306
  username: "root"
  password: "ld123123#"
  database_name: ""           # 改为可选，为空时采集所有库
  exclude_databases: []      # 新增：显式排除的库列表
```

- `database_name` 为空字符串时，自动采集所有非系统库
- `database_name` 有值时，保持现有单库行为（向后兼容）
- `exclude_databases` 用于排除某些用户库（如测试库）

---

## 6. 路由映射

| 页面 | 路由 | 说明 |
|---|---|---|
| 实例总览 | `/` | 新页面，所有库汇总 |
| 单库详情 | `/db/{db_name}` | 现有首页迁移至此 |
| 实例 API | `/api/overview` | 实例汇总 JSON |
| 数据库列表 API | `/api/databases` | 所有库列表 JSON |
| 单库 API | `/api/dashboard?db={name}` | 现有 API 增加 db 参数 |

---

## 7. 测试策略

- `test_collector.py`：测试多库采集、系统库排除
- `test_analyzer.py`：测试实例级汇总、数据库列表
- `test_web.py`：测试 `/api/overview`, `/api/databases`, `/db/{db_name}`
- `test_storage.py`：测试批量保存、list_all_snapshots

---

## 8. 遗留问题

- 快照文件命名保持 `{db_name}_{timestamp}.json`，当库数量很多时文件数会增加
- 实例级慢查询仍按实例聚合，不区分具体库
- 归档建议仍按单库计算
