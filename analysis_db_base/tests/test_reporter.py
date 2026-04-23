import os
import tempfile

import pytest

from core.config import Config, ExportConfig
from core.models import Snapshot, TableStats, SlowQuery
from core.reporter import Reporter


@pytest.fixture
def reporter():
    config = Config(
        export=ExportConfig(output_dir="./test_data/reports", formats=["excel", "csv"]),
    )
    return Reporter(config)


@pytest.fixture
def sample_snapshot():
    return Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=40960.0,
        tables=[
            TableStats("orders", "InnoDB", 15000000, 20480.0, 5120.0, 25600.0),
            TableStats("users", "InnoDB", 1000000, 1024.0, 256.0, 1280.0),
        ],
        slow_queries=[
            SlowQuery("abc123", "SELECT * FROM orders WHERE id = ?", 125, 2.5, 8.3)
        ]
    )


def test_generate_cli_report(reporter, sample_snapshot):
    summary = {
        "db_name": "testdb",
        "total_size_gb": 40.0,
        "table_count": 2,
        "growth_30d_mb": 5324.8,
        "growth_30d_percent": 14.9,
        "snapshot_time": "2026-04-23T10:00:00",
    }
    top_growth = [
        {"table_name": "orders", "current_size_mb": 25600.0, "growth_mb": 3276.8, "growth_percent": 14.7},
    ]
    slow_queries = sample_snapshot.slow_queries
    archive_suggestions = [
        {"table_name": "orders", "current_size_mb": 25600.0, "growth_mb": 3276.8, "suggestion": "建议归档"},
    ]

    report = reporter.generate_cli_report(
        summary, top_growth, slow_queries, archive_suggestions
    )
    assert "testdb" in report
    assert "orders" in report
    assert "建议归档" in report
    assert "SELECT * FROM orders" in report


def test_export_excel(reporter, sample_snapshot):
    with tempfile.TemporaryDirectory() as tmpdir:
        reporter.config.export.output_dir = tmpdir
        path = reporter.export_excel(sample_snapshot)
        assert os.path.exists(path)
        assert path.endswith(".xlsx")


def test_export_csv(reporter, sample_snapshot):
    with tempfile.TemporaryDirectory() as tmpdir:
        reporter.config.export.output_dir = tmpdir
        path = reporter.export_csv(sample_snapshot)
        assert os.path.exists(path)
        assert path.endswith(".csv")


def test_export_csv_content(reporter, sample_snapshot):
    with tempfile.TemporaryDirectory() as tmpdir:
        reporter.config.export.output_dir = tmpdir
        path = reporter.export_csv(sample_snapshot)
        with open(path, "r", encoding="utf-8") as f:
            content = f.read()
        assert "orders" in content
        assert "users" in content


def test_export_dispatcher(reporter, sample_snapshot):
    with tempfile.TemporaryDirectory() as tmpdir:
        reporter.config.export.output_dir = tmpdir
        path = reporter.export(sample_snapshot, "excel")
        assert path.endswith(".xlsx")

        path = reporter.export(sample_snapshot, "csv")
        assert path.endswith(".csv")


def test_export_invalid_format(reporter, sample_snapshot):
    with pytest.raises(ValueError):
        reporter.export(sample_snapshot, "pdf")
