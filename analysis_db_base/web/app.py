from __future__ import annotations

from pathlib import Path

from fastapi import FastAPI, Query
from fastapi.responses import HTMLResponse
from fastapi.templating import Jinja2Templates
from starlette.requests import Request

from core.analyzer import Analyzer
from core.config import load_config
from core.logger import setup_logging
from core.reporter import Reporter
from core.storage import Storage

# Module-level initialization
config = load_config()
storage = Storage(
    history_dir=config.storage.history_dir,
    retention_days=config.storage.retention_days,
)
analyzer = Analyzer(config)
reporter = Reporter(config)

app = FastAPI(title="MySQL Growth Monitor")

templates_dir = Path(__file__).parent / "templates"
templates = Jinja2Templates(directory=str(templates_dir))


@app.get("/", response_class=HTMLResponse)
def dashboard(request: Request):
    return templates.TemplateResponse("dashboard.html", {"request": request})


@app.get("/api/dashboard")
def api_dashboard():
    snapshots = storage.list_snapshots(config.database.database_name)
    summary = analyzer.get_database_summary(snapshots)
    top_growth = analyzer.top_growth_tables(snapshots, period_days=30)[:3]
    return {
        **summary,
        "top_growth_tables": top_growth,
    }


@app.get("/api/tables")
def api_tables(
    sort: str = Query("size", pattern="^(size|growth|rows)$"),
    order: str = Query("desc", pattern="^(asc|desc)$"),
):
    snapshots = storage.list_snapshots(config.database.database_name)
    if not snapshots:
        return {"tables": []}

    sorted_snapshots = sorted(snapshots, key=lambda s: s.snapshot_id)
    current = sorted_snapshots[-1]
    baseline = analyzer._find_baseline_snapshot(snapshots, days=30)
    growth = analyzer.calculate_growth(current, baseline)

    sort_key_map = {
        "size": "total_size_mb",
        "growth": "growth_mb",
        "rows": "row_count",
    }
    sort_key = sort_key_map.get(sort, "total_size_mb")
    reverse = order == "desc"

    tables_data = []
    for table in current.tables:
        table_growth = growth["tables"].get(table.table_name, {})
        tables_data.append({
            "table_name": table.table_name,
            "engine": table.engine,
            "row_count": table.row_count,
            "data_size_mb": table.data_size_mb,
            "index_size_mb": table.index_size_mb,
            "total_size_mb": table.total_size_mb,
            "growth_mb": table_growth.get("size_mb", 0.0),
            "growth_percent": table_growth.get("size_percent", 0.0),
            "row_growth": table_growth.get("row_count", 0),
        })

    tables_data.sort(key=lambda x: x[sort_key], reverse=reverse)
    return {"tables": tables_data}


@app.get("/api/tables/{table_name}/trend")
def api_table_trend(
    table_name: str,
    days: int = Query(30, ge=7, le=365),
):
    snapshots = storage.list_snapshots(config.database.database_name)
    trend = analyzer.calculate_trend(snapshots, table_name=table_name)
    return trend


@app.get("/api/growth/top")
def api_growth_top(
    period: str = Query("30d", pattern="^(7d|30d|90d)$"),
    n: int = Query(10, ge=1, le=50),
):
    period_days = int(period[:-1])
    snapshots = storage.list_snapshots(config.database.database_name)
    top = analyzer.top_growth_tables(snapshots, period_days=period_days)[:n]
    return {"tables": top}


@app.get("/api/slow-queries")
def api_slow_queries(
    threshold: float = Query(1.0, gt=0),
):
    snapshot = storage.load_latest_snapshot(config.database.database_name)
    if snapshot is None:
        return {"queries": []}

    queries = [
        {
            "digest": q.digest,
            "query_sample": q.query_sample,
            "count": q.count,
            "avg_time_sec": q.avg_time_sec,
            "max_time_sec": q.max_time_sec,
        }
        for q in snapshot.slow_queries
        if q.avg_time_sec >= threshold
    ]
    return {"queries": queries}


@app.get("/api/archive-suggestions")
def api_archive_suggestions():
    snapshots = storage.list_snapshots(config.database.database_name)
    if len(snapshots) < 1:
        return {"suggestions": []}

    sorted_snapshots = sorted(snapshots, key=lambda s: s.snapshot_id)
    current = sorted_snapshots[-1]
    baseline = analyzer._find_baseline_snapshot(snapshots, days=30)
    suggestions = analyzer.archive_suggestions(current, baseline)
    return {"suggestions": suggestions}


@app.post("/api/collect")
def api_collect():
    from core.collector import Collector

    setup_logging(config)
    collector = Collector(config)
    snapshot = collector.collect()
    storage.save_snapshot(snapshot)
    deleted = storage.cleanup_old_snapshots(snapshot.db_name)
    return {
        "success": True,
        "snapshot_id": snapshot.snapshot_id,
        "table_count": len(snapshot.tables),
        "deleted_old_snapshots": deleted,
    }


@app.get("/api/export")
def api_export(
    format: str = Query("excel", pattern="^(excel|csv)$"),
):
    snapshot = storage.load_latest_snapshot(config.database.database_name)
    if snapshot is None:
        return {"error": "No snapshot available"}

    file_path = reporter.export(snapshot, format)
    return {"file_path": file_path}
