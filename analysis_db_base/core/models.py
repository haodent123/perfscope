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
        return json.dumps(self.to_dict(), ensure_ascii=False)

    @classmethod
    def from_json(cls, json_str: str) -> Snapshot:
        return cls.from_dict(json.loads(json_str))
