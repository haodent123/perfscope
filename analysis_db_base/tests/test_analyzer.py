import pytest

from core.analyzer import Analyzer
from core.config import Config
from core.models import Snapshot, TableStats


@pytest.fixture
def analyzer():
    config = Config(
        analysis={"top_n": 3, "archive_threshold_gb": 1.0, "archive_growth_threshold_gb": 0.5},
    )
    return Analyzer(config)


def test_calculate_growth(analyzer):
    current = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=200.0,
        tables=[
            TableStats("orders", "InnoDB", 2000, 100.0, 20.0, 120.0),
            TableStats("users", "InnoDB", 1000, 50.0, 10.0, 60.0),
        ],
        slow_queries=[]
    )
    previous = Snapshot(
        snapshot_id="2026-04-22T10:00:00",
        db_name="testdb",
        total_size_mb=150.0,
        tables=[
            TableStats("orders", "InnoDB", 1500, 80.0, 15.0, 95.0),
            TableStats("users", "InnoDB", 900, 40.0, 8.0, 48.0),
        ],
        slow_queries=[]
    )

    growth = analyzer.calculate_growth(current, previous)
    assert growth["total_size_mb"] == 50.0
    assert growth["total_size_percent"] == pytest.approx(33.33, 0.01)

    orders_growth = growth["tables"]["orders"]
    assert orders_growth["size_mb"] == 25.0
    assert orders_growth["row_count"] == 500


def test_top_growth_tables(analyzer):
    snapshots = [
        Snapshot(
            snapshot_id="2026-04-20T10:00:00",
            db_name="testdb",
            total_size_mb=100.0,
            tables=[
                TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0),
                TableStats("users", "InnoDB", 500, 20.0, 5.0, 25.0),
            ],
            slow_queries=[]
        ),
        Snapshot(
            snapshot_id="2026-04-23T10:00:00",
            db_name="testdb",
            total_size_mb=200.0,
            tables=[
                TableStats("orders", "InnoDB", 2000, 110.0, 20.0, 130.0),
                TableStats("users", "InnoDB", 700, 30.0, 8.0, 38.0),
            ],
            slow_queries=[]
        ),
    ]

    top = analyzer.top_growth_tables(snapshots, period_days=30)
    assert len(top) <= 3
    assert top[0]["table_name"] == "orders"
    assert top[0]["growth_mb"] == 70.0


def test_archive_suggestions(analyzer):
    current = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=2000.0,
        tables=[
            TableStats("orders", "InnoDB", 20000, 1200.0, 200.0, 1400.0),  # 1.4GB
            TableStats("users", "InnoDB", 1000, 50.0, 10.0, 60.0),
        ],
        slow_queries=[]
    )
    previous = Snapshot(
        snapshot_id="2026-03-23T10:00:00",
        db_name="testdb",
        total_size_mb=1000.0,
        tables=[
            TableStats("orders", "InnoDB", 15000, 800.0, 150.0, 950.0),
            TableStats("users", "InnoDB", 900, 40.0, 8.0, 48.0),
        ],
        slow_queries=[]
    )

    suggestions = analyzer.archive_suggestions(current, previous)
    assert len(suggestions) == 1
    assert suggestions[0]["table_name"] == "orders"
    assert "建议" in suggestions[0]["suggestion"]


def test_top_growth_tables_insufficient_data(analyzer):
    """Only one snapshot - cannot calculate growth"""
    snapshots = [
        Snapshot(
            snapshot_id="2026-04-23T10:00:00",
            db_name="testdb",
            total_size_mb=100.0,
            tables=[TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0)],
            slow_queries=[]
        ),
    ]
    top = analyzer.top_growth_tables(snapshots, period_days=30)
    assert len(top) == 0


def test_calculate_period_growth(analyzer):
    snapshots = [
        Snapshot("2026-04-01T10:00:00", "testdb", 100.0, [
            TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0)
        ], []),
        Snapshot("2026-04-15T10:00:00", "testdb", 150.0, [
            TableStats("orders", "InnoDB", 1500, 80.0, 15.0, 95.0)
        ], []),
        Snapshot("2026-04-23T10:00:00", "testdb", 200.0, [
            TableStats("orders", "InnoDB", 2000, 110.0, 20.0, 130.0)
        ], []),
    ]

    current = snapshots[-1]
    baseline = analyzer._find_baseline_snapshot(snapshots, days=30)
    assert baseline is not None
    assert baseline.snapshot_id == "2026-04-01T10:00:00"

    growth = analyzer.calculate_growth(current, baseline)
    assert growth["total_size_mb"] == 100.0


def test_get_database_summary(analyzer):
    snapshots = [
        Snapshot("2026-04-20T10:00:00", "testdb", 100.0, [
            TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0),
            TableStats("users", "InnoDB", 500, 20.0, 5.0, 25.0),
        ], []),
        Snapshot("2026-04-23T10:00:00", "testdb", 200.0, [
            TableStats("orders", "InnoDB", 2000, 110.0, 20.0, 130.0),
            TableStats("users", "InnoDB", 700, 30.0, 8.0, 38.0),
        ], []),
    ]

    summary = analyzer.get_database_summary(snapshots)
    assert summary["db_name"] == "testdb"
    assert summary["total_size_mb"] == 200.0
    assert summary["table_count"] == 2
    assert summary["data_size_mb"] == 140.0  # 110 + 30
    assert summary["index_size_mb"] == 28.0   # 20 + 8
