-- LLM Analysis Task table
CREATE TABLE IF NOT EXISTS analysis_task (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    project_id      VARCHAR(32)   NOT NULL,
    interface_path  VARCHAR(256)  NOT NULL,
    http_method     VARCHAR(10)   NOT NULL DEFAULT 'GET',

    -- Task status
    status          VARCHAR(16)   DEFAULT 'PENDING' COMMENT 'PENDING|RUNNING|SUCCESS|FAILED|CANCELLED',

    -- Input context
    code_hash       VARCHAR(64)   DEFAULT '' COMMENT '源码哈希，用于缓存',
    slow_samples    JSON          DEFAULT NULL COMMENT '慢请求样本',
    trend_data      JSON          DEFAULT NULL COMMENT '趋势数据',
    source_code     MEDIUMTEXT    DEFAULT NULL COMMENT '提取的源码',

    -- LLM result
    result_json     JSON          DEFAULT NULL COMMENT 'LLM 分析结果',
    suggestions     JSON          DEFAULT NULL COMMENT '优化建议列表',
    bottleneck      VARCHAR(512)  DEFAULT '' COMMENT '瓶颈定位',
    confidence      INT           DEFAULT 0 COMMENT '置信度 0-100',

    -- Cost tracking
    model_provider  VARCHAR(32)   DEFAULT '' COMMENT '使用的模型提供商',
    tokens_used     INT           DEFAULT 0 COMMENT 'Token 消耗',
    cost_usd        DECIMAL(10,6) DEFAULT 0 COMMENT '成本 USD',

    -- Feedback
    feedback_helpful TINYINT      DEFAULT NULL COMMENT '用户反馈: 1 helpful, 0 not helpful',
    feedback_comment VARCHAR(512)  DEFAULT NULL,

    -- Timing
    started_at      TIMESTAMP     DEFAULT NULL,
    completed_at    TIMESTAMP     DEFAULT NULL,
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    INDEX idx_project_interface (project_id, interface_path(100)),
    INDEX idx_status (status),
    INDEX idx_created (created_at),
    INDEX idx_code_hash (code_hash)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
