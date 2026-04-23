from __future__ import annotations

from datetime import datetime, timedelta

from core.config import AnalysisConfig, Config
from core.models import Snapshot, TableStats


class Analyzer:
    def __init__(self, config: Config):
        self.config = config
        # Handle case where analysis is passed as dict in tests
        if isinstance(config.analysis, dict):
            self._analysis = AnalysisConfig(**config.analysis)
        else:
            self._analysis = config.analysis

    def _find_baseline_snapshot(self, snapshots: list[Snapshot], days: int) -> Snapshot | None:
        """Find the snapshot closest to but not after (current_time - days)."""
        if not snapshots:
            return None

        # Sort snapshots by snapshot_id (datetime string)
        sorted_snapshots = sorted(snapshots, key=lambda s: s.snapshot_id)
        current = sorted_snapshots[-1]
        current_time = datetime.strptime(current.snapshot_id, "%Y-%m-%dT%H:%M:%S")
        target_time = current_time - timedelta(days=days)

        baseline = None
        for snap in sorted_snapshots:
            snap_time = datetime.strptime(snap.snapshot_id, "%Y-%m-%dT%H:%M:%S")
            if snap_time <= target_time:
                baseline = snap
            else:
                break

        # If no snapshot is older than target, fall back to earliest snapshot
        if baseline is None and len(sorted_snapshots) > 0:
            baseline = sorted_snapshots[0]

        return baseline

    def calculate_growth(self, current: Snapshot, previous: Snapshot | None) -> dict:
        """Calculate growth between current and previous snapshots."""
        if previous is None:
            return {
                "total_size_mb": 0.0,
                "total_size_percent": 0.0,
                "tables": {},
            }

        total_size_mb = round(current.total_size_mb - previous.total_size_mb, 2)
        if previous.total_size_mb > 0:
            total_size_percent = round((total_size_mb / previous.total_size_mb) * 100, 2)
        else:
            total_size_percent = 0.0

        prev_tables = {t.table_name: t for t in previous.tables}
        tables_growth = {}

        for curr_table in current.tables:
            prev_table = prev_tables.get(curr_table.table_name)
            if prev_table:
                size_mb = round(curr_table.total_size_mb - prev_table.total_size_mb, 2)
                if prev_table.total_size_mb > 0:
                    size_percent = round((size_mb / prev_table.total_size_mb) * 100, 2)
                else:
                    size_percent = 0.0
                row_count = curr_table.row_count - prev_table.row_count
                data_size_mb = round(curr_table.data_size_mb - prev_table.data_size_mb, 2)
                index_size_mb = round(curr_table.index_size_mb - prev_table.index_size_mb, 2)
            else:
                size_mb = round(curr_table.total_size_mb, 2)
                size_percent = 0.0
                row_count = curr_table.row_count
                data_size_mb = round(curr_table.data_size_mb, 2)
                index_size_mb = round(curr_table.index_size_mb, 2)

            tables_growth[curr_table.table_name] = {
                "size_mb": size_mb,
                "size_percent": size_percent,
                "row_count": row_count,
                "data_size_mb": data_size_mb,
                "index_size_mb": index_size_mb,
            }

        return {
            "total_size_mb": total_size_mb,
            "total_size_percent": total_size_percent,
            "tables": tables_growth,
        }

    def top_growth_tables(self, snapshots: list[Snapshot], period_days: int = 30) -> list[dict]:
        """Return top N tables by growth amount."""
        if len(snapshots) < 2:
            return []

        sorted_snapshots = sorted(snapshots, key=lambda s: s.snapshot_id)
        current = sorted_snapshots[-1]
        baseline = self._find_baseline_snapshot(snapshots, days=period_days)

        if baseline is None:
            baseline = sorted_snapshots[0]

        growth = self.calculate_growth(current, baseline)
        top_n = self._analysis.top_n

        table_growths = []
        curr_tables = {t.table_name: t for t in current.tables}
        base_tables = {t.table_name: t for t in baseline.tables}

        for table_name, g in growth["tables"].items():
            curr_table = curr_tables.get(table_name)
            base_table = base_tables.get(table_name)
            if curr_table and base_table:
                table_growths.append({
                    "table_name": table_name,
                    "current_size_mb": round(curr_table.total_size_mb, 2),
                    "growth_mb": g["size_mb"],
                    "growth_percent": g["size_percent"],
                    "row_growth": g["row_count"],
                    "engine": curr_table.engine,
                })

        table_growths.sort(key=lambda x: x["growth_mb"], reverse=True)
        return table_growths[:top_n]

    def archive_suggestions(self, current: Snapshot, previous: Snapshot | None) -> list[dict]:
        """Return tables that exceed archive thresholds with suggestions."""
        suggestions = []
        archive_threshold_mb = self._analysis.archive_threshold_gb * 1024
        growth_threshold_mb = self._analysis.archive_growth_threshold_gb

        prev_tables = {t.table_name: t for t in previous.tables} if previous else {}

        for table in current.tables:
            if table.total_size_mb < archive_threshold_mb:
                continue

            prev_table = prev_tables.get(table.table_name)
            if prev_table:
                growth_mb = table.total_size_mb - prev_table.total_size_mb
            else:
                growth_mb = table.total_size_mb

            if growth_mb < growth_threshold_mb:
                continue

            if table.row_count > 10_000_000:
                suggestion = f"建议对表 {table.table_name} 按日期进行分区归档"
            else:
                suggestion = f"建议清理表 {table.table_name} 中的历史数据"

            suggestions.append({
                "table_name": table.table_name,
                "current_size_mb": round(table.total_size_mb, 2),
                "growth_mb": round(growth_mb, 2),
                "suggestion": suggestion,
            })

        return suggestions

    def calculate_trend(self, snapshots: list[Snapshot], table_name: str | None = None) -> dict:
        """Return trend data for chart rendering."""
        sorted_snapshots = sorted(snapshots, key=lambda s: s.snapshot_id)

        labels = []
        data = []

        for snap in sorted_snapshots:
            labels.append(snap.snapshot_id[:10])
            if table_name:
                table = next((t for t in snap.tables if t.table_name == table_name), None)
                data.append(round(table.total_size_mb, 2) if table else 0.0)
            else:
                data.append(round(snap.total_size_mb, 2))

        return {"labels": labels, "data": data}

    def get_database_summary(self, snapshots: list[Snapshot]) -> dict:
        """Return comprehensive database summary."""
        if not snapshots:
            return {
                "db_name": "",
                "total_size_mb": 0.0,
                "total_size_gb": 0.0,
                "table_count": 0,
                "growth_7d_mb": 0.0,
                "growth_30d_mb": 0.0,
                "growth_30d_percent": 0.0,
                "data_size_mb": 0.0,
                "index_size_mb": 0.0,
                "snapshot_time": "",
            }

        sorted_snapshots = sorted(snapshots, key=lambda s: s.snapshot_id)
        current = sorted_snapshots[-1]

        # Calculate data and index sizes from current snapshot tables
        data_size_mb = sum(t.data_size_mb for t in current.tables)
        index_size_mb = sum(t.index_size_mb for t in current.tables)

        # Calculate growths
        baseline_7d = self._find_baseline_snapshot(snapshots, days=7)
        baseline_30d = self._find_baseline_snapshot(snapshots, days=30)

        growth_7d = self.calculate_growth(current, baseline_7d)
        growth_30d = self.calculate_growth(current, baseline_30d)

        return {
            "db_name": current.db_name,
            "total_size_mb": round(current.total_size_mb, 2),
            "total_size_gb": round(current.total_size_mb / 1024, 2),
            "table_count": len(current.tables),
            "growth_7d_mb": growth_7d["total_size_mb"],
            "growth_30d_mb": growth_30d["total_size_mb"],
            "growth_30d_percent": growth_30d["total_size_percent"],
            "data_size_mb": round(data_size_mb, 2),
            "index_size_mb": round(index_size_mb, 2),
            "snapshot_time": current.snapshot_id,
        }
