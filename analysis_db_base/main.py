from __future__ import annotations

import argparse
import sys

from core.analyzer import Analyzer
from core.collector import Collector
from core.config import load_config
from core.logger import get_logger, setup_logging
from core.reporter import Reporter
from core.scheduler import Scheduler
from core.storage import Storage


def run_report(config_path: str = "config.yaml") -> None:
    """Load config, collect data, and generate a CLI report."""
    config = load_config(config_path)
    setup_logging(config)
    logger = get_logger()

    storage = Storage(
        history_dir=config.storage.history_dir,
        retention_days=config.storage.retention_days,
    )
    analyzer = Analyzer(config)
    reporter = Reporter(config)

    collector = Collector(config)
    snapshot = collector.collect()

    storage.save_snapshot(snapshot)
    storage.cleanup_old_snapshots(snapshot.db_name)

    snapshots = storage.list_snapshots(snapshot.db_name)
    summary = analyzer.get_database_summary(snapshots)
    top_growth = analyzer.top_growth_tables(snapshots, period_days=30)
    archive_suggestions = analyzer.archive_suggestions(
        snapshot, storage.load_latest_snapshot(snapshot.db_name)
    )

    report = reporter.generate_cli_report(
        summary, top_growth, snapshot.slow_queries, archive_suggestions
    )
    print(report)

    if "excel" in config.export.formats:
        path = reporter.export_excel(snapshot)
        logger.info(f"Excel report exported: {path}")


def run_web(config_path: str = "config.yaml", web_only: bool = False) -> None:
    """Start the web dashboard (and scheduler if enabled)."""
    config = load_config(config_path)
    setup_logging(config)
    logger = get_logger()

    if not web_only and config.scheduler.enabled:
        scheduler = Scheduler(config)
        scheduler.start()

    logger.info("Starting web server on http://127.0.0.1:8000")
    import uvicorn
    uvicorn.run("web.app:app", host="127.0.0.1", port=8000)


def run_collect(config_path: str = "config.yaml") -> None:
    """Trigger a manual data collection."""
    config = load_config(config_path)
    setup_logging(config)
    logger = get_logger()

    storage = Storage(
        history_dir=config.storage.history_dir,
        retention_days=config.storage.retention_days,
    )
    collector = Collector(config)
    snapshot = collector.collect()

    storage.save_snapshot(snapshot)
    storage.cleanup_old_snapshots(snapshot.db_name)

    logger.info(f"Collection completed: {snapshot.snapshot_id}")
    print(f"Collection completed: {snapshot.snapshot_id} ({len(snapshot.tables)} tables)")


def main() -> None:
    parser = argparse.ArgumentParser(description="MySQL Growth Monitor")
    parser.add_argument(
        "--config", "-c",
        default="config.yaml",
        help="config file path (default: config.yaml)",
    )
    parser.add_argument(
        "--report", "-r",
        action="store_true",
        help="generate report and exit",
    )
    parser.add_argument(
        "--web-only", "-w",
        action="store_true",
        help="start web without scheduler",
    )
    parser.add_argument(
        "--collect",
        action="store_true",
        help="manual collection trigger",
    )

    args = parser.parse_args()

    try:
        if args.report:
            run_report(args.config)
        elif args.collect:
            run_collect(args.config)
        else:
            run_web(args.config, web_only=args.web_only)
    except KeyboardInterrupt:
        print("\nInterrupted by user.")
        sys.exit(0)
    except Exception as e:
        print(f"Error: {e}")
        sys.exit(1)


if __name__ == "__main__":
    main()
