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
        safe_id = snapshot_id.replace(":", "-")
        return self.history_dir / f"{db_name}_{safe_id}.json"

    def save_snapshot(self, snapshot: Snapshot) -> None:
        path = self._get_snapshot_path(snapshot.db_name, snapshot.snapshot_id)
        with open(path, "w", encoding="utf-8") as f:
            f.write(snapshot.to_json())

    def load_snapshot(self, path: Path) -> Snapshot | None:
        if not path.exists():
            return None
        try:
            with open(path, "r", encoding="utf-8") as f:
                data = json.load(f)
            return Snapshot.from_dict(data)
        except (json.JSONDecodeError, KeyError, OSError):
            return None

    def load_latest_snapshot(self, db_name: str) -> Snapshot | None:
        paths = self.list_snapshot_paths(db_name)
        if not paths:
            return None
        return self.load_snapshot(paths[0])

    def load_snapshot_by_date(self, db_name: str, date_str: str) -> Snapshot | None:
        paths = self.list_snapshot_paths(db_name)
        for path in paths:
            if date_str in path.name:
                return self.load_snapshot(path)
        return None

    def list_snapshot_paths(self, db_name: str) -> list[Path]:
        pattern = f"{db_name}_*.json"
        paths = list(self.history_dir.glob(pattern))
        paths.sort(key=lambda p: p.stat().st_mtime, reverse=True)
        return paths

    def list_snapshots(self, db_name: str) -> list[Snapshot]:
        paths = self.list_snapshot_paths(db_name)
        snapshots = []
        for path in paths:
            snapshot = self.load_snapshot(path)
            if snapshot is not None:
                snapshots.append(snapshot)
        return snapshots

    def cleanup_old_snapshots(self, db_name: str) -> int:
        cutoff = datetime.now().timestamp() - self.retention_days * 86400
        paths = self.list_snapshot_paths(db_name)
        deleted = 0
        for path in paths:
            if path.stat().st_mtime < cutoff:
                os.remove(path)
                deleted += 1
        return deleted

    def get_changed_tables(
        self,
        current: Snapshot,
        previous: Snapshot | None,
        size_threshold_mb: float = 1.0,
        row_threshold: int = 1000,
    ) -> list[str]:
        if previous is None:
            return [t.table_name for t in current.tables]

        prev_tables = {t.table_name: t for t in previous.tables}
        curr_tables = {t.table_name: t for t in current.tables}

        changed = []

        # Detect new or modified tables
        for name, curr in curr_tables.items():
            if name not in prev_tables:
                changed.append(name)
                continue
            prev = prev_tables[name]
            size_diff = abs(curr.total_size_mb - prev.total_size_mb)
            row_diff = abs(curr.row_count - prev.row_count)
            if size_diff >= size_threshold_mb or row_diff >= row_threshold:
                changed.append(name)

        # Detect deleted tables
        for name in prev_tables:
            if name not in curr_tables:
                changed.append(name)

        return changed
