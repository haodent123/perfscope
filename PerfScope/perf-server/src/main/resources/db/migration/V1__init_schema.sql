-- Project configuration
CREATE TABLE IF NOT EXISTS project_config (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)   NOT NULL UNIQUE,
    project_name    VARCHAR(128)  NOT NULL,
    description     VARCHAR(512)  DEFAULT '',
    default_threshold_ms BIGINT DEFAULT 1000,
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_project_id (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Interface threshold configuration
CREATE TABLE IF NOT EXISTS interface_config (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)   NOT NULL,
    interface_path  VARCHAR(256)  NOT NULL,
    http_method     VARCHAR(10)   NOT NULL DEFAULT 'GET',
    threshold_ms    BIGINT        NOT NULL DEFAULT 1000,
    stacktrace_threshold_ms BIGINT DEFAULT 5000,
    sampling_rate   DOUBLE        DEFAULT 1.0,
    alert_enabled   TINYINT       DEFAULT 1,
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_project_interface (project_id, interface_path(100), http_method),
    INDEX idx_project_id (project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Minute-level interface statistics
CREATE TABLE IF NOT EXISTS interface_stats_minute (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)   NOT NULL,
    interface_path  VARCHAR(256)  NOT NULL,
    http_method     VARCHAR(10)   NOT NULL DEFAULT 'GET',
    stat_time       DATETIME      NOT NULL COMMENT '精确到分钟',
    total_count     BIGINT        DEFAULT 0,
    slow_count      BIGINT        DEFAULT 0,
    error_count     BIGINT        DEFAULT 0,
    avg_ms          DOUBLE        DEFAULT 0,
    max_ms          BIGINT        DEFAULT 0,
    min_ms          BIGINT        DEFAULT 0,
    p50_ms          BIGINT        DEFAULT 0,
    p95_ms          BIGINT        DEFAULT 0,
    p99_ms          BIGINT        DEFAULT 0,
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_minute (project_id, interface_path(100), http_method, stat_time),
    INDEX idx_stat_time (stat_time),
    INDEX idx_project_time (project_id, stat_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
  COMMENT='分钟级接口统计，保留30天';

-- Slow request log (MySQL copy; ES is the primary query engine)
CREATE TABLE IF NOT EXISTS slow_request_log (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    trace_id        VARCHAR(64)   NOT NULL,
    project_id      VARCHAR(32)   NOT NULL,
    interface_path  VARCHAR(256)  NOT NULL,
    http_method     VARCHAR(10)   NOT NULL DEFAULT 'GET',
    status_code     SMALLINT      DEFAULT 200,
    duration_ms     BIGINT        NOT NULL,
    threshold_ms    BIGINT        NOT NULL DEFAULT 1000,
    request_params  MEDIUMTEXT    DEFAULT NULL,
    stack_trace     MEDIUMTEXT    DEFAULT NULL,
    client_ip       VARCHAR(64)   DEFAULT '',
    agent_version   VARCHAR(32)   DEFAULT '',
    created_at      TIMESTAMP(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    INDEX idx_project_time (project_id, created_at),
    INDEX idx_trace (trace_id),
    INDEX idx_interface (interface_path(100), created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Hour-level statistics (aggregated from minute stats)
CREATE TABLE IF NOT EXISTS interface_stats_hourly (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)   NOT NULL,
    interface_path  VARCHAR(256)  NOT NULL,
    http_method     VARCHAR(10)   NOT NULL DEFAULT 'GET',
    stat_date       DATE          NOT NULL,
    stat_hour       TINYINT       NOT NULL,
    total_count     BIGINT        DEFAULT 0,
    slow_count      BIGINT        DEFAULT 0,
    error_count     BIGINT        DEFAULT 0,
    avg_ms          DOUBLE        DEFAULT 0,
    max_ms          BIGINT        DEFAULT 0,
    p95_ms          BIGINT        DEFAULT 0,
    p99_ms          BIGINT        DEFAULT 0,
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_hour (project_id, interface_path(100), http_method, stat_date, stat_hour),
    INDEX idx_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4
  COMMENT='小时级聚合，保留90天';
