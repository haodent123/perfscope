import os
import tempfile

import pytest

from core.config import Config, load_config


@pytest.fixture
def sample_config_file():
    content = """
database:
  host: "test.mysql.com"
  port: 3306
  username: "testuser"
  password: "testpass"
  database_name: "testdb"
scheduler:
  enabled: true
  cron: "0 2 * * *"
storage:
  history_dir: "./test_data/history"
  retention_days: 30
analysis:
  top_n: 5
  archive_threshold_gb: 5.0
  archive_growth_threshold_gb: 0.5
slow_query:
  enabled: true
  threshold_seconds: 2.0
  top_n: 10
export:
  output_dir: "./test_data/reports"
  formats: ["excel"]
logging:
  level: "DEBUG"
  file: "./test_logs/app.log"
  max_size_mb: 5
  backup_count: 3
"""
    with tempfile.NamedTemporaryFile(mode="w", suffix=".yaml", delete=False) as f:
        f.write(content)
        path = f.name
    yield path
    os.unlink(path)


def test_load_config(sample_config_file):
    config = load_config(sample_config_file)
    assert config.database.host == "test.mysql.com"
    assert config.database.port == 3306
    assert config.scheduler.cron == "0 2 * * *"
    assert config.storage.retention_days == 30
    assert config.analysis.top_n == 5
    assert config.logging.level == "DEBUG"


def test_config_default_values():
    """Test default values"""
    config = Config()
    assert config.database.port == 3306
    assert config.scheduler.enabled is True
    assert config.storage.retention_days == 90


def test_load_config_file_not_found():
    with pytest.raises(FileNotFoundError):
        load_config("/nonexistent/path/config.yaml")
