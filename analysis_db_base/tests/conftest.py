import pytest
from core.config import Config


@pytest.fixture
def test_config():
    return Config(
        database={"host": "test.mysql.com", "port": 3306, "username": "test", "password": "test", "database_name": "testdb"},
        storage={"history_dir": "./test_data/history", "retention_days": 30},
        logging={"level": "DEBUG", "file": "./test_logs/app.log", "max_size_mb": 1, "backup_count": 1},
    )
