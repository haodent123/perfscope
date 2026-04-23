from __future__ import annotations

from apscheduler.schedulers.background import BackgroundScheduler
from apscheduler.triggers.cron import CronTrigger

from core.collector import Collector
from core.config import Config
from core.logger import get_logger
from core.storage import Storage


class Scheduler:
    def __init__(self, config: Config):
        self.config = config
        self.logger = get_logger()
        self._scheduler = None

    def _job(self) -> None:
        """Internal method that runs the collection."""
        try:
            collector = Collector(self.config)
            storage = Storage(
                history_dir=self.config.storage.history_dir,
                retention_days=self.config.storage.retention_days,
            )

            snapshot = collector.collect()
            storage.save_snapshot(snapshot)
            storage.cleanup_old_snapshots(snapshot.db_name)

            self.logger.info(
                f"Scheduled collection completed: {snapshot.snapshot_id} "
                f"for {snapshot.db_name}"
            )
        except Exception as e:
            self.logger.error(f"Scheduled collection failed: {e}")

    def _get_scheduler_attr(self, attr: str):
        """Handle both SchedulerConfig objects and plain dicts."""
        scheduler_config = self.config.scheduler
        if isinstance(scheduler_config, dict):
            return scheduler_config.get(attr)
        return getattr(scheduler_config, attr)

    def start(self) -> None:
        """Start the scheduler with a cron job for daily collection."""
        if not self._get_scheduler_attr("enabled"):
            self.logger.info("Scheduler is disabled, not starting.")
            return

        if self._scheduler is None:
            self._scheduler = BackgroundScheduler()

        cron = self._get_scheduler_attr("cron")
        trigger = CronTrigger.from_crontab(cron)
        self._scheduler.add_job(
            self._job,
            trigger=trigger,
            id="daily_collection",
        )
        self._scheduler.start()
        self.logger.info(f"Scheduler started with cron: {cron}")

    def stop(self) -> None:
        """Shut down the scheduler."""
        if self._scheduler is not None:
            self._scheduler.shutdown()
            self.logger.info("Scheduler stopped.")
