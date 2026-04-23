"""Integration test: verify end-to-end storage -> analysis flow"""
import tempfile

import pytest

from core.analyzer import Analyzer
from core.config import Config
from core.models import Snapshot, TableStats
from core.storage import Storage


@pytest.fixture
def integration_setup():
    """Set up integration test environment"""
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
    """Test complete storage -> analysis flow"""
    config, storage, analyzer = integration_setup

    # Create multiple snapshots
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

    # Verify storage
    snapshots = storage.list_snapshots("testdb")
    assert len(snapshots) == 3

    # Verify analysis
    summary = analyzer.get_database_summary(snapshots)
    assert summary["db_name"] == "testdb"
    assert summary["total_size_mb"] == 250.0

    # Verify growth ranking
    top = analyzer.top_growth_tables(snapshots, period_days=30)
    assert len(top) == 2
    assert top[0]["table_name"] == "orders"
    assert top[0]["growth_mb"] == 120.0  # 180 - 60

    # Verify trend
    trend = analyzer.calculate_trend(snapshots)
    assert len(trend["labels"]) == 3
    assert trend["data"] == [150.0, 200.0, 250.0]
