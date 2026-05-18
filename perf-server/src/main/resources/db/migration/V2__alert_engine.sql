-- Alert rules configuration
CREATE TABLE IF NOT EXISTS alert_rule (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)   NOT NULL,
    name            VARCHAR(128)  NOT NULL,
    description     VARCHAR(512)  DEFAULT '',
    rule_type       VARCHAR(32)   NOT NULL COMMENT 'threshold|consecutive|window|trend|dead',
    rule_config     JSON          NOT NULL COMMENT '规则参数',
    severity        VARCHAR(16)   DEFAULT 'WARNING' COMMENT 'WARNING|CRITICAL',
    channels        JSON          NOT NULL COMMENT '通知渠道配置',

    -- 收敛配置
    throttle_minutes INT          DEFAULT 10 COMMENT '同规则同目标最小间隔(分钟)',
    silence_enabled  TINYINT      DEFAULT 0 COMMENT '是否支持静默',
    silence_max_hours INT         DEFAULT 24 COMMENT '最大静默时长',

    -- 生效时间
    schedule_type   VARCHAR(16)   DEFAULT 'ALWAYS' COMMENT 'ALWAYS|WORKING_HOURS|CUSTOM',
    schedule_config JSON          DEFAULT NULL COMMENT '生效时间配置',

    enabled         TINYINT       DEFAULT 1,
    created_by      VARCHAR(64)   NOT NULL DEFAULT 'system',
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_project (project_id),
    INDEX idx_enabled (enabled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Alert events (firing history)
CREATE TABLE IF NOT EXISTS alert_event (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    rule_id         BIGINT        NOT NULL,
    project_id      VARCHAR(32)   NOT NULL,
    rule_name       VARCHAR(128)  NOT NULL,
    rule_type       VARCHAR(32)   NOT NULL,
    severity        VARCHAR(16)   NOT NULL,
    status          VARCHAR(16)   DEFAULT 'FIRING' COMMENT 'FIRING|ACKNOWLEDGED|RESOLVED|SILENCED|CLOSED',

    -- 触发上下文
    interface_path  VARCHAR(256)  DEFAULT '',
    http_method     VARCHAR(10)   DEFAULT '',
    duration_ms     BIGINT        DEFAULT 0,
    threshold_ms    BIGINT        DEFAULT 0,
    sample_trace_id VARCHAR(64)   DEFAULT '',

    -- 聚合统计
    slow_count      INT           DEFAULT 0,
    total_count     INT           DEFAULT 0,
    slow_rate       DOUBLE        DEFAULT 0,

    -- 通知状态
    notified        TINYINT       DEFAULT 0,
    notify_channels JSON          DEFAULT NULL,

    -- 状态变更记录
    acknowledged_at TIMESTAMP     DEFAULT NULL,
    acknowledged_by VARCHAR(64)   DEFAULT NULL,
    resolved_at     TIMESTAMP     DEFAULT NULL,
    resolved_reason VARCHAR(64)   DEFAULT NULL,
    closed_at       TIMESTAMP     DEFAULT NULL,

    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_rule (rule_id),
    INDEX idx_project_status (project_id, status),
    INDEX idx_created (created_at),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
