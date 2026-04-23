# MySQL 数据库增长监控分析工具 - 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 构建一个本地部署的 MySQL 数据库增长监控分析工具，支持命令行报告输出和 Web 仪表盘查看。

**Architecture:** Python 模块化架构，core 包负责数据采集/存储/分析，web 包提供 FastAPI 服务，APScheduler 负责定时调度。历史数据用 JSON 文件存储，前端用纯 HTML + Chart.js。

**Tech Stack:** Python 3.10+, FastAPI, Uvicorn, PyMySQL, APScheduler, Pandas, OpenPyXL, PyYAML

---

## 文件结构

```
mysql-growth-monitor/
├── main.py                      # 主入口，CLI 参数解析
├── config.yaml                  # 用户配置文件
├── requirements.txt             # Python 依赖
├── README.md                    # 使用说明
├── core/
│   ├── __init__.py
│   ├── models.py                # 数据模型 (dataclasses: Snapshot, TableStats, SlowQuery)
│   ├── config.py                # 配置管理（读取 YAML，提供全局配置访问）
│   ├── logger.py                # 日志配置（文件轮询 + 控制台）
│   ├── collector.py             # 数据采集引擎（连接 MySQL，执行查询）
│   ├── storage.py               # 历史数据存储（JSON 读写、增量检测、保留策略）
│   ├── analyzer.py              # 分析引擎（环比/同比、TOP N、归档建议、慢查询关联）
│   ├── reporter.py              # 报告生成（CLI 文本渲染、Excel/CSV 导出）
│   └── scheduler.py             # 定时调度（APScheduler 封装）
├── web/
│   ├── __init__.py
│   ├── app.py                   # FastAPI 应用、路由定义
│   └── templates/
│       ├── base.html            # 基础模板（布局、导航）
│       └── dashboard.html       # 仪表盘页面（Chart.js 图表、表格、Tab）
├── data/
│   ├── history/                 # 历史快照 JSON 文件（运行时创建）
│   └── reports/                 # 导出的报告文件（运行时创建）
├── logs/                        # 运行日志（运行时创建）
└── tests/
    ├── __init__.py
    ├── conftest.py              # pytest 共享 fixtures
    ├── test_models.py           # 模型序列化/反序列化测试
    ├── test_config.py           # 配置加载测试
    ├── test_collector.py        # 采集逻辑测试（mock MySQL）
    ├── test_storage.py          # 存储读写/增量/保留策略测试
    ├── test_analyzer.py         # 分析算法测试
    ├── test_reporter.py         # 报告生成测试
    └── test_web.py              # Web API 测试
```

---

## Task 1: 项目初始化和依赖配置

**Files:**
- Create: `requirements.txt`
- Create: `config.yaml`
- Create: `.gitignore`
- Create: `tests/__init__.py`
- Create: `core/__init__.py`
- Create: `web/__init__.py`

- [ ] **Step 1: 创建 requirements.txt**

```text
fastapi>=0.104.0
uvicorn>=0.24.0
pymysql>=1.1.0
apscheduler>=3.10.0
pandas>=2.0.0
openpyxl>=3.1.0
pyyaml>=6.0.1
pytest>=7.4.0
pytest-asyncio>=0.21.0
httpx>=0.25.0
```

- [ ] **Step 2: 创建默认 config.yaml**

```yaml
# 数据库连接配置（用户需修改）
database:
  host: "rm-xxxx.mysql.rds.aliyuncs.com"
  port: 3306
  username: "readonly_user"
  password: "your_password"
  database_name: "your_database"

# 定时调度配置
scheduler:
  enabled: true
  cron: "0 2 * * *"

# 历史数据存储配置
storage:
  history_dir: "./data/history"
  retention_days: 90

# 分析配置
analysis:
  top_n: 10
  archive_threshold_gb: 10.0
  archive_growth_threshold_gb: 1.0

# 慢查询配置
slow_query:
  enabled: true
  threshold_seconds: 1.0
  top_n: 20

# 报告导出配置
export:
  output_dir: "./data/reports"
  formats: ["excel", "csv"]

# 日志配置
logging:
  level: "INFO"
  file: "./logs/app.log"
  max_size_mb: 10
  backup_count: 5
```

- [ ] **Step 3: 创建 .gitignore**

```text
__pycache__/
*.pyc
*.pyo
*.egg-info/
.env
.venv/
venv/
data/
logs/
*.log
.pytest_cache/
```

- [ ] **Step 4: 创建空 __init__.py 文件**

创建 `core/__init__.py`、`web/__init__.py`、`tests/__init__.py` 三个空文件。

- [ ] **Step 5: 安装依赖并验证**

```bash
pip install -r requirements.txt
python -c "import fastapi, pymysql, apscheduler, pandas, yaml; print('All dependencies OK')"
```

Expected output: `All dependencies OK`

- [ ] **Step 6: Commit**

```bash
git add requirements.txt config.yaml .gitignore core/__init__.py web/__init__.py tests/__init__.py
git commit -m "chore: initialize project structure and dependencies"
```

---

## Task 2: 数据模型 (core/models.py)

**Files:**
- Create: `core/models.py`
- Create: `tests/test_models.py`

- [ ] **Step 1: 编写测试 test_models.py**

```python
import json
from datetime import datetime
from core.models import TableStats, SlowQuery, Snapshot


def test_table_stats_serialization():
    stats = TableStats(
        table_name="orders",
        engine="InnoDB",
        row_count=15000000,
        data_size_mb=20480.0,
        index_size_mb=5120.0,
        total_size_mb=25600.0
    )
    data = stats.to_dict()
    assert data["table_name"] == "orders"
    assert data["row_count"] == 15000000

    restored = TableStats.from_dict(data)
    assert restored.table_name == "orders"
    assert restored.total_size_mb == 25600.0


def test_snapshot_serialization():
    snapshot = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="mydb",
        total_size_mb=40960.0,
        tables=[
            TableStats("orders", "InnoDB", 15000000, 20480.0, 5120.0, 25600.0)
        ],
        slow_queries=[
            SlowQuery("abc123", "SELECT * FROM orders", 125, 2.5, 8.3)
        ]
    )
    data = snapshot.to_dict()
    assert data["db_name"] == "mydb"
    assert len(data["tables"]) == 1
    assert len(data["slow_queries"]) == 1

    restored = Snapshot.from_dict(data)
    assert restored.db_name == "mydb"
    assert restored.tables[0].table_name == "orders"
    assert restored.slow_queries[0].count == 125


def test_snapshot_to_json():
    snapshot = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="mydb",
        total_size_mb=40960.0,
        tables=[],
        slow_queries=[]
    )
    json_str = snapshot.to_json()
    assert "mydb" in json_str

    restored = Snapshot.from_json(json_str)
    assert restored.db_name == "mydb"
```

- [ ] **Step 2: 运行测试确认失败**

```bash
pytest tests/test_models.py -v
```

Expected: 3 FAILs (ModuleNotFoundError or ImportError)

- [ ] **Step 3: 实现 core/models.py**

```python
"""数据模型定义"""
from __future__ import annotations

import json
from dataclasses import asdict, dataclass, field
from typing import Any


@dataclass
class TableStats:
    table_name: str
    engine: str
    row_count: int
    data_size_mb: float
    index_size_mb: float
    total_size_mb: float

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> TableStats:
        return cls(**data)


@dataclass
class SlowQuery:
    digest: str
    query_sample: str
    count: int
    avg_time_sec: float
    max_time_sec: float

    def to_dict(self) -> dict[str, Any]:
        return asdict(self)

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> SlowQuery:
        return cls(**data)


@dataclass
class Snapshot:
    snapshot_id: str
    db_name: str
    total_size_mb: float
    tables: list[TableStats]
    slow_queries: list[SlowQuery]

    def to_dict(self) -> dict[str, Any]:
        return {
            "snapshot_id": self.snapshot_id,
            "db_name": self.db_name,
            "total_size_mb": self.total_size_mb,
            "tables": [t.to_dict() for t in self.tables],
            "slow_queries": [q.to_dict() for q in self.slow_queries],
        }

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> Snapshot:
        return cls(
            snapshot_id=data["snapshot_id"],
            db_name=data["db_name"],
            total_size_mb=data["total_size_mb"],
            tables=[TableStats.from_dict(t) for t in data["tables"]],
            slow_queries=[SlowQuery.from_dict(q) for q in data["slow_queries"]],
        )

    def to_json(self) -> str:
        return json.dumps(self.to_dict(), indent=2, ensure_ascii=False)

    @classmethod
    def from_json(cls, json_str: str) -> Snapshot:
        return cls.from_dict(json.loads(json_str))
```

- [ ] **Step 4: 运行测试确认通过**

```bash
pytest tests/test_models.py -v
```

Expected: 3 PASS

- [ ] **Step 5: Commit**

```bash
git add core/models.py tests/test_models.py
git commit -m "feat: add data models (TableStats, SlowQuery, Snapshot)"
```

---

## Task 3: 配置模块 (core/config.py)

**Files:**
- Create: `core/config.py`
- Create: `tests/test_config.py`

- [ ] **Step 1: 编写测试 test_config.py**

```python
import os
import tempfile

import pytest

from core.config import Config, load_config


@pytest.fixture
def sample_config_file():
    content = """
database:
  host: "test.mysql.com"
  port: 3306
  username: "testuser"
  password: "testpass"
  database_name: "testdb"
scheduler:
  enabled: true
  cron: "0 2 * * *"
storage:
  history_dir: "./test_data/history"
  retention_days: 30
analysis:
  top_n: 5
  archive_threshold_gb: 5.0
  archive_growth_threshold_gb: 0.5
slow_query:
  enabled: true
  threshold_seconds: 2.0
  top_n: 10
export:
  output_dir: "./test_data/reports"
  formats: ["excel"]
logging:
  level: "DEBUG"
  file: "./test_logs/app.log"
  max_size_mb: 5
  backup_count: 3
"""
    with tempfile.NamedTemporaryFile(mode="w", suffix=".yaml", delete=False) as f:
        f.write(content)
        path = f.name
    yield path
    os.unlink(path)


def test_load_config(sample_config_file):
    config = load_config(sample_config_file)
    assert config.database.host == "test.mysql.com"
    assert config.database.port == 3306
    assert config.scheduler.cron == "0 2 * * *"
    assert config.storage.retention_days == 30
    assert config.analysis.top_n == 5
    assert config.logging.level == "DEBUG"


def test_config_default_values():
    """测试默认值"""
    config = Config()
    assert config.database.port == 3306
    assert config.scheduler.enabled is True
    assert config.storage.retention_days == 90


def test_load_config_file_not_found():
    with pytest.raises(FileNotFoundError):
        load_config("/nonexistent/path/config.yaml")
```

- [ ] **Step 2: 运行测试确认失败**

```bash
pytest tests/test_config.py -v
```

Expected: 3 FAILs

- [ ] **Step 3: 实现 core/config.py**

```python
"""配置管理模块"""
from __future__ import annotations

from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

import yaml


@dataclass
class DatabaseConfig:
    host: str = "localhost"
    port: int = 3306
    username: str = ""
    password: str = ""
    database_name: str = ""


@dataclass
class SchedulerConfig:
    enabled: bool = True
    cron: str = "0 2 * * *"


@dataclass
class StorageConfig:
    history_dir: str = "./data/history"
    retention_days: int = 90


@dataclass
class AnalysisConfig:
    top_n: int = 10
    archive_threshold_gb: float = 10.0
    archive_growth_threshold_gb: float = 1.0


@dataclass
class SlowQueryConfig:
    enabled: bool = True
    threshold_seconds: float = 1.0
    top_n: int = 20


@dataclass
class ExportConfig:
    output_dir: str = "./data/reports"
    formats: list[str] = field(default_factory=lambda: ["excel", "csv"])


@dataclass
class LoggingConfig:
    level: str = "INFO"
    file: str = "./logs/app.log"
    max_size_mb: int = 10
    backup_count: int = 5


@dataclass
class Config:
    database: DatabaseConfig = field(default_factory=DatabaseConfig)
    scheduler: SchedulerConfig = field(default_factory=SchedulerConfig)
    storage: StorageConfig = field(default_factory=StorageConfig)
    analysis: AnalysisConfig = field(default_factory=AnalysisConfig)
    slow_query: SlowQueryConfig = field(default_factory=SlowQueryConfig)
    export: ExportConfig = field(default_factory=ExportConfig)
    logging: LoggingConfig = field(default_factory=LoggingConfig)

    @classmethod
    def from_dict(cls, data: dict[str, Any]) -> Config:
        return cls(
            database=DatabaseConfig(**data.get("database", {})),
            scheduler=SchedulerConfig(**data.get("scheduler", {})),
            storage=StorageConfig(**data.get("storage", {})),
            analysis=AnalysisConfig(**data.get("analysis", {})),
            slow_query=SlowQueryConfig(**data.get("slow_query", {})),
            export=ExportConfig(**data.get("export", {})),
            logging=LoggingConfig(**data.get("logging", {})),
        )


def load_config(path: str = "config.yaml") -> Config:
    config_path = Path(path)
    if not config_path.exists():
        raise FileNotFoundError(f"Config file not found: {path}")

    with open(config_path, "r", encoding="utf-8") as f:
        data = yaml.safe_load(f)

    return Config.from_dict(data or {})
```

- [ ] **Step 4: 运行测试确认通过**

```bash
pytest tests/test_config.py -v
```

Expected: 3 PASS

- [ ] **Step 5: Commit**

```bash
git add core/config.py tests/test_config.py
git commit -m "feat: add configuration management module"
```

---

## Task 4: 日志模块 (core/logger.py)

**Files:**
- Create: `core/logger.py`
- Modify: `tests/conftest.py` (创建)

- [ ] **Step 1: 实现 core/logger.py**

```python
"""日志配置模块"""
from __future__ import annotations

import logging
import sys
from logging.handlers import RotatingFileHandler
from pathlib import Path

from core.config import Config


def setup_logging(config: Config | None = None) -> logging.Logger:
    """配置并返回应用日志记录器"""
    if config is None:
        config = Config()

    logger = logging.getLogger("mysql_growth_monitor")
    logger.setLevel(getattr(logging, config.logging.level.upper(), logging.INFO))

    # 避免重复添加 handler
    if logger.handlers:
        return logger

    formatter = logging.Formatter(
        "%(asctime)s - %(name)s - %(levelname)s - %(message)s"
    )

    # 控制台 handler
    console_handler = logging.StreamHandler(sys.stdout)
    console_handler.setLevel(logging.INFO)
    console_handler.setFormatter(formatter)
    logger.addHandler(console_handler)

    # 文件 handler（带轮询）
    log_path = Path(config.logging.file)
    log_path.parent.mkdir(parents=True, exist_ok=True)

    file_handler = RotatingFileHandler(
        log_path,
        maxBytes=config.logging.max_size_mb * 1024 * 1024,
        backupCount=config.logging.backup_count,
        encoding="utf-8",
    )
    file_handler.setLevel(getattr(logging, config.logging.level.upper(), logging.INFO))
    file_handler.setFormatter(formatter)
    logger.addHandler(file_handler)

    return logger


def get_logger() -> logging.Logger:
    """获取已配置的日志记录器"""
    return logging.getLogger("mysql_growth_monitor")
```

- [ ] **Step 2: 创建 tests/conftest.py**

```python
"""pytest 共享 fixtures"""
import pytest

from core.config import Config


@pytest.fixture
def test_config():
    return Config(
        database={"host": "test.mysql.com", "port": 3306, "username": "test", "password": "test", "database_name": "testdb"},
        storage={"history_dir": "./test_data/history", "retention_days": 30},
        logging={"level": "DEBUG", "file": "./test_logs/app.log", "max_size_mb": 1, "backup_count": 1},
    )
```

- [ ] **Step 3: 编写测试 test_logger.py（内联到 conftest 验证）**

创建 `tests/test_logger.py`：

```python
import logging

from core.config import Config
from core.logger import setup_logging


def test_setup_logging():
    config = Config(
        logging={"level": "DEBUG", "file": "./test_logs/test.log", "max_size_mb": 1, "backup_count": 1}
    )
    logger = setup_logging(config)
    assert logger.name == "mysql_growth_monitor"
    assert logger.level == logging.DEBUG
    assert len(logger.handlers) >= 2  # 控制台 + 文件
```

- [ ] **Step 4: 运行测试**

```bash
pytest tests/test_logger.py -v
```

Expected: 1 PASS

- [ ] **Step 5: Commit**

```bash
git add core/logger.py tests/conftest.py tests/test_logger.py
git commit -m "feat: add logging module with rotation"
```

---

## Task 5: 存储模块 - 基础读写 (core/storage.py)

**Files:**
- Create: `core/storage.py`
- Create: `tests/test_storage.py`

- [ ] **Step 1: 编写测试 test_storage.py**

```python
import json
import os
import tempfile
from datetime import datetime

import pytest

from core.models import Snapshot, TableStats
from core.storage import Storage


@pytest.fixture
def temp_storage():
    with tempfile.TemporaryDirectory() as tmpdir:
        storage = Storage(history_dir=tmpdir, retention_days=30)
        yield storage


def test_save_and_load_snapshot(temp_storage):
    snapshot = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=100.0,
        tables=[TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0)],
        slow_queries=[]
    )
    temp_storage.save_snapshot(snapshot)

    loaded = temp_storage.load_latest_snapshot("testdb")
    assert loaded is not None
    assert loaded.db_name == "testdb"
    assert loaded.total_size_mb == 100.0
    assert len(loaded.tables) == 1
    assert loaded.tables[0].table_name == "orders"


def test_list_snapshots(temp_storage):
    for i in range(3):
        snapshot = Snapshot(
            snapshot_id=f"2026-04-{20+i}T10:00:00",
            db_name="testdb",
            total_size_mb=100.0 + i * 10,
            tables=[],
            slow_queries=[]
        )
        temp_storage.save_snapshot(snapshot)

    snapshots = temp_storage.list_snapshots("testdb")
    assert len(snapshots) == 3
    assert snapshots[0].snapshot_id == "2026-04-22T10:00:00"  # 最新的在前面


def test_load_nonexistent_snapshot(temp_storage):
    result = temp_storage.load_latest_snapshot("nonexistent")
    assert result is None


def test_load_snapshot_by_date(temp_storage):
    snapshot = Snapshot(
        snapshot_id="2026-04-20T10:00:00",
        db_name="testdb",
        total_size_mb=100.0,
        tables=[],
        slow_queries=[]
    )
    temp_storage.save_snapshot(snapshot)

    loaded = temp_storage.load_snapshot_by_date("testdb", "2026-04-20")
    assert loaded is not None
    assert loaded.snapshot_id == "2026-04-20T10:00:00"


def test_retention_cleanup(temp_storage):
    # 创建一些旧快照
    for i in range(5):
        snapshot = Snapshot(
            snapshot_id=f"2026-03-{10+i}T10:00:00",
            db_name="testdb",
            total_size_mb=100.0,
            tables=[],
            slow_queries=[]
        )
        temp_storage.save_snapshot(snapshot)

    # 执行清理
    temp_storage.cleanup_old_snapshots("testdb")

    # 由于这些快照都很旧（超过30天），应该被清理
    snapshots = temp_storage.list_snapshots("testdb")
    assert len(snapshots) == 0
```

- [ ] **Step 2: 运行测试确认失败**

```bash
pytest tests/test_storage.py -v
```

Expected: 5 FAILs

- [ ] **Step 3: 实现 core/storage.py**

```python
"""历史数据存储模块"""
from __future__ import annotations

import json
import os
from datetime import datetime, timedelta
from pathlib import Path

from core.models import Snapshot


class Storage:
    def __init__(self, history_dir: str = "./data/history", retention_days: int = 90):
        self.history_dir = Path(history_dir)
        self.retention_days = retention_days
        self.history_dir.mkdir(parents=True, exist_ok=True)

    def _get_snapshot_path(self, db_name: str, snapshot_id: str) -> Path:
        """生成快照文件路径"""
        safe_id = snapshot_id.replace(":", "")
        return self.history_dir / f"{db_name}_{safe_id}.json"

    def save_snapshot(self, snapshot: Snapshot) -> None:
        """保存快照到 JSON 文件"""
        path = self._get_snapshot_path(snapshot.db_name, snapshot.snapshot_id)
        with open(path, "w", encoding="utf-8") as f:
            f.write(snapshot.to_json())

    def load_snapshot(self, path: Path) -> Snapshot | None:
        """从文件路径加载快照"""
        if not path.exists():
            return None
        try:
            with open(path, "r", encoding="utf-8") as f:
                return Snapshot.from_json(f.read())
        except (json.JSONDecodeError, KeyError):
            return None

    def load_latest_snapshot(self, db_name: str) -> Snapshot | None:
        """加载指定数据库的最新快照"""
        snapshots = self.list_snapshot_paths(db_name)
        if not snapshots:
            return None
        return self.load_snapshot(snapshots[0])

    def load_snapshot_by_date(self, db_name: str, date_str: str) -> Snapshot | None:
        """按日期加载快照（date_str 格式: YYYY-MM-DD）"""
        for path in self.list_snapshot_paths(db_name):
            snapshot = self.load_snapshot(path)
            if snapshot and snapshot.snapshot_id.startswith(date_str):
                return snapshot
        return None

    def list_snapshot_paths(self, db_name: str) -> list[Path]:
        """列出指定数据库的所有快照文件路径，按时间倒序"""
        pattern = f"{db_name}_*.json"
        paths = sorted(
            self.history_dir.glob(pattern),
            key=lambda p: p.stat().st_mtime,
            reverse=True
        )
        return paths

    def list_snapshots(self, db_name: str) -> list[Snapshot]:
        """列出指定数据库的所有快照对象，按时间倒序"""
        snapshots = []
        for path in self.list_snapshot_paths(db_name):
            snapshot = self.load_snapshot(path)
            if snapshot:
                snapshots.append(snapshot)
        return snapshots

    def cleanup_old_snapshots(self, db_name: str) -> int:
        """清理超过保留期限的旧快照，返回删除的文件数"""
        cutoff = datetime.now() - timedelta(days=self.retention_days)
        deleted = 0

        for path in self.list_snapshot_paths(db_name):
            mtime = datetime.fromtimestamp(path.stat().st_mtime)
            if mtime < cutoff:
                path.unlink()
                deleted += 1

        return deleted

    def get_changed_tables(
        self,
        current: Snapshot,
        previous: Snapshot | None,
        size_threshold_mb: float = 1.0,
        row_threshold: int = 1000
    ) -> list[str]:
        """
        对比两个快照，返回变化超过阈值的表名列表。
        如果 previous 为 None，返回所有表名。
        """
        if previous is None:
            return [t.table_name for t in current.tables]

        prev_map = {t.table_name: t for t in previous.tables}
        changed = []

        for curr_table in current.tables:
            prev_table = prev_map.get(curr_table.table_name)
            if prev_table is None:
                # 新增表
                changed.append(curr_table.table_name)
            elif (
                abs(curr_table.total_size_mb - prev_table.total_size_mb) > size_threshold_mb
                or abs(curr_table.row_count - prev_table.row_count) > row_threshold
            ):
                changed.append(curr_table.table_name)

        # 被删除的表
        curr_names = {t.table_name for t in current.tables}
        for prev_name in prev_map:
            if prev_name not in curr_names:
                changed.append(prev_name)

        return changed
```

- [ ] **Step 4: 运行测试确认通过**

```bash
pytest tests/test_storage.py -v
```

Expected: 5 PASS

- [ ] **Step 5: Commit**

```bash
git add core/storage.py tests/test_storage.py
git commit -m "feat: add storage module with JSON persistence and retention"
```

---

## Task 6: 采集模块 (core/collector.py)

**Files:**
- Create: `core/collector.py`
- Create: `tests/test_collector.py`

- [ ] **Step 1: 编写测试 test_collector.py**

```python
from unittest.mock import MagicMock, patch

import pytest

from core.collector import Collector
from core.config import Config


@pytest.fixture
def collector():
    config = Config(
        database={
            "host": "test.mysql.com",
            "port": 3306,
            "username": "testuser",
            "password": "testpass",
            "database_name": "testdb"
        }
    )
    return Collector(config)


def test_build_table_stats_query(collector):
    query = collector._build_table_stats_query()
    assert "information_schema.TABLES" in query
    assert "testdb" in query


def test_build_slow_query(collector):
    query = collector._build_slow_query(threshold_seconds=1.0)
    assert "performance_schema.events_statements_summary_by_digest" in query
    assert "AVG_TIMER_WAIT" in query


@patch("core.collector.pymysql.connect")
def test_connect(mock_connect, collector):
    mock_conn = MagicMock()
    mock_connect.return_value = mock_conn

    conn = collector.connect()
    assert conn is not None
    mock_connect.assert_called_once_with(
        host="test.mysql.com",
        port=3306,
        user="testuser",
        password="testpass",
        database="information_schema",
        charset="utf8mb4",
        cursorclass=collector._get_cursor_class(),
    )


@patch("core.collector.pymysql.connect")
def test_collect_table_stats(mock_connect, collector):
    mock_conn = MagicMock()
    mock_cursor = MagicMock()
    mock_cursor.fetchall.return_value = [
        {
            "table_name": "orders",
            "engine": "InnoDB",
            "table_rows": 15000000,
            "data_length": 21474836480,
            "index_length": 5368709120,
        },
        {
            "table_name": "users",
            "engine": "InnoDB",
            "table_rows": 1000000,
            "data_length": 1073741824,
            "index_length": 268435456,
        },
    ]
    mock_conn.__enter__ = MagicMock(return_value=mock_conn)
    mock_conn.__exit__ = MagicMock(return_value=False)
    mock_conn.cursor.return_value.__enter__ = MagicMock(return_value=mock_cursor)
    mock_conn.cursor.return_value.__exit__ = MagicMock(return_value=False)
    mock_connect.return_value = mock_conn

    stats = collector.collect_table_stats()
    assert len(stats) == 2
    assert stats[0].table_name == "orders"
    assert stats[0].data_size_mb == 20480.0  # 21474836480 / 1024 / 1024
    assert stats[0].index_size_mb == 5120.0
    assert stats[0].total_size_mb == 25600.0


@patch("core.collector.pymysql.connect")
def test_collect_slow_queries(mock_connect, collector):
    mock_conn = MagicMock()
    mock_cursor = MagicMock()
    mock_cursor.fetchall.return_value = [
        {
            "digest": "abc123",
            "digest_text": "SELECT * FROM `orders` WHERE `id` = ?",
            "count_star": 125,
            "avg_timer_wait": 2500000000000,  # 2.5 seconds in picoseconds
            "max_timer_wait": 8300000000000,
        }
    ]
    mock_conn.__enter__ = MagicMock(return_value=mock_conn)
    mock_conn.__exit__ = MagicMock(return_value=False)
    mock_conn.cursor.return_value.__enter__ = MagicMock(return_value=mock_cursor)
    mock_conn.cursor.return_value.__exit__ = MagicMock(return_value=False)
    mock_connect.return_value = mock_conn

    queries = collector.collect_slow_queries(threshold_seconds=1.0)
    assert len(queries) == 1
    assert queries[0].digest == "abc123"
    assert queries[0].avg_time_sec == 2.5
    assert queries[0].count == 125
```

- [ ] **Step 2: 运行测试确认失败**

```bash
pytest tests/test_collector.py -v
```

Expected: 5 FAILs

- [ ] **Step 3: 实现 core/collector.py**

```python
"""数据采集引擎"""
from __future__ import annotations

from datetime import datetime

import pymysql
from pymysql.cursors import DictCursor

from core.config import Config
from core.logger import get_logger
from core.models import SlowQuery, Snapshot, TableStats


class Collector:
    def __init__(self, config: Config):
        self.config = config
        self.logger = get_logger()

    def _get_cursor_class(self):
        return DictCursor

    def connect(self):
        """建立到远程 MySQL 的连接"""
        self.logger.info(
            f"Connecting to MySQL: {self.config.database.host}:{self.config.database.port}"
        )
        return pymysql.connect(
            host=self.config.database.host,
            port=self.config.database.port,
            user=self.config.database.username,
            password=self.config.database.password,
            database="information_schema",
            charset="utf8mb4",
            cursorclass=self._get_cursor_class(),
        )

    def _build_table_stats_query(self) -> str:
        return """
            SELECT
                table_name AS table_name,
                engine AS engine,
                table_rows AS table_rows,
                data_length AS data_length,
                index_length AS index_length
            FROM information_schema.TABLES
            WHERE table_schema = %s
            ORDER BY (data_length + index_length) DESC
        """

    def _build_slow_query(self, threshold_seconds: float) -> str:
        return """
            SELECT
                digest AS digest,
                digest_text AS digest_text,
                count_star AS count_star,
                avg_timer_wait AS avg_timer_wait,
                max_timer_wait AS max_timer_wait
            FROM performance_schema.events_statements_summary_by_digest
            WHERE avg_timer_wait > %s
            ORDER BY count_star DESC
            LIMIT %s
        """

    def collect_table_stats(self) -> list[TableStats]:
        """采集所有表的统计信息"""
        stats = []
        try:
            with self.connect() as conn:
                with conn.cursor() as cursor:
                    query = self._build_table_stats_query()
                    cursor.execute(query, (self.config.database.database_name,))
                    rows = cursor.fetchall()

                    for row in rows:
                        data_size_mb = row["data_length"] / (1024 * 1024)
                        index_size_mb = row["index_length"] / (1024 * 1024)
                        stats.append(TableStats(
                            table_name=row["table_name"],
                            engine=row["engine"] or "Unknown",
                            row_count=row["table_rows"] or 0,
                            data_size_mb=round(data_size_mb, 2),
                            index_size_mb=round(index_size_mb, 2),
                            total_size_mb=round(data_size_mb + index_size_mb, 2),
                        ))

            self.logger.info(f"Collected stats for {len(stats)} tables")
            return stats

        except pymysql.Error as e:
            self.logger.error(f"Failed to collect table stats: {e}")
            raise

    def collect_slow_queries(self, threshold_seconds: float, top_n: int = 20) -> list[SlowQuery]:
        """采集慢查询信息"""
        queries = []
        try:
            with self.connect() as conn:
                with conn.cursor() as cursor:
                    query = self._build_slow_query(threshold_seconds)
                    # MySQL performance_schema timer wait is in picoseconds
                    threshold_ps = int(threshold_seconds * 1e12)
                    cursor.execute(query, (threshold_ps, top_n))
                    rows = cursor.fetchall()

                    for row in rows:
                        queries.append(SlowQuery(
                            digest=row["digest"] or "",
                            query_sample=row["digest_text"] or "",
                            count=row["count_star"] or 0,
                            avg_time_sec=round((row["avg_timer_wait"] or 0) / 1e12, 2),
                            max_time_sec=round((row["max_timer_wait"] or 0) / 1e12, 2),
                        ))

            self.logger.info(f"Collected {len(queries)} slow queries")
            return queries

        except pymysql.Error as e:
            self.logger.error(f"Failed to collect slow queries: {e}")
            return []  # 慢查询失败不应阻断主流程

    def collect(self) -> Snapshot:
        """执行完整采集，返回快照"""
        now = datetime.now().strftime("%Y-%m-%dT%H:%M:%S")
        self.logger.info(f"Starting collection at {now}")

        tables = self.collect_table_stats()
        total_size_mb = sum(t.total_size_mb for t in tables)

        slow_queries = []
        if self.config.slow_query.enabled:
            slow_queries = self.collect_slow_queries(
                threshold_seconds=self.config.slow_query.threshold_seconds,
                top_n=self.config.slow_query.top_n,
            )

        snapshot = Snapshot(
            snapshot_id=now,
            db_name=self.config.database.database_name,
            total_size_mb=round(total_size_mb, 2),
            tables=tables,
            slow_queries=slow_queries,
        )

        self.logger.info(
            f"Collection complete: {len(tables)} tables, total {total_size_mb:.2f} MB"
        )
        return snapshot
```

- [ ] **Step 4: 运行测试确认通过**

```bash
pytest tests/test_collector.py -v
```

Expected: 5 PASS

- [ ] **Step 5: Commit**

```bash
git add core/collector.py tests/test_collector.py
git commit -m "feat: add MySQL data collector module"
```

---

## Task 7: 分析模块 (core/analyzer.py)

**Files:**
- Create: `core/analyzer.py`
- Create: `tests/test_analyzer.py`

- [ ] **Step 1: 编写测试 test_analyzer.py**

```python
import pytest

from core.analyzer import Analyzer
from core.config import Config
from core.models import Snapshot, TableStats


@pytest.fixture
def analyzer():
    config = Config(
        analysis={"top_n": 3, "archive_threshold_gb": 1.0, "archive_growth_threshold_gb": 0.5},
    )
    return Analyzer(config)


def test_calculate_growth(analyzer):
    current = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=200.0,
        tables=[
            TableStats("orders", "InnoDB", 2000, 100.0, 20.0, 120.0),
            TableStats("users", "InnoDB", 1000, 50.0, 10.0, 60.0),
        ],
        slow_queries=[]
    )
    previous = Snapshot(
        snapshot_id="2026-04-22T10:00:00",
        db_name="testdb",
        total_size_mb=150.0,
        tables=[
            TableStats("orders", "InnoDB", 1500, 80.0, 15.0, 95.0),
            TableStats("users", "InnoDB", 900, 40.0, 8.0, 48.0),
        ],
        slow_queries=[]
    )

    growth = analyzer.calculate_growth(current, previous)
    assert growth["total_size_mb"] == 50.0
    assert growth["total_size_percent"] == pytest.approx(33.33, 0.01)

    orders_growth = growth["tables"]["orders"]
    assert orders_growth["size_mb"] == 25.0
    assert orders_growth["row_count"] == 500


def test_top_growth_tables(analyzer):
    snapshots = [
        Snapshot(
            snapshot_id="2026-04-20T10:00:00",
            db_name="testdb",
            total_size_mb=100.0,
            tables=[
                TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0),
                TableStats("users", "InnoDB", 500, 20.0, 5.0, 25.0),
            ],
            slow_queries=[]
        ),
        Snapshot(
            snapshot_id="2026-04-23T10:00:00",
            db_name="testdb",
            total_size_mb=200.0,
            tables=[
                TableStats("orders", "InnoDB", 2000, 110.0, 20.0, 130.0),
                TableStats("users", "InnoDB", 700, 30.0, 8.0, 38.0),
            ],
            slow_queries=[]
        ),
    ]

    top = analyzer.top_growth_tables(snapshots, period_days=30)
    assert len(top) <= 3
    assert top[0]["table_name"] == "orders"
    assert top[0]["growth_mb"] == 70.0


def test_archive_suggestions(analyzer):
    current = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=2000.0,
        tables=[
            TableStats("orders", "InnoDB", 20000, 1200.0, 200.0, 1400.0),  # 1.4GB
            TableStats("users", "InnoDB", 1000, 50.0, 10.0, 60.0),
        ],
        slow_queries=[]
    )
    previous = Snapshot(
        snapshot_id="2026-03-23T10:00:00",
        db_name="testdb",
        total_size_mb=1000.0,
        tables=[
            TableStats("orders", "InnoDB", 15000, 800.0, 150.0, 950.0),
            TableStats("users", "InnoDB", 900, 40.0, 8.0, 48.0),
        ],
        slow_queries=[]
    )

    suggestions = analyzer.archive_suggestions(current, previous)
    assert len(suggestions) == 1
    assert suggestions[0]["table_name"] == "orders"
    assert "建议" in suggestions[0]["suggestion"]


def test_top_growth_tables_insufficient_data(analyzer):
    """只有一个快照时，无法计算增长"""
    snapshots = [
        Snapshot(
            snapshot_id="2026-04-23T10:00:00",
            db_name="testdb",
            total_size_mb=100.0,
            tables=[TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0)],
            slow_queries=[]
        ),
    ]
    top = analyzer.top_growth_tables(snapshots, period_days=30)
    assert len(top) == 0


def test_calculate_period_growth(analyzer):
    snapshots = [
        Snapshot("2026-04-01T10:00:00", "testdb", 100.0, [
            TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0)
        ], []),
        Snapshot("2026-04-15T10:00:00", "testdb", 150.0, [
            TableStats("orders", "InnoDB", 1500, 80.0, 15.0, 95.0)
        ], []),
        Snapshot("2026-04-23T10:00:00", "testdb", 200.0, [
            TableStats("orders", "InnoDB", 2000, 110.0, 20.0, 130.0)
        ], []),
    ]

    # 与 30 天前的快照对比（2026-04-01）
    current = snapshots[-1]
    baseline = analyzer._find_baseline_snapshot(snapshots, days=30)
    assert baseline is not None
    assert baseline.snapshot_id == "2026-04-01T10:00:00"

    growth = analyzer.calculate_growth(current, baseline)
    assert growth["total_size_mb"] == 100.0
```

- [ ] **Step 2: 运行测试确认失败**

```bash
pytest tests/test_analyzer.py -v
```

Expected: 6 FAILs

- [ ] **Step 3: 实现 core/analyzer.py**

```python
"""分析引擎模块"""
from __future__ import annotations

from datetime import datetime, timedelta

from core.config import Config
from core.models import Snapshot, TableStats


class Analyzer:
    def __init__(self, config: Config):
        self.config = config

    def _find_baseline_snapshot(self, snapshots: list[Snapshot], days: int) -> Snapshot | None:
        """找到指定天数前的基准快照"""
        if not snapshots:
            return None

        current = snapshots[-1]
        current_dt = datetime.strptime(current.snapshot_id, "%Y-%m-%dT%H:%M:%S")
        target_dt = current_dt - timedelta(days=days)

        # 找到最接近但不晚于 target_dt 的快照
        best_match = None
        best_diff = None

        for snap in snapshots:
            snap_dt = datetime.strptime(snap.snapshot_id, "%Y-%m-%dT%H:%M:%S")
            if snap_dt <= target_dt:
                diff = (target_dt - snap_dt).total_seconds()
                if best_diff is None or diff < best_diff:
                    best_diff = diff
                    best_match = snap

        return best_match

    def calculate_growth(self, current: Snapshot, previous: Snapshot | None) -> dict:
        """计算两个快照之间的增长数据"""
        result = {
            "total_size_mb": 0.0,
            "total_size_percent": 0.0,
            "tables": {},
        }

        if previous is None:
            return result

        result["total_size_mb"] = round(current.total_size_mb - previous.total_size_mb, 2)
        if previous.total_size_mb > 0:
            result["total_size_percent"] = round(
                (result["total_size_mb"] / previous.total_size_mb) * 100, 2
            )

        prev_map = {t.table_name: t for t in previous.tables}
        for curr_table in current.tables:
            prev_table = prev_map.get(curr_table.table_name)
            if prev_table:
                result["tables"][curr_table.table_name] = {
                    "size_mb": round(curr_table.total_size_mb - prev_table.total_size_mb, 2),
                    "size_percent": round(
                        ((curr_table.total_size_mb - prev_table.total_size_mb) / prev_table.total_size_mb) * 100, 2
                    ) if prev_table.total_size_mb > 0 else 0,
                    "row_count": curr_table.row_count - prev_table.row_count,
                    "data_size_mb": round(curr_table.data_size_mb - prev_table.data_size_mb, 2),
                    "index_size_mb": round(curr_table.index_size_mb - prev_table.index_size_mb, 2),
                }
            else:
                # 新增表
                result["tables"][curr_table.table_name] = {
                    "size_mb": curr_table.total_size_mb,
                    "size_percent": 100.0,
                    "row_count": curr_table.row_count,
                    "data_size_mb": curr_table.data_size_mb,
                    "index_size_mb": curr_table.index_size_mb,
                }

        return result

    def top_growth_tables(self, snapshots: list[Snapshot], period_days: int = 30) -> list[dict]:
        """返回增长最快的 TOP N 表"""
        if len(snapshots) < 2:
            return []

        current = snapshots[-1]
        baseline = self._find_baseline_snapshot(snapshots, period_days)

        if baseline is None:
            # 如果找不到指定周期的基线，用最早的快照
            baseline = snapshots[0]

        growth = self.calculate_growth(current, baseline)

        table_growths = []
        for table_name, data in growth["tables"].items():
            # 找到当前表信息
            table_info = next((t for t in current.tables if t.table_name == table_name), None)
            if table_info:
                table_growths.append({
                    "table_name": table_name,
                    "current_size_mb": table_info.total_size_mb,
                    "growth_mb": data["size_mb"],
                    "growth_percent": data["size_percent"],
                    "row_growth": data["row_count"],
                    "engine": table_info.engine,
                })

        # 按增长量降序排序
        table_growths.sort(key=lambda x: x["growth_mb"], reverse=True)
        return table_growths[:self.config.analysis.top_n]

    def archive_suggestions(self, current: Snapshot, previous: Snapshot | None) -> list[dict]:
        """生成数据归档建议"""
        suggestions = []
        threshold_mb = self.config.analysis.archive_threshold_gb * 1024
        growth_threshold_mb = self.config.analysis.archive_growth_threshold_gb * 1024

        growth = self.calculate_growth(current, previous)

        for table in current.tables:
            table_growth = growth["tables"].get(table.table_name, {})
            growth_mb = table_growth.get("size_mb", 0)

            if table.total_size_mb >= threshold_mb and growth_mb >= growth_threshold_mb:
                size_gb = round(table.total_size_mb / 1024, 2)
                growth_gb = round(growth_mb / 1024, 2)

                if table.row_count > 10000000:
                    suggestion = f"{table.table_name} 表已达 {size_gb} GB，近30天增长 {growth_gb} GB，建议按日期分表或归档历史数据"
                else:
                    suggestion = f"{table.table_name} 表已达 {size_gb} GB，近30天增长 {growth_gb} GB，建议清理过期数据"

                suggestions.append({
                    "table_name": table.table_name,
                    "current_size_mb": table.total_size_mb,
                    "growth_mb": growth_mb,
                    "suggestion": suggestion,
                })

        return suggestions

    def calculate_trend(self, snapshots: list[Snapshot], table_name: str | None = None) -> dict:
        """计算趋势数据，用于图表展示"""
        if not snapshots:
            return {"labels": [], "data": []}

        labels = []
        data = []

        for snap in snapshots:
            labels.append(snap.snapshot_id[:10])  # 取日期部分 YYYY-MM-DD
            if table_name:
                table = next((t for t in snap.tables if t.table_name == table_name), None)
                data.append(table.total_size_mb if table else 0)
            else:
                data.append(snap.total_size_mb)

        return {"labels": labels, "data": data}

    def get_database_summary(self, snapshots: list[Snapshot]) -> dict:
        """获取数据库汇总信息"""
        if not snapshots:
            return {}

        current = snapshots[-1]
        baseline_30d = self._find_baseline_snapshot(snapshots, days=30)
        baseline_7d = self._find_baseline_snapshot(snapshots, days=7)

        growth_30d = self.calculate_growth(current, baseline_30d)
        growth_7d = self.calculate_growth(current, baseline_7d)

        data_size = sum(t.data_size_mb for t in current.tables)
        index_size = sum(t.index_size_mb for t in current.tables)

        return {
            "db_name": current.db_name,
            "total_size_mb": current.total_size_mb,
            "total_size_gb": round(current.total_size_mb / 1024, 2),
            "table_count": len(current.tables),
            "growth_7d_mb": growth_7d["total_size_mb"],
            "growth_30d_mb": growth_30d["total_size_mb"],
            "growth_30d_percent": growth_30d["total_size_percent"],
            "data_size_mb": round(data_size, 2),
            "index_size_mb": round(index_size, 2),
            "snapshot_time": current.snapshot_id,
        }
```

- [ ] **Step 4: 运行测试确认通过**

```bash
pytest tests/test_analyzer.py -v
```

Expected: 6 PASS

- [ ] **Step 5: Commit**

```bash
git add core/analyzer.py tests/test_analyzer.py
git commit -m "feat: add analysis engine with growth, top N, archive suggestions"
```

---

## Task 8: 报告模块 (core/reporter.py)

**Files:**
- Create: `core/reporter.py`
- Create: `tests/test_reporter.py`

- [ ] **Step 1: 编写测试 test_reporter.py**

```python
import os
import tempfile

import pytest

from core.config import Config
from core.models import Snapshot, TableStats, SlowQuery
from core.reporter import Reporter


@pytest.fixture
def reporter():
    config = Config(
        export={"output_dir": "./test_data/reports", "formats": ["excel", "csv"]},
    )
    return Reporter(config)


@pytest.fixture
def sample_snapshot():
    return Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=40960.0,
        tables=[
            TableStats("orders", "InnoDB", 15000000, 20480.0, 5120.0, 25600.0),
            TableStats("users", "InnoDB", 1000000, 1024.0, 256.0, 1280.0),
        ],
        slow_queries=[
            SlowQuery("abc123", "SELECT * FROM orders WHERE id = ?", 125, 2.5, 8.3)
        ]
    )


def test_generate_cli_report(reporter, sample_snapshot):
    summary = {
        "db_name": "testdb",
        "total_size_gb": 40.0,
        "table_count": 2,
        "growth_30d_mb": 5324.8,
        "growth_30d_percent": 14.9,
        "snapshot_time": "2026-04-23T10:00:00",
    }
    top_growth = [
        {"table_name": "orders", "current_size_mb": 25600.0, "growth_mb": 3276.8, "growth_percent": 14.7},
    ]
    slow_queries = sample_snapshot.slow_queries
    archive_suggestions = [
        {"table_name": "orders", "current_size_mb": 25600.0, "growth_mb": 3276.8, "suggestion": "建议归档"},
    ]

    report = reporter.generate_cli_report(
        summary, top_growth, slow_queries, archive_suggestions
    )
    assert "testdb" in report
    assert "orders" in report
    assert "建议归档" in report
    assert "SELECT * FROM orders" in report


def test_export_excel(reporter, sample_snapshot):
    with tempfile.TemporaryDirectory() as tmpdir:
        reporter.config.export.output_dir = tmpdir
        path = reporter.export_excel(sample_snapshot)
        assert os.path.exists(path)
        assert path.endswith(".xlsx")


def test_export_csv(reporter, sample_snapshot):
    with tempfile.TemporaryDirectory() as tmpdir:
        reporter.config.export.output_dir = tmpdir
        path = reporter.export_csv(sample_snapshot)
        assert os.path.exists(path)
        assert path.endswith(".csv")


def test_export_csv_content(reporter, sample_snapshot):
    with tempfile.TemporaryDirectory() as tmpdir:
        reporter.config.export.output_dir = tmpdir
        path = reporter.export_csv(sample_snapshot)
        with open(path, "r", encoding="utf-8") as f:
            content = f.read()
        assert "orders" in content
        assert "users" in content
```

- [ ] **Step 2: 运行测试确认失败**

```bash
pytest tests/test_reporter.py -v
```

Expected: 4 FAILs

- [ ] **Step 3: 实现 core/reporter.py**

```python
"""报告生成模块"""
from __future__ import annotations

import csv
from datetime import datetime
from pathlib import Path

import pandas as pd

from core.config import Config
from core.models import SlowQuery, Snapshot


class Reporter:
    def __init__(self, config: Config):
        self.config = config

    def generate_cli_report(
        self,
        summary: dict,
        top_growth: list[dict],
        slow_queries: list[SlowQuery],
        archive_suggestions: list[dict],
    ) -> str:
        """生成命令行文本报告"""
        lines = []
        lines.append("=" * 40 + " 数据库增长分析报告 " + "=" * 40)
        lines.append("")
        lines.append(f"数据库: {summary.get('db_name', 'N/A')}")
        lines.append(f"快照时间: {summary.get('snapshot_time', 'N/A')}")
        lines.append(f"总大小: {summary.get('total_size_gb', 0)} GB (较上月 +{summary.get('growth_30d_mb', 0) / 1024:.1f} GB, 环比 +{summary.get('growth_30d_percent', 0)}%)")
        lines.append("")

        # TOP N 增长表
        lines.append("-" * 40 + f" TOP {len(top_growth)} 增长表 (近30天) " + "-" * 40)
        lines.append(f"{'排名':<4} {'表名':<20} {'当前大小':<12} {'增长量':<12} {'增长率'}")
        lines.append("-" * 80)
        for i, item in enumerate(top_growth, 1):
            size_gb = item["current_size_mb"] / 1024
            growth_gb = item["growth_mb"] / 1024
            flag = "  ⚠️ 建议归档" if any(s["table_name"] == item["table_name"] for s in archive_suggestions) else ""
            lines.append(f"{i:<4} {item['table_name']:<20} {size_gb:.1f} GB     +{growth_gb:.1f} GB     +{item['growth_percent']:.1f}%{flag}")
        lines.append("")

        # 慢查询
        if slow_queries:
            lines.append("-" * 40 + " 慢查询 TOP 5 " + "-" * 40)
            for i, q in enumerate(slow_queries[:5], 1):
                lines.append(f"{i}. {q.query_sample}")
                lines.append(f"   次数: {q.count} | 平均: {q.avg_time_sec}s | 最大: {q.max_time_sec}s")
            lines.append("")

        # 归档建议
        if archive_suggestions:
            lines.append("-" * 40 + " 归档建议 " + "-" * 40)
            for s in archive_suggestions:
                lines.append(f"- {s['suggestion']}")
            lines.append("")

        lines.append("=" * 80)
        return "\n".join(lines)

    def export_excel(self, snapshot: Snapshot) -> str:
        """导出 Excel 报告"""
        output_dir = Path(self.config.export.output_dir)
        output_dir.mkdir(parents=True, exist_ok=True)

        timestamp = datetime.now().strftime("%Y%m%d")
        path = output_dir / f"report_{snapshot.db_name}_{timestamp}.xlsx"

        # 表统计 sheet
        table_data = []
        for t in snapshot.tables:
            table_data.append({
                "表名": t.table_name,
                "引擎": t.engine,
                "行数": t.row_count,
                "数据大小(MB)": t.data_size_mb,
                "索引大小(MB)": t.index_size_mb,
                "总大小(MB)": t.total_size_mb,
            })

        # 慢查询 sheet
        query_data = []
        for q in snapshot.slow_queries:
            query_data.append({
                "SQL摘要": q.query_sample,
                "执行次数": q.count,
                "平均耗时(秒)": q.avg_time_sec,
                "最大耗时(秒)": q.max_time_sec,
            })

        with pd.ExcelWriter(path, engine="openpyxl") as writer:
            pd.DataFrame(table_data).to_excel(writer, sheet_name="表统计", index=False)
            if query_data:
                pd.DataFrame(query_data).to_excel(writer, sheet_name="慢查询", index=False)

        return str(path)

    def export_csv(self, snapshot: Snapshot) -> str:
        """导出 CSV 报告"""
        output_dir = Path(self.config.export.output_dir)
        output_dir.mkdir(parents=True, exist_ok=True)

        timestamp = datetime.now().strftime("%Y%m%d")
        path = output_dir / f"report_{snapshot.db_name}_{timestamp}.csv"

        with open(path, "w", newline="", encoding="utf-8") as f:
            writer = csv.writer(f)
            writer.writerow(["快照时间", snapshot.snapshot_id])
            writer.writerow(["数据库", snapshot.db_name])
            writer.writerow(["总大小(MB)", snapshot.total_size_mb])
            writer.writerow([])
            writer.writerow(["表名", "引擎", "行数", "数据大小(MB)", "索引大小(MB)", "总大小(MB)"])
            for t in snapshot.tables:
                writer.writerow([t.table_name, t.engine, t.row_count, t.data_size_mb, t.index_size_mb, t.total_size_mb])

        return str(path)

    def export(self, snapshot: Snapshot, fmt: str) -> str:
        """根据格式导出报告"""
        if fmt.lower() == "excel":
            return self.export_excel(snapshot)
        elif fmt.lower() == "csv":
            return self.export_csv(snapshot)
        else:
            raise ValueError(f"Unsupported format: {fmt}")
```

- [ ] **Step 4: 运行测试确认通过**

```bash
pytest tests/test_reporter.py -v
```

Expected: 4 PASS

- [ ] **Step 5: Commit**

```bash
git add core/reporter.py tests/test_reporter.py
git commit -m "feat: add reporter module with CLI and Excel/CSV export"
```

---

## Task 9: Web 应用 - FastAPI 后端 (web/app.py)

**Files:**
- Create: `web/app.py`
- Create: `tests/test_web.py`

- [ ] **Step 1: 编写测试 test_web.py**

```python
from unittest.mock import MagicMock, patch

import pytest
from fastapi.testclient import TestClient

from core.models import Snapshot, TableStats


@pytest.fixture
def mock_deps():
    """模拟所有依赖"""
    mock_config = MagicMock()
    mock_config.database.database_name = "testdb"
    mock_config.analysis.top_n = 10
    mock_config.slow_query.threshold_seconds = 1.0

    mock_storage = MagicMock()
    mock_analyzer = MagicMock()
    mock_reporter = MagicMock()

    return {
        "config": mock_config,
        "storage": mock_storage,
        "analyzer": mock_analyzer,
        "reporter": mock_reporter,
    }


@patch("web.app.load_config")
@patch("web.app.Storage")
@patch("web.app.Analyzer")
@patch("web.app.Reporter")
def test_dashboard_api(mock_reporter_cls, mock_analyzer_cls, mock_storage_cls, mock_load_config, mock_deps):
    mock_load_config.return_value = mock_deps["config"]
    mock_storage_cls.return_value = mock_deps["storage"]
    mock_analyzer_cls.return_value = mock_deps["analyzer"]
    mock_reporter_cls.return_value = mock_deps["reporter"]

    # 模拟数据
    snapshot = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=100.0,
        tables=[TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0)],
        slow_queries=[]
    )
    mock_deps["storage"].list_snapshots.return_value = [snapshot]
    mock_deps["analyzer"].get_database_summary.return_value = {
        "db_name": "testdb",
        "total_size_gb": 0.1,
        "table_count": 1,
        "growth_30d_mb": 10.0,
        "growth_30d_percent": 10.0,
    }
    mock_deps["analyzer"].top_growth_tables.return_value = []

    from web.app import app
    client = TestClient(app)

    response = client.get("/api/dashboard")
    assert response.status_code == 200
    data = response.json()
    assert data["db_name"] == "testdb"
    assert data["table_count"] == 1


@patch("web.app.load_config")
@patch("web.app.Storage")
@patch("web.app.Analyzer")
@patch("web.app.Reporter")
def test_tables_api(mock_reporter_cls, mock_analyzer_cls, mock_storage_cls, mock_load_config, mock_deps):
    mock_load_config.return_value = mock_deps["config"]
    mock_storage_cls.return_value = mock_deps["storage"]
    mock_analyzer_cls.return_value = mock_deps["analyzer"]
    mock_reporter_cls.return_value = mock_deps["reporter"]

    snapshot = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=100.0,
        tables=[
            TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0),
            TableStats("users", "InnoDB", 500, 20.0, 5.0, 25.0),
        ],
        slow_queries=[]
    )
    mock_deps["storage"].list_snapshots.return_value = [snapshot]

    from web.app import app
    client = TestClient(app)

    response = client.get("/api/tables")
    assert response.status_code == 200
    data = response.json()
    assert len(data["tables"]) == 2
    assert data["tables"][0]["table_name"] == "orders"


@patch("web.app.load_config")
@patch("web.app.Storage")
@patch("web.app.Analyzer")
@patch("web.app.Reporter")
def test_export_api(mock_reporter_cls, mock_analyzer_cls, mock_storage_cls, mock_load_config, mock_deps):
    mock_load_config.return_value = mock_deps["config"]
    mock_storage_cls.return_value = mock_deps["storage"]
    mock_analyzer_cls.return_value = mock_deps["analyzer"]
    mock_reporter_cls.return_value = mock_deps["reporter"]

    snapshot = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=100.0,
        tables=[TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0)],
        slow_queries=[]
    )
    mock_deps["storage"].list_snapshots.return_value = [snapshot]
    mock_deps["storage"].load_latest_snapshot.return_value = snapshot
    mock_deps["reporter"].export.return_value = "/path/to/report.xlsx"

    from web.app import app
    client = TestClient(app)

    response = client.get("/api/export?format=excel")
    assert response.status_code == 200
    data = response.json()
    assert "file_path" in data
```

- [ ] **Step 2: 运行测试确认失败**

```bash
pytest tests/test_web.py -v
```

Expected: 3 FAILs

- [ ] **Step 3: 实现 web/app.py**

```python
"""FastAPI Web 应用"""
from __future__ import annotations

from pathlib import Path

from fastapi import FastAPI, Query
from fastapi.responses import HTMLResponse
from fastapi.staticfiles import StaticFiles
from fastapi.templating import Jinja2Templates
from starlette.requests import Request

from core.analyzer import Analyzer
from core.config import load_config
from core.models import Snapshot
from core.reporter import Reporter
from core.storage import Storage

# 初始化配置和依赖（模块级别，服务启动时加载）
config = load_config()
storage = Storage(
    history_dir=config.storage.history_dir,
    retention_days=config.storage.retention_days,
)
analyzer = Analyzer(config)
reporter = Reporter(config)

app = FastAPI(title="MySQL Growth Monitor", version="1.0.0")

# 模板目录
templates_dir = Path(__file__).parent / "templates"
templates = Jinja2Templates(directory=str(templates_dir))


@app.get("/", response_class=HTMLResponse)
async def dashboard(request: Request):
    """仪表盘首页"""
    db_name = config.database.database_name
    snapshots = storage.list_snapshots(db_name)
    summary = analyzer.get_database_summary(snapshots)
    trend = analyzer.calculate_trend(snapshots)

    # 计算索引/数据占比
    if snapshots:
        current = snapshots[-1]
        data_size = sum(t.data_size_mb for t in current.tables)
        index_size = sum(t.index_size_mb for t in current.tables)
    else:
        data_size = 0
        index_size = 0

    return templates.TemplateResponse("dashboard.html", {
        "request": request,
        "summary": summary,
        "trend_labels": trend["labels"],
        "trend_data": trend["data"],
        "data_size_mb": data_size,
        "index_size_mb": index_size,
    })


@app.get("/api/dashboard")
async def api_dashboard():
    """仪表盘汇总数据 API"""
    db_name = config.database.database_name
    snapshots = storage.list_snapshots(db_name)
    summary = analyzer.get_database_summary(snapshots)
    top_growth = analyzer.top_growth_tables(snapshots, period_days=30)

    return {
        **summary,
        "top_growth": top_growth[:3],
    }


@app.get("/api/tables")
async def api_tables(
    sort: str = Query("size", regex="^(size|growth|rows)$"),
    order: str = Query("desc", regex="^(asc|desc)$"),
):
    """表列表 API"""
    db_name = config.database.database_name
    snapshots = storage.list_snapshots(db_name)

    if not snapshots:
        return {"tables": []}

    current = snapshots[-1]
    baseline = analyzer._find_baseline_snapshot(snapshots, days=30)
    growth = analyzer.calculate_growth(current, baseline)

    table_data = []
    for table in current.tables:
        g = growth["tables"].get(table.table_name, {})
        table_data.append({
            "table_name": table.table_name,
            "engine": table.engine,
            "row_count": table.row_count,
            "data_size_mb": table.data_size_mb,
            "index_size_mb": table.index_size_mb,
            "total_size_mb": table.total_size_mb,
            "growth_mb": g.get("size_mb", 0),
            "growth_percent": g.get("size_percent", 0),
        })

    # 排序
    sort_key = {
        "size": "total_size_mb",
        "growth": "growth_mb",
        "rows": "row_count",
    }[sort]
    table_data.sort(key=lambda x: x[sort_key], reverse=(order == "desc"))

    return {"tables": table_data}


@app.get("/api/tables/{table_name}/trend")
async def api_table_trend(
    table_name: str,
    days: int = Query(30, ge=7, le=365),
):
    """单表趋势 API"""
    db_name = config.database.database_name
    snapshots = storage.list_snapshots(db_name)
    trend = analyzer.calculate_trend(snapshots, table_name=table_name)

    return {
        "table_name": table_name,
        "labels": trend["labels"],
        "data": trend["data"],
    }


@app.get("/api/growth/top")
async def api_top_growth(
    period: str = Query("30d", regex="^(7d|30d|90d)$"),
    n: int = Query(10, ge=1, le=50),
):
    """TOP N 增长表 API"""
    db_name = config.database.database_name
    snapshots = storage.list_snapshots(db_name)

    days_map = {"7d": 7, "30d": 30, "90d": 90}
    days = days_map[period]

    top = analyzer.top_growth_tables(snapshots, period_days=days)
    return {"period": period, "top_growth": top[:n]}


@app.get("/api/slow-queries")
async def api_slow_queries(
    threshold: float = Query(1.0, ge=0.1),
):
    """慢查询 API"""
    db_name = config.database.database_name
    snapshots = storage.list_snapshots(db_name)

    if not snapshots:
        return {"slow_queries": []}

    current = snapshots[-1]
    queries = [
        {
            "digest": q.digest,
            "query_sample": q.query_sample,
            "count": q.count,
            "avg_time_sec": q.avg_time_sec,
            "max_time_sec": q.max_time_sec,
        }
        for q in current.slow_queries
        if q.avg_time_sec >= threshold
    ]

    return {"slow_queries": queries}


@app.get("/api/archive-suggestions")
async def api_archive_suggestions():
    """归档建议 API"""
    db_name = config.database.database_name
    snapshots = storage.list_snapshots(db_name)

    if len(snapshots) < 2:
        return {"suggestions": []}

    current = snapshots[-1]
    baseline = analyzer._find_baseline_snapshot(snapshots, days=30)
    suggestions = analyzer.archive_suggestions(current, baseline)

    return {"suggestions": suggestions}


@app.post("/api/collect")
async def api_collect():
    """手动触发采集"""
    from core.collector import Collector
    from core.logger import setup_logging

    setup_logging(config)
    collector = Collector(config)
    snapshot = collector.collect()
    storage.save_snapshot(snapshot)
    storage.cleanup_old_snapshots(snapshot.db_name)

    return {"status": "success", "snapshot_id": snapshot.snapshot_id, "tables": len(snapshot.tables)}


@app.get("/api/export")
async def api_export(format: str = Query("excel", regex="^(excel|csv)$")):
    """导出报告 API"""
    db_name = config.database.database_name
    snapshot = storage.load_latest_snapshot(db_name)

    if not snapshot:
        return {"error": "No snapshot available"}

    file_path = reporter.export(snapshot, format)
    return {"status": "success", "file_path": file_path, "format": format}
```

- [ ] **Step 4: 运行测试确认通过**

```bash
pytest tests/test_web.py -v
```

Expected: 3 PASS

- [ ] **Step 5: Commit**

```bash
git add web/app.py tests/test_web.py
git commit -m "feat: add FastAPI web application with dashboard APIs"
```

---

## Task 10: Web 前端模板

**Files:**
- Create: `web/templates/base.html`
- Create: `web/templates/dashboard.html`

- [ ] **Step 1: 实现 base.html**

```html
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>{% block title %}MySQL 增长监控{% endblock %}</title>
    <script src="https://cdn.jsdelivr.net/npm/chart.js@4.4.1/dist/chart.umd.min.js"></script>
    <style>
        * { margin: 0; padding: 0; box-sizing: border-box; }
        body {
            font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
            background: #f5f7fa;
            color: #333;
            line-height: 1.6;
        }
        .container { max-width: 1400px; margin: 0 auto; padding: 20px; }
        .header {
            background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
            color: white;
            padding: 30px;
            border-radius: 12px;
            margin-bottom: 24px;
        }
        .header h1 { font-size: 28px; margin-bottom: 8px; }
        .header p { opacity: 0.9; }
        .cards {
            display: grid;
            grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
            gap: 20px;
            margin-bottom: 24px;
        }
        .card {
            background: white;
            padding: 24px;
            border-radius: 12px;
            box-shadow: 0 2px 8px rgba(0,0,0,0.08);
        }
        .card h3 { font-size: 14px; color: #666; margin-bottom: 8px; text-transform: uppercase; }
        .card .value { font-size: 32px; font-weight: 700; color: #333; }
        .card .change { font-size: 14px; margin-top: 4px; }
        .change.up { color: #e74c3c; }
        .change.down { color: #27ae60; }
        .section {
            background: white;
            padding: 24px;
            border-radius: 12px;
            box-shadow: 0 2px 8px rgba(0,0,0,0.08);
            margin-bottom: 24px;
        }
        .section h2 { font-size: 18px; margin-bottom: 16px; color: #444; }
        .chart-container { position: relative; height: 300px; }
        table {
            width: 100%;
            border-collapse: collapse;
            font-size: 14px;
        }
        th, td { padding: 12px; text-align: left; border-bottom: 1px solid #eee; }
        th { font-weight: 600; color: #666; background: #f8f9fa; }
        tr:hover { background: #f8f9fa; }
        .badge {
            display: inline-block;
            padding: 2px 8px;
            border-radius: 4px;
            font-size: 12px;
            font-weight: 500;
        }
        .badge-warning { background: #fff3cd; color: #856404; }
        .tabs { display: flex; gap: 8px; margin-bottom: 16px; }
        .tab {
            padding: 8px 16px;
            border: none;
            background: #e9ecef;
            border-radius: 6px;
            cursor: pointer;
            font-size: 14px;
        }
        .tab.active { background: #667eea; color: white; }
        .tab-content { display: none; }
        .tab-content.active { display: block; }
        .btn {
            padding: 8px 16px;
            border: none;
            border-radius: 6px;
            cursor: pointer;
            font-size: 14px;
            background: #667eea;
            color: white;
            text-decoration: none;
            display: inline-block;
        }
        .btn:hover { opacity: 0.9; }
        .search-box {
            padding: 8px 12px;
            border: 1px solid #ddd;
            border-radius: 6px;
            font-size: 14px;
            width: 250px;
            margin-bottom: 12px;
        }
    </style>
    {% block head %}{% endblock %}
</head>
<body>
    <div class="container">
        {% block content %}{% endblock %}
    </div>
    {% block scripts %}{% endblock %}
</body>
</html>
```

- [ ] **Step 2: 实现 dashboard.html**

```html
{% extends "base.html" %}

{% block title %}数据库增长监控 - {{ summary.db_name or 'Dashboard' }}{% endblock %}

{% block content %}
<div class="header">
    <h1>MySQL 数据库增长监控</h1>
    <p>数据库: {{ summary.db_name or 'N/A' }} | 最新快照: {{ summary.snapshot_time or '无数据' }}</p>
</div>

<div class="cards">
    <div class="card">
        <h3>总大小</h3>
        <div class="value">{{ "%.1f"|format(summary.total_size_gb or 0) }} GB</div>
        <div class="change up">▲ +{{ "%.1f"|format((summary.growth_30d_mb or 0) / 1024) }} GB (30天)</div>
    </div>
    <div class="card">
        <h3>表数量</h3>
        <div class="value">{{ summary.table_count or 0 }}</div>
    </div>
    <div class="card">
        <h3>30天增长率</h3>
        <div class="value">{{ "%.1f"|format(summary.growth_30d_percent or 0) }}%</div>
    </div>
    <div class="card">
        <h3>数据 / 索引</h3>
        <div class="value" style="font-size: 18px;">
            {{ "%.0f"|format(data_size_mb or 0) }} MB / {{ "%.0f"|format(index_size_mb or 0) }} MB
        </div>
    </div>
</div>

<div style="display: grid; grid-template-columns: 2fr 1fr; gap: 24px;">
    <div class="section">
        <h2>增长趋势 (近90天)</h2>
        <div class="chart-container">
            <canvas id="trendChart"></canvas>
        </div>
    </div>
    <div class="section">
        <h2>空间占比</h2>
        <div class="chart-container">
            <canvas id="pieChart"></canvas>
        </div>
    </div>
</div>

<div class="section">
    <h2>表详情</h2>
    <input type="text" class="search-box" id="tableSearch" placeholder="搜索表名..." onkeyup="filterTables()">
    <table id="tableList">
        <thead>
            <tr>
                <th>表名</th>
                <th>引擎</th>
                <th>行数</th>
                <th>数据大小</th>
                <th>索引大小</th>
                <th>总大小</th>
                <th>30天增长</th>
            </tr>
        </thead>
        <tbody id="tableBody">
            <!-- 由 JS 填充 -->
        </tbody>
    </table>
</div>

<div class="section">
    <div class="tabs">
        <button class="tab active" onclick="switchTab('growth')">TOP 增长表</button>
        <button class="tab" onclick="switchTab('slow')">慢查询</button>
        <button class="tab" onclick="switchTab('archive')">归档建议</button>
    </div>
    <div id="tab-growth" class="tab-content active">
        <table id="growthTable">
            <thead>
                <tr><th>排名</th><th>表名</th><th>当前大小</th><th>增长量</th><th>增长率</th></tr>
            </thead>
            <tbody></tbody>
        </table>
    </div>
    <div id="tab-slow" class="tab-content">
        <table id="slowTable">
            <thead>
                <tr><th>SQL</th><th>次数</th><th>平均耗时</th><th>最大耗时</th></tr>
            </thead>
            <tbody></tbody>
        </table>
    </div>
    <div id="tab-archive" class="tab-content">
        <div id="archiveList"></div>
    </div>
</div>
{% endblock %}

{% block scripts %}
<script>
// 趋势图
const trendCtx = document.getElementById('trendChart').getContext('2d');
new Chart(trendCtx, {
    type: 'line',
    data: {
        labels: {{ trend_labels | tojson }},
        datasets: [{
            label: '总大小 (MB)',
            data: {{ trend_data | tojson }},
            borderColor: '#667eea',
            backgroundColor: 'rgba(102, 126, 234, 0.1)',
            fill: true,
            tension: 0.3,
        }]
    },
    options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: { legend: { display: false } },
        scales: {
            y: { beginAtZero: true, ticks: { callback: v => v + ' MB' } }
        }
    }
});

// 饼图
const pieCtx = document.getElementById('pieChart').getContext('2d');
new Chart(pieCtx, {
    type: 'doughnut',
    data: {
        labels: ['数据空间', '索引空间'],
        datasets: [{
            data: [{{ data_size_mb or 0 }}, {{ index_size_mb or 0 }}],
            backgroundColor: ['#667eea', '#764ba2'],
        }]
    },
    options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
            legend: { position: 'bottom' }
        }
    }
});

// 加载表数据
async function loadTables() {
    const res = await fetch('/api/tables');
    const data = await res.json();
    const tbody = document.getElementById('tableBody');
    tbody.innerHTML = data.tables.map(t => `
        <tr>
            <td>${t.table_name}</td>
            <td>${t.engine}</td>
            <td>${t.row_count.toLocaleString()}</td>
            <td>${t.data_size_mb.toFixed(1)} MB</td>
            <td>${t.index_size_mb.toFixed(1)} MB</td>
            <td><strong>${t.total_size_mb.toFixed(1)} MB</strong></td>
            <td class="${t.growth_mb > 0 ? 'change up' : ''}">
                ${t.growth_mb > 0 ? '▲ +' : ''}${t.growth_mb.toFixed(1)} MB
            </td>
        </tr>
    `).join('');
}

// 加载 TOP 增长
async function loadTopGrowth() {
    const res = await fetch('/api/growth/top?period=30d');
    const data = await res.json();
    const tbody = document.querySelector('#growthTable tbody');
    tbody.innerHTML = data.top_growth.map((t, i) => `
        <tr>
            <td>${i + 1}</td>
            <td>${t.table_name}</td>
            <td>${(t.current_size_mb / 1024).toFixed(1)} GB</td>
            <td class="change up">+${(t.growth_mb / 1024).toFixed(1)} GB</td>
            <td>+${t.growth_percent.toFixed(1)}%</td>
        </tr>
    `).join('');
}

// 加载慢查询
async function loadSlowQueries() {
    const res = await fetch('/api/slow-queries');
    const data = await res.json();
    const tbody = document.querySelector('#slowTable tbody');
    tbody.innerHTML = data.slow_queries.map(q => `
        <tr>
            <td><code>${q.query_sample.substring(0, 80)}${q.query_sample.length > 80 ? '...' : ''}</code></td>
            <td>${q.count}</td>
            <td>${q.avg_time_sec}s</td>
            <td>${q.max_time_sec}s</td>
        </tr>
    `).join('');
}

// 加载归档建议
async function loadArchiveSuggestions() {
    const res = await fetch('/api/archive-suggestions');
    const data = await res.json();
    const div = document.getElementById('archiveList');
    if (data.suggestions.length === 0) {
        div.innerHTML = '<p>暂无归档建议</p>';
    } else {
        div.innerHTML = '<ul>' + data.suggestions.map(s => `
            <li><strong>${s.table_name}</strong>: ${s.suggestion}</li>
        `).join('') + '</ul>';
    }
}

// Tab 切换
function switchTab(name) {
    document.querySelectorAll('.tab').forEach(t => t.classList.remove('active'));
    document.querySelectorAll('.tab-content').forEach(t => t.classList.remove('active'));
    event.target.classList.add('active');
    document.getElementById('tab-' + name).classList.add('active');
}

// 表格搜索
function filterTables() {
    const query = document.getElementById('tableSearch').value.toLowerCase();
    document.querySelectorAll('#tableBody tr').forEach(row => {
        const name = row.cells[0].textContent.toLowerCase();
        row.style.display = name.includes(query) ? '' : 'none';
    });
}

// 初始化加载
loadTables();
loadTopGrowth();
loadSlowQueries();
loadArchiveSuggestions();
</script>
{% endblock %}
```

- [ ] **Step 3: 验证模板语法**

```bash
python -c "
from pathlib import Path
from jinja2 import Environment, FileSystemLoader
env = Environment(loader=FileSystemLoader('web/templates'))
env.get_template('dashboard.html')
print('Templates OK')
"
```

Expected: `Templates OK`

- [ ] **Step 4: Commit**

```bash
git add web/templates/base.html web/templates/dashboard.html
git commit -m "feat: add dashboard HTML templates with Chart.js"
```

---

## Task 11: 调度模块 (core/scheduler.py)

**Files:**
- Create: `core/scheduler.py`
- Create: `tests/test_scheduler.py`

- [ ] **Step 1: 编写测试 test_scheduler.py**

```python
from unittest.mock import MagicMock, patch

import pytest

from core.config import Config
from core.scheduler import Scheduler


@pytest.fixture
def scheduler():
    config = Config(
        scheduler={"enabled": True, "cron": "0 2 * * *"},
        database={"database_name": "testdb"},
    )
    return Scheduler(config)


def test_scheduler_init(scheduler):
    assert scheduler.config.scheduler.cron == "0 2 * * *"


@patch("core.scheduler.BackgroundScheduler")
def test_start(mock_scheduler_class, scheduler):
    mock_scheduler = MagicMock()
    mock_scheduler_class.return_value = mock_scheduler

    scheduler.start()
    mock_scheduler.add_job.assert_called_once()
    mock_scheduler.start.assert_called_once()


@patch("core.scheduler.BackgroundScheduler")
def test_stop(mock_scheduler_class, scheduler):
    mock_scheduler = MagicMock()
    mock_scheduler_class.return_value = mock_scheduler

    scheduler.start()
    scheduler.stop()
    mock_scheduler.shutdown.assert_called_once()
```

- [ ] **Step 2: 运行测试确认失败**

```bash
pytest tests/test_scheduler.py -v
```

Expected: 3 FAILs

- [ ] **Step 3: 实现 core/scheduler.py**

```python
"""定时调度模块"""
from __future__ import annotations

from apscheduler.schedulers.background import BackgroundScheduler
from apscheduler.triggers.cron import CronTrigger

from core.collector import Collector
from core.config import Config
from core.logger import get_logger, setup_logging
from core.storage import Storage


class Scheduler:
    def __init__(self, config: Config):
        self.config = config
        self.logger = get_logger()
        self._scheduler = BackgroundScheduler()

    def _job(self):
        """定时执行的数据采集任务"""
        self.logger.info("Running scheduled collection job")
        try:
            collector = Collector(self.config)
            storage = Storage(
                history_dir=self.config.storage.history_dir,
                retention_days=self.config.storage.retention_days,
            )

            snapshot = collector.collect()
            storage.save_snapshot(snapshot)
            deleted = storage.cleanup_old_snapshots(snapshot.db_name)

            self.logger.info(
                f"Scheduled job complete: {len(snapshot.tables)} tables, "
                f"cleaned up {deleted} old snapshots"
            )
        except Exception as e:
            self.logger.error(f"Scheduled job failed: {e}")

    def start(self):
        """启动定时调度"""
        if not self.config.scheduler.enabled:
            self.logger.info("Scheduler is disabled")
            return

        self._scheduler.add_job(
            self._job,
            trigger=CronTrigger.from_crontab(self.config.scheduler.cron),
            id="daily_collection",
            replace_existing=True,
        )
        self._scheduler.start()
        self.logger.info(f"Scheduler started with cron: {self.config.scheduler.cron}")

    def stop(self):
        """停止定时调度"""
        self._scheduler.shutdown()
        self.logger.info("Scheduler stopped")
```

- [ ] **Step 4: 运行测试确认通过**

```bash
pytest tests/test_scheduler.py -v
```

Expected: 3 PASS

- [ ] **Step 5: Commit**

```bash
git add core/scheduler.py tests/test_scheduler.py
git commit -m "feat: add APScheduler-based collection scheduler"
```

---

## Task 12: 主入口 (main.py)

**Files:**
- Create: `main.py`

- [ ] **Step 1: 实现 main.py**

```python
#!/usr/bin/env python3
"""MySQL 数据库增长监控工具 - 主入口"""
from __future__ import annotations

import argparse
import sys

from core.analyzer import Analyzer
from core.collector import Collector
from core.config import load_config
from core.logger import setup_logging, get_logger
from core.reporter import Reporter
from core.scheduler import Scheduler
from core.storage import Storage


def run_report(config_path: str = "config.yaml"):
    """执行一次报告生成"""
    config = load_config(config_path)
    setup_logging(config)
    logger = get_logger()

    logger.info("Running report generation")

    storage = Storage(
        history_dir=config.storage.history_dir,
        retention_days=config.storage.retention_days,
    )
    analyzer = Analyzer(config)
    reporter = Reporter(config)

    # 采集新数据
    collector = Collector(config)
    snapshot = collector.collect()
    storage.save_snapshot(snapshot)
    storage.cleanup_old_snapshots(snapshot.db_name)

    # 分析
    db_name = config.database.database_name
    snapshots = storage.list_snapshots(db_name)
    summary = analyzer.get_database_summary(snapshots)
    top_growth = analyzer.top_growth_tables(snapshots, period_days=30)

    baseline = analyzer._find_baseline_snapshot(snapshots, days=30)
    archive_suggestions = analyzer.archive_suggestions(snapshot, baseline)

    # 生成 CLI 报告
    report = reporter.generate_cli_report(
        summary, top_growth, snapshot.slow_queries, archive_suggestions
    )
    print(report)

    # 导出 Excel
    if "excel" in config.export.formats:
        path = reporter.export_excel(snapshot)
        print(f"\nExcel report exported: {path}")

    logger.info("Report generation complete")


def run_web(config_path: str = "config.yaml", web_only: bool = False):
    """启动 Web 服务"""
    import uvicorn

    config = load_config(config_path)
    setup_logging(config)
    logger = get_logger()

    logger.info("Starting web server")

    if not web_only and config.scheduler.enabled:
        scheduler = Scheduler(config)
        scheduler.start()
        logger.info("Scheduler started")

    uvicorn.run(
        "web.app:app",
        host="127.0.0.1",
        port=8000,
        reload=False,
        log_level="info",
    )


def run_collect(config_path: str = "config.yaml"):
    """手动触发一次采集"""
    config = load_config(config_path)
    setup_logging(config)
    logger = get_logger()

    logger.info("Running manual collection")

    collector = Collector(config)
    storage = Storage(
        history_dir=config.storage.history_dir,
        retention_days=config.storage.retention_days,
    )

    snapshot = collector.collect()
    storage.save_snapshot(snapshot)
    deleted = storage.cleanup_old_snapshots(snapshot.db_name)

    logger.info(
        f"Collection complete: {len(snapshot.tables)} tables, "
        f"total {snapshot.total_size_mb:.2f} MB, "
        f"cleaned up {deleted} old snapshots"
    )
    print(f"Collection complete. Snapshot: {snapshot.snapshot_id}")


def main():
    parser = argparse.ArgumentParser(
        description="MySQL Database Growth Monitor"
    )
    parser.add_argument(
        "--config", "-c",
        default="config.yaml",
        help="Path to config file (default: config.yaml)",
    )
    parser.add_argument(
        "--report", "-r",
        action="store_true",
        help="Generate a report and exit",
    )
    parser.add_argument(
        "--web-only", "-w",
        action="store_true",
        help="Start web server without scheduler",
    )
    parser.add_argument(
        "--collect",
        action="store_true",
        help="Run one collection manually",
    )

    args = parser.parse_args()

    try:
        if args.report:
            run_report(args.config)
        elif args.collect:
            run_collect(args.config)
        elif args.web_only:
            run_web(args.config, web_only=True)
        else:
            # 默认：启动完整模式（Web + 调度）
            run_web(args.config)
    except KeyboardInterrupt:
        print("\nInterrupted by user")
        sys.exit(0)
    except Exception as e:
        print(f"Error: {e}")
        sys.exit(1)


if __name__ == "__main__":
    main()
```

- [ ] **Step 2: 验证 main.py 可以导入**

```bash
python -c "import main; print('main.py OK')"
```

Expected: `main.py OK`

- [ ] **Step 3: 测试 CLI 参数解析**

```bash
python main.py --help
```

Expected: 显示帮助信息

- [ ] **Step 4: Commit**

```bash
git add main.py
git commit -m "feat: add main entry point with CLI argument parsing"
```

---

## Task 13: 集成测试与收尾

**Files:**
- Create: `tests/test_integration.py`
- Modify: `README.md`

- [ ] **Step 1: 编写集成测试 test_integration.py**

```python
"""集成测试：验证端到端流程"""
import tempfile
from datetime import datetime

import pytest

from core.analyzer import Analyzer
from core.config import Config
from core.models import Snapshot, TableStats
from core.storage import Storage


@pytest.fixture
def integration_setup():
    """搭建集成测试环境"""
    with tempfile.TemporaryDirectory() as tmpdir:
        config = Config(
            database={"host": "test", "port": 3306, "username": "test", "password": "test", "database_name": "testdb"},
            storage={"history_dir": tmpdir, "retention_days": 90},
            analysis={"top_n": 10, "archive_threshold_gb": 1.0, "archive_growth_threshold_gb": 0.5},
        )
        storage = Storage(history_dir=tmpdir, retention_days=90)
        analyzer = Analyzer(config)
        yield config, storage, analyzer


def test_end_to_end_flow(integration_setup):
    """测试完整的存储 -> 分析流程"""
    config, storage, analyzer = integration_setup

    # 创建多个快照
    for day in range(1, 4):
        snapshot = Snapshot(
            snapshot_id=f"2026-04-{day:02d}T10:00:00",
            db_name="testdb",
            total_size_mb=100.0 + day * 50,
            tables=[
                TableStats("orders", "InnoDB", 1000 * day, 50.0 * day, 10.0 * day, 60.0 * day),
                TableStats("users", "InnoDB", 500 * day, 20.0 * day, 5.0 * day, 25.0 * day),
            ],
            slow_queries=[]
        )
        storage.save_snapshot(snapshot)

    # 验证存储
    snapshots = storage.list_snapshots("testdb")
    assert len(snapshots) == 3

    # 验证分析
    summary = analyzer.get_database_summary(snapshots)
    assert summary["db_name"] == "testdb"
    assert summary["total_size_mb"] == 250.0

    # 验证增长排行
    top = analyzer.top_growth_tables(snapshots, period_days=30)
    assert len(top) == 2
    assert top[0]["table_name"] == "orders"
    assert top[0]["growth_mb"] == 120.0  # 180 - 60

    # 验证趋势
    trend = analyzer.calculate_trend(snapshots)
    assert len(trend["labels"]) == 3
    assert trend["data"] == [150.0, 200.0, 250.0]
```

- [ ] **Step 2: 运行集成测试**

```bash
pytest tests/test_integration.py -v
```

Expected: 1 PASS

- [ ] **Step 3: 运行全部测试**

```bash
pytest tests/ -v
```

Expected: 全部 PASS（约 30+ 个测试）

- [ ] **Step 4: 创建 README.md**

```markdown
# MySQL 数据库增长监控工具

本地部署的 MySQL 数据库增长监控分析工具，支持命令行报告和 Web 仪表盘。

## 功能特性

- **定时采集**：每天自动采集数据库表级统计信息
- **增长分析**：环比/同比对比，TOP N 增长表排行
- **归档建议**：自动识别超大表并给出归档建议
- **慢查询关联**：分析 performance_schema 慢查询数据
- **Web 仪表盘**：交互式图表，支持趋势查看和表格搜索
- **报告导出**：支持 Excel 和 CSV 格式导出
- **增量采集**：只采集有变化的表，减少远程查询开销
- **数据保留**：自动清理超过保留期限的历史快照

## 快速开始

### 1. 安装依赖

```bash
pip install -r requirements.txt
```

### 2. 配置数据库连接

编辑 `config.yaml`，填入你的阿里云数据库连接信息：

```yaml
database:
  host: "rm-xxxx.mysql.rds.aliyuncs.com"
  port: 3306
  username: "readonly_user"
  password: "your_password"
  database_name: "your_database"
```

> **安全提示**：请使用只读权限账号，并确保 config.yaml 文件权限仅当前用户可读。

### 3. 运行方式

**方式一：完整模式（推荐）**
启动 Web 服务 + 定时调度：
```bash
python main.py
```
然后访问 http://127.0.0.1:8000

**方式二：仅生成报告**
```bash
python main.py --report
```

**方式三：仅启动 Web 服务**
```bash
python main.py --web-only
```

**方式四：手动触发采集**
```bash
python main.py --collect
```

## 配置说明

| 配置项 | 说明 | 默认值 |
|--------|------|--------|
| `database.*` | 数据库连接信息 | - |
| `scheduler.enabled` | 是否启用定时调度 | true |
| `scheduler.cron` | 调度 cron 表达式 | `0 2 * * *` |
| `storage.retention_days` | 历史数据保留天数 | 90 |
| `analysis.top_n` | TOP N 增长表数量 | 10 |
| `analysis.archive_threshold_gb` | 归档建议大小阈值 | 10 |
| `slow_query.enabled` | 是否采集慢查询 | true |
| `slow_query.threshold_seconds` | 慢查询时间阈值 | 1.0 |

## 项目结构

```
.
├── main.py              # 主入口
├── config.yaml          # 配置文件
├── core/                # 核心模块
│   ├── models.py        # 数据模型
│   ├── config.py        # 配置管理
│   ├── logger.py        # 日志
│   ├── collector.py     # 数据采集
│   ├── storage.py       # 历史存储
│   ├── analyzer.py      # 分析引擎
│   ├── reporter.py      # 报告生成
│   └── scheduler.py     # 定时调度
├── web/                 # Web 应用
│   ├── app.py           # FastAPI 路由
│   └── templates/       # HTML 模板
└── tests/               # 测试
```

## 测试

```bash
pytest tests/ -v
```

## 注意事项

- 数据库账号需要 `SELECT` 权限和 `PROCESS` 权限（用于读取 performance_schema）
- 确保本地可以访问阿里云的 MySQL 端口（通常为 3306）
- 首次运行会全量采集，后续为增量采集
```

- [ ] **Step 5: 运行全部测试最终确认**

```bash
pytest tests/ -v --tb=short
```

Expected: 全部 PASS

- [ ] **Step 6: 最终 Commit**

```bash
git add tests/test_integration.py README.md
git commit -m "test: add integration tests and documentation"
```

---

## 自审清单

### 1. Spec 覆盖检查

| Spec 需求 | 对应 Task |
|-----------|-----------|
| 定时采集远程 MySQL | Task 6 (collector), Task 11 (scheduler) |
| 整体增长趋势 | Task 7 (analyzer.calculate_trend) |
| 表级排名 | Task 7 (analyzer), Task 9 (Web API /api/tables) |
| 索引/数据占比 | Task 9 (Web dashboard pie chart) |
| 行数变化 | Task 6 (collector), Task 7 (analyzer) |
| 异常增长识别 | Task 7 (archive_suggestions) |
| 环比/同比 | Task 7 (calculate_growth) |
| TOP N 增长表 | Task 7 (top_growth_tables) |
| 归档建议 | Task 7 (archive_suggestions) |
| 慢查询关联 | Task 6 (collect_slow_queries), Task 7 (analyzer) |
| 报告导出 | Task 8 (reporter.export_excel/csv) |
| 数据保留策略 | Task 5 (storage.cleanup_old_snapshots) |
| CLI 报告 | Task 8 (generate_cli_report), Task 12 (main.py --report) |
| Web 仪表盘 | Task 9-10 (FastAPI + templates) |
| 增量采集 | Task 5 (storage.get_changed_tables), Task 6 |
| 日志体系 | Task 4 (logger.py) |

**覆盖结论：所有 spec 需求均有对应 Task 实现。**

### 2. Placeholder 扫描

- [x] 无 "TBD" / "TODO" / "implement later"
- [x] 无模糊描述如 "add appropriate error handling"
- [x] 每个测试都包含具体代码
- [x] 无 "Similar to Task N" 引用

### 3. 类型一致性检查

- [x] `TableStats.from_dict` / `to_dict` 在全文中一致
- [x] `Snapshot.snapshot_id` 格式统一为 `YYYY-MM-DDTHH:MM:SS`
- [x] `Storage.history_dir` 类型统一为 `str`（构造时转 `Path`）
- [x] `Analyzer._find_baseline_snapshot` 返回类型统一为 `Snapshot | None`
- [x] API 路由参数名与前端 JS 调用一致

---

## 执行选项

Plan complete and saved to `docs/superpowers/plans/2026-04-23-mysql-growth-monitor.md`.

**Two execution options:**

**1. Subagent-Driven (recommended)** - I dispatch a fresh subagent per task, review between tasks, fast iteration

**2. Inline Execution** - Execute tasks in this session using executing-plans, batch execution with checkpoints

**Which approach?**
