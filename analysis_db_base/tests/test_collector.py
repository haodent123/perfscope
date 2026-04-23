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
    assert "table_schema" in query


def test_build_slow_query(collector):
    query = collector._build_slow_query(threshold_seconds=1.0)
    assert "performance_schema.events_statements_summary_by_digest" in query
    assert "avg_timer_wait" in query


@patch("core.collector.pymysql.connect")
def test_connect(mock_connect, collector):
    mock_conn = MagicMock()
    mock_connect.return_value = mock_conn

    conn = collector.connect()
    assert conn is not None
    mock_connect.assert_called_once()
    call_kwargs = mock_connect.call_args[1]
    assert call_kwargs["host"] == "test.mysql.com"
    assert call_kwargs["port"] == 3306
    assert call_kwargs["user"] == "testuser"


@patch("core.collector.pymysql.connect")
def test_collect_table_stats(mock_connect, collector):
    mock_conn = MagicMock()
    mock_cursor = MagicMock()
    mock_cursor.fetchall.return_value = [
        {
            "table_name": "orders",
            "engine": "InnoDB",
            "table_rows": 15000000,
            "data_length": 21474836480,  # 20480 MB
            "index_length": 5368709120,   # 5120 MB
        },
        {
            "table_name": "users",
            "engine": "InnoDB",
            "table_rows": 1000000,
            "data_length": 1073741824,
            "index_length": 268435456,
        },
    ]
    # Mock context manager behavior
    mock_conn.__enter__ = MagicMock(return_value=mock_conn)
    mock_conn.__exit__ = MagicMock(return_value=False)
    mock_conn.cursor.return_value.__enter__ = MagicMock(return_value=mock_cursor)
    mock_conn.cursor.return_value.__exit__ = MagicMock(return_value=False)
    mock_connect.return_value = mock_conn

    stats = collector.collect_table_stats()
    assert len(stats) == 2
    assert stats[0].table_name == "orders"
    assert stats[0].data_size_mb == 20480.0
    assert stats[0].index_size_mb == 5120.0
    assert stats[0].total_size_mb == 25600.0
    assert stats[1].table_name == "users"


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
