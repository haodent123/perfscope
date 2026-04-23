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

    def __post_init__(self):
        if isinstance(self.database, dict):
            self.database = DatabaseConfig(**self.database)
        if isinstance(self.scheduler, dict):
            self.scheduler = SchedulerConfig(**self.scheduler)
        if isinstance(self.storage, dict):
            self.storage = StorageConfig(**self.storage)
        if isinstance(self.analysis, dict):
            self.analysis = AnalysisConfig(**self.analysis)
        if isinstance(self.slow_query, dict):
            self.slow_query = SlowQueryConfig(**self.slow_query)
        if isinstance(self.export, dict):
            self.export = ExportConfig(**self.export)
        if isinstance(self.logging, dict):
            self.logging = LoggingConfig(**self.logging)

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
        raise FileNotFoundError(f"Configuration file not found: {path}")

    with config_path.open("r", encoding="utf-8") as f:
        raw = yaml.safe_load(f)

    return Config.from_dict(raw or {})
