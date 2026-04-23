import logging
import sys
from logging.handlers import RotatingFileHandler
from pathlib import Path

from core.config import Config, LoggingConfig

LOGGER_NAME = "mysql_growth_monitor"


def setup_logging(config: Config | None = None) -> logging.Logger:
    logger = logging.getLogger(LOGGER_NAME)

    # Avoid duplicate handlers
    if logger.handlers:
        return logger

    # Use provided config or defaults
    if config is None:
        config = Config()

    # Handle both LoggingConfig objects and plain dicts
    logging_config = config.logging
    if isinstance(logging_config, dict):
        logging_config = LoggingConfig(**logging_config)

    # Set level from config
    level = getattr(logging, logging_config.level.upper(), logging.INFO)
    logger.setLevel(level)

    # Formatter
    formatter = logging.Formatter(
        "%(asctime)s - %(name)s - %(levelname)s - %(message)s"
    )

    # Console handler (stdout)
    console_handler = logging.StreamHandler(sys.stdout)
    console_handler.setFormatter(formatter)
    logger.addHandler(console_handler)

    # File handler (rotating)
    log_file = Path(logging_config.file)
    log_file.parent.mkdir(parents=True, exist_ok=True)

    max_bytes = logging_config.max_size_mb * 1024 * 1024
    file_handler = RotatingFileHandler(
        log_file,
        maxBytes=max_bytes,
        backupCount=logging_config.backup_count,
        encoding="utf-8",
    )
    file_handler.setFormatter(formatter)
    logger.addHandler(file_handler)

    return logger


def get_logger() -> logging.Logger:
    return logging.getLogger(LOGGER_NAME)
