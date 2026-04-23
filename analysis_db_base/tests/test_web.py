from unittest.mock import MagicMock, patch

import pytest
from fastapi.testclient import TestClient

from core.models import Snapshot, TableStats


@pytest.fixture
def mock_deps():
    mock_config = MagicMock()
    mock_config.database.database_name = "testdb"
    mock_config.analysis.top_n = 10
    mock_config.slow_query.threshold_seconds = 1.0

    mock_storage = MagicMock()
    mock_analyzer = MagicMock()
    mock_reporter = MagicMock()

    return {
        "config": mock_config,
        "storage": mock_storage,
        "analyzer": mock_analyzer,
        "reporter": mock_reporter,
    }


@patch("web.app.load_config")
@patch("web.app.Storage")
@patch("web.app.Analyzer")
@patch("web.app.Reporter")
def test_dashboard_api(mock_reporter_cls, mock_analyzer_cls, mock_storage_cls, mock_load_config, mock_deps):
    mock_load_config.return_value = mock_deps["config"]
    mock_storage_cls.return_value = mock_deps["storage"]
    mock_analyzer_cls.return_value = mock_deps["analyzer"]
    mock_reporter_cls.return_value = mock_deps["reporter"]

    snapshot = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=100.0,
        tables=[TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0)],
        slow_queries=[]
    )
    mock_deps["storage"].list_snapshots.return_value = [snapshot]
    mock_deps["analyzer"].get_database_summary.return_value = {
        "db_name": "testdb", "total_size_gb": 0.1, "table_count": 1,
        "growth_30d_mb": 10.0, "growth_30d_percent": 10.0,
    }
    mock_deps["analyzer"].top_growth_tables.return_value = []

    # Import and override module-level variables so routes use mocks
    import web.app
    web.app.config = mock_deps["config"]
    web.app.storage = mock_deps["storage"]
    web.app.analyzer = mock_deps["analyzer"]
    web.app.reporter = mock_deps["reporter"]

    from web.app import app
    client = TestClient(app)

    response = client.get("/api/dashboard")
    assert response.status_code == 200
    data = response.json()
    assert data["db_name"] == "testdb"
    assert data["table_count"] == 1


@patch("web.app.load_config")
@patch("web.app.Storage")
@patch("web.app.Analyzer")
@patch("web.app.Reporter")
def test_tables_api(mock_reporter_cls, mock_analyzer_cls, mock_storage_cls, mock_load_config, mock_deps):
    mock_load_config.return_value = mock_deps["config"]
    mock_storage_cls.return_value = mock_deps["storage"]
    mock_analyzer_cls.return_value = mock_deps["analyzer"]
    mock_reporter_cls.return_value = mock_deps["reporter"]

    snapshot = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=100.0,
        tables=[
            TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0),
            TableStats("users", "InnoDB", 500, 20.0, 5.0, 25.0),
        ],
        slow_queries=[]
    )
    mock_deps["storage"].list_snapshots.return_value = [snapshot]
    mock_deps["analyzer"].calculate_growth.return_value = {"tables": {}}
    mock_deps["analyzer"]._find_baseline_snapshot.return_value = None

    import web.app
    web.app.config = mock_deps["config"]
    web.app.storage = mock_deps["storage"]
    web.app.analyzer = mock_deps["analyzer"]
    web.app.reporter = mock_deps["reporter"]

    from web.app import app
    client = TestClient(app)

    response = client.get("/api/tables")
    assert response.status_code == 200
    data = response.json()
    assert len(data["tables"]) == 2


@patch("web.app.load_config")
@patch("web.app.Storage")
@patch("web.app.Analyzer")
@patch("web.app.Reporter")
def test_export_api(mock_reporter_cls, mock_analyzer_cls, mock_storage_cls, mock_load_config, mock_deps):
    mock_load_config.return_value = mock_deps["config"]
    mock_storage_cls.return_value = mock_deps["storage"]
    mock_analyzer_cls.return_value = mock_deps["analyzer"]
    mock_reporter_cls.return_value = mock_deps["reporter"]

    snapshot = Snapshot(
        snapshot_id="2026-04-23T10:00:00",
        db_name="testdb",
        total_size_mb=100.0,
        tables=[TableStats("orders", "InnoDB", 1000, 50.0, 10.0, 60.0)],
        slow_queries=[]
    )
    mock_deps["storage"].list_snapshots.return_value = [snapshot]
    mock_deps["storage"].load_latest_snapshot.return_value = snapshot
    mock_deps["reporter"].export.return_value = "/path/to/report.xlsx"

    import web.app
    web.app.config = mock_deps["config"]
    web.app.storage = mock_deps["storage"]
    web.app.analyzer = mock_deps["analyzer"]
    web.app.reporter = mock_deps["reporter"]

    from web.app import app
    client = TestClient(app)

    response = client.get("/api/export?format=excel")
    assert response.status_code == 200
    data = response.json()
    assert "file_path" in data
