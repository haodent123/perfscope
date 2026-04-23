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
            snapshot_id=f"2026-04-{20+i:02d}T10:00:00",
            db_name="testdb",
            total_size_mb=100.0 + i * 10,
            tables=[],
            slow_queries=[]
        )
        temp_storage.save_snapshot(snapshot)

    snapshots = temp_storage.list_snapshots("testdb")
    assert len(snapshots) == 3
    # Newest first
    assert snapshots[0].snapshot_id == "2026-04-22T10:00:00"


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
    # Create old snapshots (simulate by creating files with old mtime)
    for i in range(5):
        snapshot = Snapshot(
            snapshot_id=f"2026-03-{10+i:02d}T10:00:00",
            db_name="testdb",
            total_size_mb=100.0,
            tables=[],
            slow_queries=[]
        )
        temp_storage.save_snapshot(snapshot)
        # Set mtime to 60 days ago
        path = temp_storage._get_snapshot_path("testdb", snapshot.snapshot_id)
        old_time = datetime.now().timestamp() - 60 * 86400
        os.utime(path, (old_time, old_time))

    # Execute cleanup
    deleted = temp_storage.cleanup_old_snapshots("testdb")
    assert deleted == 5

    snapshots = temp_storage.list_snapshots("testdb")
    assert len(snapshots) == 0


def test_get_changed_tables(temp_storage):
    current = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=200.0,
        tables=[
            TableStats("orders", "InnoDB", 2000, 100.0, 20.0, 120.0),
            TableStats("users", "InnoDB", 1000, 50.0, 10.0, 60.0),
            TableStats("new_table", "InnoDB", 500, 25.0, 5.0, 30.0),
        ],
        slow_queries=[]
    )
    previous = Snapshot(
        snapshot_id="2026-04-22T10:00:00",
        db_name="testdb",
        total_size_mb=150.0,
        tables=[
            TableStats("orders", "InnoDB", 1500, 80.0, 15.0, 95.0),
            TableStats("users", "InnoDB", 1000, 50.0, 10.0, 60.0),  # unchanged
            TableStats("old_table", "InnoDB", 300, 15.0, 3.0, 18.0),
        ],
        slow_queries=[]
    )

    changed = temp_storage.get_changed_tables(current, previous, size_threshold_mb=1.0, row_threshold=100)
    assert "orders" in changed  # size changed +25MB > threshold
    assert "new_table" in changed  # new table
    assert "old_table" in changed  # deleted table
    assert "users" not in changed  # unchanged
