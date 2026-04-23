from unittest.mock import MagicMock, patch

import pytest

from core.config import Config
from core.scheduler import Scheduler


@pytest.fixture
def scheduler():
    config = Config(
        scheduler={"enabled": True, "cron": "0 2 * * *"},
        database={"database_name": "testdb"},
    )
    return Scheduler(config)


def test_scheduler_init(scheduler):
    assert scheduler.config.scheduler.cron == "0 2 * * *"


@patch("core.scheduler.BackgroundScheduler")
def test_start(mock_scheduler_class, scheduler):
    mock_scheduler = MagicMock()
    mock_scheduler_class.return_value = mock_scheduler

    scheduler.start()
    mock_scheduler.add_job.assert_called_once()
    mock_scheduler.start.assert_called_once()

    # Verify cron trigger was used
    call_args = mock_scheduler.add_job.call_args
    assert call_args[1]["trigger"] is not None  # CronTrigger
    assert call_args[1]["id"] == "daily_collection"


@patch("core.scheduler.BackgroundScheduler")
def test_stop(mock_scheduler_class, scheduler):
    mock_scheduler = MagicMock()
    mock_scheduler_class.return_value = mock_scheduler

    scheduler.start()
    scheduler.stop()
    mock_scheduler.shutdown.assert_called_once()


@patch("core.scheduler.BackgroundScheduler")
def test_start_disabled(mock_scheduler_class):
    config = Config(
        scheduler={"enabled": False, "cron": "0 2 * * *"},
    )
    scheduler = Scheduler(config)
    mock_scheduler = MagicMock()
    mock_scheduler_class.return_value = mock_scheduler

    scheduler.start()
    mock_scheduler.add_job.assert_not_called()
    mock_scheduler.start.assert_not_called()
