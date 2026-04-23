import json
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
