from __future__ import annotations

import csv
import os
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
        lines = []
        lines.append("=" * 60)
        lines.append(f"数据库: {summary.get('db_name', 'N/A')}")
        lines.append(f"总大小: {summary.get('total_size_gb', 0):.2f} GB")
        lines.append(f"表数量: {summary.get('table_count', 0)}")
        lines.append(f"30天增长: {summary.get('growth_30d_mb', 0):.2f} MB ({summary.get('growth_30d_percent', 0):.2f}%)")
        lines.append(f"快照时间: {summary.get('snapshot_time', 'N/A')}")
        lines.append("=" * 60)

        lines.append("")
        lines.append("TOP 增长表")
        lines.append("-" * 60)
        for item in top_growth:
            lines.append(
                f"  {item['table_name']}: {item['current_size_mb']:.2f} MB "
                f"(+{item['growth_mb']:.2f} MB, +{item['growth_percent']:.2f}%)"
            )

        lines.append("")
        lines.append("慢查询")
        lines.append("-" * 60)
        for sq in slow_queries:
            lines.append(f"  SQL: {sq.query_sample}")
            lines.append(f"  次数: {sq.count}, 平均: {sq.avg_time_sec:.2f}s, 最大: {sq.max_time_sec:.2f}s")
            lines.append("")

        lines.append("")
        lines.append("归档建议")
        lines.append("-" * 60)
        for item in archive_suggestions:
            lines.append(
                f"  {item['table_name']}: {item['current_size_mb']:.2f} MB "
                f"(+{item['growth_mb']:.2f} MB) -> {item['suggestion']}"
            )

        lines.append("")
        lines.append("=" * 60)
        return "\n".join(lines)

    def export_excel(self, snapshot: Snapshot) -> str:
        output_dir = Path(self.config.export.output_dir)
        output_dir.mkdir(parents=True, exist_ok=True)
        timestamp = datetime.now().strftime("%Y%m%d")
        filename = f"report_{snapshot.db_name}_{timestamp}.xlsx"
        path = output_dir / filename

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

        slow_data = []
        for sq in snapshot.slow_queries:
            slow_data.append({
                "摘要": sq.digest,
                "示例SQL": sq.query_sample,
                "执行次数": sq.count,
                "平均时间(s)": sq.avg_time_sec,
                "最大时间(s)": sq.max_time_sec,
            })

        with pd.ExcelWriter(path, engine="openpyxl") as writer:
            pd.DataFrame(table_data).to_excel(writer, sheet_name="表统计", index=False)
            pd.DataFrame(slow_data).to_excel(writer, sheet_name="慢查询", index=False)

        return str(path)

    def export_csv(self, snapshot: Snapshot) -> str:
        output_dir = Path(self.config.export.output_dir)
        output_dir.mkdir(parents=True, exist_ok=True)
        timestamp = datetime.now().strftime("%Y%m%d")
        filename = f"report_{snapshot.db_name}_{timestamp}.csv"
        path = output_dir / filename

        with open(path, "w", newline="", encoding="utf-8") as f:
            writer = csv.writer(f)
            writer.writerow(["快照时间", snapshot.snapshot_id])
            writer.writerow(["数据库", snapshot.db_name])
            writer.writerow(["总大小(MB)", snapshot.total_size_mb])
            writer.writerow([])
            writer.writerow(["表名", "引擎", "行数", "数据大小(MB)", "索引大小(MB)", "总大小(MB)"])
            for t in snapshot.tables:
                writer.writerow([
                    t.table_name,
                    t.engine,
                    t.row_count,
                    t.data_size_mb,
                    t.index_size_mb,
                    t.total_size_mb,
                ])
            writer.writerow([])
            writer.writerow(["摘要", "示例SQL", "执行次数", "平均时间(s)", "最大时间(s)"])
            for sq in snapshot.slow_queries:
                writer.writerow([
                    sq.digest,
                    sq.query_sample,
                    sq.count,
                    sq.avg_time_sec,
                    sq.max_time_sec,
                ])

        return str(path)

    def export(self, snapshot: Snapshot, fmt: str) -> str:
        if fmt == "excel":
            return self.export_excel(snapshot)
        elif fmt == "csv":
            return self.export_csv(snapshot)
        else:
            raise ValueError(f"Unsupported export format: {fmt}")
