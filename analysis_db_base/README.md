# MySQL Database Growth Monitor

A lightweight Python tool for monitoring MySQL database growth, analyzing table size trends, detecting slow queries, and providing archiving recommendations. Features a built-in web dashboard, scheduled collection, and report export capabilities.

## Features

| Feature | Description |
|---------|-------------|
| **定时采集** | Scheduled daily collection via cron-like expressions using APScheduler |
| **增长分析** | Track database and table-level growth over 7/30/90 day periods |
| **归档建议** | Smart archiving suggestions based on configurable size and growth thresholds |
| **慢查询关联** | Correlate table growth with slow query performance data from `performance_schema` |
| **Web 仪表盘** | Interactive FastAPI-based dashboard with trend charts and data tables |
| **报告导出** | Export reports to Excel and CSV formats |
| **增量采集** | Detect changed tables between snapshots to minimize processing |
| **数据保留** | Automatic cleanup of old snapshots based on retention policy |

## Quick Start

### 1. Install Dependencies

```bash
pip install -r requirements.txt
```

### 2. Configure

Copy `config.yaml` and update with your database credentials:

```yaml
database:
  host: "your-mysql-host"
  port: 3306
  username: "readonly_user"
  password: "your_password"
  database_name: "your_database"

scheduler:
  enabled: true
  cron: "0 2 * * *"   # Daily at 2:00 AM

storage:
  history_dir: "./data/history"
  retention_days: 90

analysis:
  top_n: 10
  archive_threshold_gb: 10.0
  archive_growth_threshold_gb: 1.0
```

### 3. Run

**Web dashboard (default):**
```bash
python main.py
```
Access the dashboard at `http://127.0.0.1:8000`

**Generate a one-time report:**
```bash
python main.py --report
```

**Manual collection only:**
```bash
python main.py --collect
```

**Web dashboard without scheduler:**
```bash
python main.py --web-only
```

## Configuration Reference

| Section | Option | Default | Description |
|---------|--------|---------|-------------|
| `database` | `host` | `localhost` | MySQL server hostname |
| `database` | `port` | `3306` | MySQL server port |
| `database` | `username` | `""` | Database username (read-only recommended) |
| `database` | `password` | `""` | Database password |
| `database` | `database_name` | `""` | Target database to monitor |
| `scheduler` | `enabled` | `true` | Enable automatic scheduled collection |
| `scheduler` | `cron` | `"0 2 * * *"` | Cron expression for schedule |
| `storage` | `history_dir` | `"./data/history"` | Directory for snapshot JSON files |
| `storage` | `retention_days` | `90` | Days to keep historical snapshots |
| `analysis` | `top_n` | `10` | Number of top growth tables to display |
| `analysis` | `archive_threshold_gb` | `10.0` | Minimum table size (GB) to trigger archive check |
| `analysis` | `archive_growth_threshold_gb` | `1.0` | Minimum growth (GB) to trigger archive suggestion |
| `slow_query` | `enabled` | `true` | Enable slow query collection |
| `slow_query` | `threshold_seconds` | `1.0` | Slow query threshold in seconds |
| `slow_query` | `top_n` | `20` | Number of slow queries to collect |
| `export` | `output_dir` | `"./data/reports"` | Directory for exported reports |
| `export` | `formats` | `["excel", "csv"]` | Enabled export formats |
| `logging` | `level` | `"INFO"` | Log level (DEBUG/INFO/WARNING/ERROR) |
| `logging` | `file` | `"./logs/app.log"` | Log file path |
| `logging` | `max_size_mb` | `10` | Max log file size before rotation |
| `logging` | `backup_count` | `5` | Number of rotated log files to keep |

## Project Structure

```
analysis_db_base/
|-- main.py                  # CLI entry point
|-- config.yaml              # Configuration file
|-- requirements.txt         # Python dependencies
|-- README.md                # This file
|
|-- core/                    # Core modules
|   |-- __init__.py
|   |-- analyzer.py          # Growth analysis engine
|   |-- collector.py         # MySQL data collector
|   |-- config.py            # Configuration dataclasses
|   |-- logger.py            # Logging setup
|   |-- models.py            # Data models (Snapshot, TableStats, SlowQuery)
|   |-- reporter.py          # Report generation (CLI, Excel, CSV)
|   |-- scheduler.py         # APScheduler wrapper
|   |-- storage.py           # Snapshot persistence (JSON files)
|
|-- web/                     # Web dashboard
|   |-- __init__.py
|   |-- app.py               # FastAPI application
|   |-- templates/
|   |   |-- base.html        # Base template
|   |   |-- dashboard.html   # Dashboard page
|
|-- tests/                   # Test suite
|   |-- __init__.py
|   |-- conftest.py          # Shared pytest fixtures
|   |-- test_analyzer.py     # Analyzer unit tests
|   |-- test_collector.py    # Collector unit tests
|   |-- test_config.py       # Config unit tests
|   |-- test_integration.py  # End-to-end integration tests
|   |-- test_logger.py       # Logger unit tests
|   |-- test_main.py         # CLI entry tests
|   |-- test_models.py       # Model tests
|   |-- test_reporter.py     # Reporter unit tests
|   |-- test_scheduler.py    # Scheduler unit tests
|   |-- test_storage.py      # Storage unit tests
|   |-- test_web.py          # Web API tests
|
|-- data/                    # Data directory (created at runtime)
|   |-- history/             # Snapshot JSON files
|   |-- reports/             # Exported reports
|
|-- logs/                    # Log files (created at runtime)
```

## Testing

Run the full test suite:

```bash
pytest tests/ -v
```

Run a specific test file:

```bash
pytest tests/test_analyzer.py -v
```

Run with coverage:

```bash
pytest tests/ -v --cov=core --cov=web
```

## Security Notes

- **Read-only account**: Use a MySQL user with only `SELECT` privileges on `information_schema` and `performance_schema`. The tool does not write to the database, but using a restricted account minimizes risk.
- **Config file permissions**: Ensure `config.yaml` has restrictive file permissions (`chmod 600`) since it contains database credentials.
- **No credential encryption**: Passwords in `config.yaml` are stored in plain text. For production deployments, consider using environment variables or a secrets manager.
- **Local web server**: The built-in web server (`uvicorn`) is intended for local/Intranet use. Do not expose port 8000 directly to the public internet without a reverse proxy and authentication.

## API Endpoints

The web dashboard exposes the following REST API:

| Endpoint | Method | Description |
|----------|--------|-------------|
| `/` | GET | Dashboard HTML page |
| `/api/dashboard` | GET | Summary + top growth tables |
| `/api/tables` | GET | Table list with sortable columns |
| `/api/tables/{name}/trend` | GET | Size trend for a specific table |
| `/api/growth/top` | GET | Top growth tables by period |
| `/api/slow-queries` | GET | Slow query list |
| `/api/archive-suggestions` | GET | Archive recommendations |
| `/api/collect` | POST | Trigger manual collection |
| `/api/export` | GET | Export latest snapshot report |
