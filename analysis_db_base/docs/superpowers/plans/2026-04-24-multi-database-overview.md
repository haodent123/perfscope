# MySQL 实例级多库监控 Implementation Plan

> **For Claude:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 将项目从单库监控扩展为 MySQL 实例级多库监控，新增实例总览页，单库详情页支持表列表分页。

**Architecture:** Collector 自动发现所有非系统库并为每个库生成独立 Snapshot；Web 层新增 `/` 实例总览页和 `/db/{db_name}` 单库详情页；所有 API 增加可选 `db` 参数支持多库切换。

**Tech Stack:** Python 3.12, FastAPI, Jinja2, Chart.js, PyMySQL, pytest

---

## Task 1: Collector 多库采集改造

**Files:**
- Modify: `core/collector.py`
- Test: `tests/test_collector.py`

**Step 1: Write the failing test**

```python
def test_collect_returns_multiple_snapshots(mock_connect):
    """When multiple databases exist, collect() should return a Snapshot per DB."""
    ...
```

**Step 2: Run test to verify it fails**

Run: `pytest tests/test_collector.py -v`
Expected: FAIL with `collect() returns 1 Snapshot but test expects list`

**Step 3: Implement minimal changes**

In `core/collector.py`:
1. 顶部新增 `SYSTEM_DATABASES = {"information_schema", "mysql", "performance_schema", "sys"}`
2. 新增 `_list_databases(self) -> list[str]` 方法，执行 `SHOW DATABASES`
3. 修改 `_build_table_stats_query(self, db_name: str) -> str` 增加 `db_name` 参数
4. 修改 `collect_table_stats(self, db_name: str)` 增加 `db_name` 参数
5. 修改 `collect(self) -> list[Snapshot]`：
   - 获取所有数据库列表
   - 排除系统库
   - 遍历每个库采集表数据
   - 为每个库创建一个 Snapshot
   - 返回 `list[Snapshot]`

**Step 4: Run tests to verify they pass**

Run: `pytest tests/test_collector.py -v`
Expected: PASS

**Step 5: Commit**

```bash
git add core/collector.py tests/test_collector.py
git commit -m "feat(collector): collect all databases, return list[Snapshot]"
```

---

## Task 2: Storage 批量保存

**Files:**
- Modify: `core/storage.py`
- Test: `tests/test_storage.py`

**Step 1: Write the failing test**

```python
def test_save_snapshots(temp_storage):
    snapshots = [
        Snapshot("2026-04-24T10:00:00", "db1", 100.0, [], []),
        Snapshot("2026-04-24T10:00:00", "db2", 200.0, [], []),
    ]
    temp_storage.save_snapshots(snapshots)
    assert len(temp_storage.list_snapshot_paths("db1")) == 1
    assert len(temp_storage.list_snapshot_paths("db2")) == 1
```

**Step 2: Run test to verify it fails**

Run: `pytest tests/test_storage.py::test_save_snapshots -v`
Expected: FAIL with `save_snapshots` not defined

**Step 3: Implement minimal changes**

In `core/storage.py`:
1. 新增 `save_snapshots(self, snapshots: list[Snapshot]) -> None`
2. 修改 `list_snapshot_paths(self, db_name: str | None = None)`：
   - `db_name` 为 `None` 时返回所有快照文件
   - `db_name` 有值时保持现有行为

**Step 4: Run tests to verify they pass**

Run: `pytest tests/test_storage.py -v`
Expected: PASS

**Step 5: Commit**

```bash
git add core/storage.py tests/test_storage.py
git commit -m "feat(storage): add save_snapshots and optional db_name filter"
```

---

## Task 3: Analyzer 实例级分析

**Files:**
- Modify: `core/analyzer.py`
- Test: `tests/test_analyzer.py`

**Step 1: Write the failing tests**

```python
def test_get_instance_summary(analyzer):
    ...

def test_list_database_summaries(analyzer):
    ...

def test_calculate_instance_trend(analyzer):
    ...
```

**Step 2: Run tests to verify they fail**

Run: `pytest tests/test_analyzer.py -v`
Expected: FAIL with methods not defined

**Step 3: Implement minimal changes**

In `core/analyzer.py`:
1. 新增 `get_instance_summary(self, all_snapshots: list[Snapshot]) -> dict`
   - 按 snapshot_id 分组，取最近一组快照
   - 汇总所有库的 total_size_mb, table_count, data_size_mb, index_size_mb
   - 计算 7d/30d 增长率
2. 新增 `list_database_summaries(self, all_snapshots: list[Snapshot]) -> list[dict]`
   - 取每个库的最新快照
   - 计算每个库的日/周/月增长
   - engine 取该库下最大表的引擎
3. 新增 `calculate_instance_trend(self, all_snapshots: list[Snapshot]) -> dict`
   - 按采集时间分组，合并所有库的 total_size_mb
   - 返回 `{"labels": [...], "data": [...]}`

**Step 4: Run tests to verify they pass**

Run: `pytest tests/test_analyzer.py -v`
Expected: PASS

**Step 5: Commit**

```bash
git add core/analyzer.py tests/test_analyzer.py
git commit -m "feat(analyzer): add instance-level summary, db list, and trend"
```

---

## Task 4: Web 路由改造

**Files:**
- Modify: `web/app.py`
- Test: `tests/test_web.py`

**Step 1: Write the failing tests**

```python
def test_api_overview(mock_deps):
    ...

def test_api_databases(mock_deps):
    ...

def test_db_dashboard_route(mock_deps):
    ...
```

**Step 2: Run tests to verify they fail**

Run: `pytest tests/test_web.py -v`
Expected: FAIL with routes not found

**Step 3: Implement minimal changes**

In `web/app.py`:
1. 修改所有现有路由，增加可选 `db: str | None = None` Query 参数
   - 如果 `db` 为 `None`，使用 `_get_config().database.database_name` 作为默认值
2. 新增路由：
   ```python
   @app.get("/", response_class=HTMLResponse)
   def overview(request: Request): ...

   @app.get("/api/overview")
   def api_overview(): ...

   @app.get("/api/databases")
   def api_databases(page: int = 1, page_size: int = 20): ...

   @app.get("/db/{db_name}", response_class=HTMLResponse)
   def db_dashboard(request: Request, db_name: str): ...
   ```

**Step 4: Run tests to verify they pass**

Run: `pytest tests/test_web.py -v`
Expected: PASS

**Step 5: Commit**

```bash
git add web/app.py tests/test_web.py
git commit -m "feat(web): add overview routes and db parameter to existing APIs"
```

---

## Task 5: 实例总览模板

**Files:**
- Create: `web/templates/overview.html`
- Modify: `web/app.py` (overview route)
- Test: `tests/test_web.py`

**Step 1: Write the failing test**

```python
def test_overview_html(mock_deps):
    ...
```

**Step 2: Run test to verify it fails**

Run: `pytest tests/test_web.py::test_overview_html -v`
Expected: FAIL with template not found

**Step 3: Implement minimal changes**

1. 创建 `web/templates/overview.html`：
   - 继承 `base.html`
   - 顶部汇总卡片（总大小、数据库数量、表总数量、增长率、数据/索引）
   - 中间图表区（增长趋势 line chart + 空间占比 doughnut chart）
   - 下方数据库详情表格（数据库名、引擎、表数量、数据大小、索引大小、总大小、日/周/月增长）
   - 数据库名带链接 `<a href="/db/{db_name}">{db_name}</a>`
   - 表格数据通过 `fetch('/api/databases')` 加载

2. 修改 `web/app.py` 的 `overview()` 路由，传入必要的模板数据

**Step 4: Run tests to verify they pass**

Run: `pytest tests/test_web.py -v`
Expected: PASS

**Step 5: Commit**

```bash
git add web/templates/overview.html web/app.py tests/test_web.py
git commit -m "feat(web): add instance overview template"
```

---

## Task 6: 单库表列表分页

**Files:**
- Modify: `web/app.py` (/api/tables 分页)
- Modify: `web/templates/dashboard.html` (分页 UI)
- Test: `tests/test_web.py`

**Step 1: Write the failing test**

```python
def test_tables_api_pagination(mock_deps):
    ...
```

**Step 2: Run test to verify it fails**

Run: `pytest tests/test_web.py::test_tables_api_pagination -v`
Expected: FAIL with pagination not supported

**Step 3: Implement minimal changes**

1. 修改 `web/app.py` `/api/tables`：
   - 增加 `page: int = Query(1, ge=1)` 和 `page_size: int = Query(20, ge=1, le=100)`
   - 返回格式改为：
     ```json
     {"tables": [...], "total": 505, "page": 1, "page_size": 20}
     ```
   - 分页逻辑：先排序再切片 `tables_data[(page-1)*page_size : page*page_size]`

2. 修改 `web/templates/dashboard.html`：
   - `loadTables()` 函数增加 `page` 参数
   - 表格底部增加分页控件（上一页/下一页/页码/总页数）
   - 支持 page_size 切换（10/20/50/100）

**Step 4: Run tests to verify they pass**

Run: `pytest tests/test_web.py -v`
Expected: PASS

**Step 5: Commit**

```bash
git add web/app.py web/templates/dashboard.html tests/test_web.py
git commit -m "feat(web): add pagination to table list API and dashboard"
```

---

## Task 7: CLI 适配

**Files:**
- Modify: `main.py`
- Modify: `core/config.py`
- Test: `tests/test_main.py`

**Step 1: Write the failing test**

```python
def test_run_collect_multiple_dbs(mock_load_config):
    ...
```

**Step 2: Run test to verify it fails**

Run: `pytest tests/test_main.py -v`
Expected: FAIL with `save_snapshot` not accepting list

**Step 3: Implement minimal changes**

1. 修改 `main.py`：
   - `run_collect()` → 适配 `list[Snapshot]`，遍历保存
   - `run_report()` → 调用 `Analyzer` 的实例级方法生成多库报告
   - `main()` → 新增 `--db` 参数

2. 修改 `core/config.py`：
   - `DatabaseConfig.database_name` 默认值改为 `""`
   - 新增 `exclude_databases: list[str] = field(default_factory=list)`

**Step 4: Run tests to verify they pass**

Run: `pytest tests/test_main.py tests/test_config.py -v`
Expected: PASS

**Step 5: Commit**

```bash
git add main.py core/config.py tests/test_main.py
git commit -m "feat(cli): adapt to list[Snapshot], add --db param and exclude_databases config"
```

---

## Task 8: Reporter 实例级报告

**Files:**
- Modify: `core/reporter.py`
- Test: `tests/test_reporter.py`

**Step 1: Write the failing test**

```python
def test_generate_instance_cli_report():
    ...
```

**Step 2: Run test to verify it fails**

Run: `pytest tests/test_reporter.py::test_generate_instance_cli_report -v`
Expected: FAIL with method not defined

**Step 3: Implement minimal changes**

In `core/reporter.py`：
1. 新增 `generate_instance_cli_report(self, instance_summary: dict, db_summaries: list[dict]) -> str`
   - 输出实例级汇总（总大小、库数量、表总数等）
   - 输出所有数据库列表及各自汇总

**Step 4: Run tests to verify they pass**

Run: `pytest tests/test_reporter.py -v`
Expected: PASS

**Step 5: Commit**

```bash
git add core/reporter.py tests/test_reporter.py
git commit -m "feat(reporter): add instance-level CLI report"
```

---

## Task 9: 全量回归测试

**Files:**
- Modify: `tests/test_integration.py`

**Step 1: Run全量测试**

```bash
pytest tests/ -v
```

**Step 2: 修复任何失败**

根据失败原因调整代码或测试。

**Step 3: Commit**

```bash
git add tests/test_integration.py
git commit -m "test: update integration tests for multi-db support"
```

---

## Task 10: 服务重启验证

**Step 1: 停止现有服务**

```bash
tasklist /FI "IMAGENAME eq python.exe"
taskkill /PID <pid> /F
```

**Step 2: 启动服务**

```bash
python main.py
```

**Step 3: 验证页面**

1. 访问 `http://127.0.0.1:8080/` → 实例总览页正常显示
2. 访问 `http://127.0.0.1:8080/db/aeo_smart` → 单库详情页正常显示
3. 表列表分页正常
4. POST `/api/collect` → 采集所有库成功
