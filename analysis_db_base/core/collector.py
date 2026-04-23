from __future__ import annotations

from datetime import datetime

import pymysql
from pymysql.cursors import DictCursor

from core.config import Config
from core.logger import get_logger
from core.models import SlowQuery, Snapshot, TableStats

BYTES_TO_MB = 1024 * 1024
PICOS_TO_SEC = 1e12


class Collector:
    def __init__(self, config: Config):
        self.config = config
        self.logger = get_logger()

    def connect(self):
        db = self.config.database
        if isinstance(db, dict):
            return pymysql.connect(
                host=db["host"],
                port=db["port"],
                user=db["username"],
                password=db["password"],
                database="information_schema",
                cursorclass=DictCursor,
            )
        return pymysql.connect(
            host=db.host,
            port=db.port,
            user=db.username,
            password=db.password,
            database="information_schema",
            cursorclass=DictCursor,
        )

    def _build_table_stats_query(self) -> str:
        db_name = (
            self.config.database.database_name
            if hasattr(self.config.database, "database_name")
            else self.config.database["database_name"]
        )
        return (
            "SELECT table_name, engine, table_rows, data_length, index_length "
            "FROM information_schema.TABLES "
            f"WHERE table_schema = '{db_name}'"
        )

    def _build_slow_query(self, threshold_seconds: float) -> str:
        threshold_picos = int(threshold_seconds * PICOS_TO_SEC)
        return (
            "SELECT digest, digest_text, count_star, avg_timer_wait, max_timer_wait "
            "FROM performance_schema.events_statements_summary_by_digest "
            f"WHERE avg_timer_wait > {threshold_picos}"
        )

    def collect_table_stats(self) -> list[TableStats]:
        query = self._build_table_stats_query()
        with self.connect() as conn:
            with conn.cursor() as cursor:
                cursor.execute(query)
                rows = cursor.fetchall()

        stats = []
        for row in rows:
            data_size_mb = round(row["data_length"] / BYTES_TO_MB, 2)
            index_size_mb = round(row["index_length"] / BYTES_TO_MB, 2)
            total_size_mb = round(data_size_mb + index_size_mb, 2)
            row_count = row["table_rows"] if row["table_rows"] is not None else 0
            stats.append(
                TableStats(
                    table_name=row["table_name"],
                    engine=row["engine"],
                    row_count=row_count,
                    data_size_mb=data_size_mb,
                    index_size_mb=index_size_mb,
                    total_size_mb=total_size_mb,
                )
            )
        return stats

    def collect_slow_queries(self, threshold_seconds: float, top_n: int = 20) -> list[SlowQuery]:
        query = self._build_slow_query(threshold_seconds)
        try:
            with self.connect() as conn:
                with conn.cursor() as cursor:
                    cursor.execute(query)
                    rows = cursor.fetchall()
        except Exception as e:
            self.logger.error(f"Failed to collect slow queries: {e}")
            return []

        queries = []
        for row in rows[:top_n]:
            queries.append(
                SlowQuery(
                    digest=row["digest"],
                    query_sample=row["digest_text"],
                    count=row["count_star"],
                    avg_time_sec=round(row["avg_timer_wait"] / PICOS_TO_SEC, 2),
                    max_time_sec=round(row["max_timer_wait"] / PICOS_TO_SEC, 2),
                )
            )
        return queries

    def collect(self) -> Snapshot:
        snapshot_id = datetime.now().strftime("%Y-%m-%dT%H:%M:%S")
        tables = self.collect_table_stats()
        total_size_mb = round(sum(t.total_size_mb for t in tables), 2)

        slow_queries = []
        if self.config.slow_query.enabled:
            slow_queries = self.collect_slow_queries(
                threshold_seconds=self.config.slow_query.threshold_seconds,
                top_n=self.config.slow_query.top_n,
            )

        return Snapshot(
            snapshot_id=snapshot_id,
            db_name=self.config.database.database_name,
            total_size_mb=total_size_mb,
            tables=tables,
            slow_queries=slow_queries,
        )
