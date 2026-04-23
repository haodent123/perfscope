import logging

from core.config import Config
from core.logger import setup_logging, get_logger


def test_setup_logging():
    config = Config(
        logging={"level": "DEBUG", "file": "./test_logs/test.log", "max_size_mb": 1, "backup_count": 1}
    )
    logger = setup_logging(config)
    assert logger.name == "mysql_growth_monitor"
    assert logger.level == logging.DEBUG
    assert len(logger.handlers) >= 2  # console + file


def test_get_logger_returns_same_logger():
    logger1 = get_logger()
    logger2 = get_logger()
    assert logger1 is logger2
