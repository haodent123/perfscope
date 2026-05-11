-- freight module database initialization
-- 10 tables for freight rate analysis system

CREATE TABLE IF NOT EXISTS freight_customer (
    id BIGINT(20) NOT NULL COMMENT '主键',
    customer_code VARCHAR(32) DEFAULT NULL COMMENT '客户编码',
    customer_name VARCHAR(128) NOT NULL COMMENT '客户名称',
    customer_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '客户类型：CONTAINER/BULK',
    contact_person VARCHAR(64) DEFAULT NULL COMMENT '联系人',
    phone VARCHAR(32) DEFAULT NULL COMMENT '联系电话',
    email VARCHAR(64) DEFAULT NULL COMMENT '邮箱',
    industry VARCHAR(32) DEFAULT NULL COMMENT '所属行业',
    source VARCHAR(32) DEFAULT 'MANUAL' COMMENT '来源：MANUAL/IMPORT',
    create_by VARCHAR(64) DEFAULT NULL, create_time DATETIME DEFAULT NULL,
    update_by VARCHAR(64) DEFAULT NULL, update_time DATETIME DEFAULT NULL,
    sys_org_code VARCHAR(64) DEFAULT NULL, sys_company_code VARCHAR(64) DEFAULT NULL,
    PRIMARY KEY (id), INDEX idx_name (customer_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户档案';

CREATE TABLE IF NOT EXISTS freight_port (
    id BIGINT(20) NOT NULL COMMENT '主键',
    port_code VARCHAR(32) NOT NULL COMMENT '港口代码（如 CNSHA）',
    port_name VARCHAR(64) DEFAULT NULL COMMENT '港口中文名',
    port_name_en VARCHAR(64) DEFAULT NULL COMMENT '港口英文名',
    country VARCHAR(32) DEFAULT NULL COMMENT '国家',
    region VARCHAR(32) DEFAULT NULL COMMENT '区域（如 东北亚）',
    port_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '港口类型：CONTAINER/BULK/GENERAL',
    create_by VARCHAR(64) DEFAULT NULL, create_time DATETIME DEFAULT NULL,
    update_by VARCHAR(64) DEFAULT NULL, update_time DATETIME DEFAULT NULL,
    sys_org_code VARCHAR(64) DEFAULT NULL, sys_company_code VARCHAR(64) DEFAULT NULL,
    PRIMARY KEY (id), UNIQUE KEY uk_port_code (port_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='港口基础表';

CREATE TABLE IF NOT EXISTS freight_route (
    id BIGINT(20) NOT NULL COMMENT '主键',
    route_code VARCHAR(32) NOT NULL COMMENT '航线代码',
    route_name VARCHAR(64) DEFAULT NULL COMMENT '航线名称',
    transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '运输类型：CONTAINER/BULK',
    port_from VARCHAR(32) DEFAULT NULL COMMENT '启运港代码',
    port_to VARCHAR(32) DEFAULT NULL COMMENT '目的港代码',
    transit_port VARCHAR(32) DEFAULT NULL COMMENT '中转港',
    container_type VARCHAR(16) DEFAULT NULL COMMENT '箱型：FCL/LCL',
    cargo_type VARCHAR(32) DEFAULT NULL COMMENT '商品类型：IronOre/Coal/Grain等',
    vessel_type VARCHAR(32) DEFAULT NULL COMMENT '船型：Capesize/Panamax等',
    distance_nm INT DEFAULT NULL COMMENT '海里数',
    create_by VARCHAR(64) DEFAULT NULL, create_time DATETIME DEFAULT NULL,
    update_by VARCHAR(64) DEFAULT NULL, update_time DATETIME DEFAULT NULL,
    sys_org_code VARCHAR(64) DEFAULT NULL, sys_company_code VARCHAR(64) DEFAULT NULL,
    PRIMARY KEY (id), UNIQUE KEY uk_route_code (route_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='航线基础表';

CREATE TABLE IF NOT EXISTS freight_index (
    id BIGINT(20) NOT NULL COMMENT '主键',
    index_name VARCHAR(32) DEFAULT NULL COMMENT '指数名称（SCFI/CCFI/NCFI/BDI）',
    index_code VARCHAR(32) DEFAULT NULL COMMENT '指数代码',
    route_code VARCHAR(32) DEFAULT NULL COMMENT '关联航线',
    port_from VARCHAR(32) DEFAULT NULL COMMENT '启运港',
    port_to VARCHAR(32) DEFAULT NULL COMMENT '目的港',
    transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT 'CONTAINER/BULK',
    index_date DATE NOT NULL COMMENT '指数日期',
    index_value DECIMAL(12,2) DEFAULT NULL COMMENT '指数值',
    unit VARCHAR(16) DEFAULT 'USD/TEU' COMMENT '单位',
    data_source VARCHAR(64) DEFAULT NULL COMMENT '数据来源',
    remark VARCHAR(255) DEFAULT NULL,
    create_by VARCHAR(64) DEFAULT NULL, create_time DATETIME DEFAULT NULL,
    update_by VARCHAR(64) DEFAULT NULL, update_time DATETIME DEFAULT NULL,
    sys_org_code VARCHAR(64) DEFAULT NULL, sys_company_code VARCHAR(64) DEFAULT NULL,
    PRIMARY KEY (id),
    INDEX idx_route_date (route_code, index_date),
    INDEX idx_index_date (index_name, index_date),
    INDEX idx_transport (transport_type, index_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='外部运价指数';

CREATE TABLE IF NOT EXISTS freight_quote_history (
    id BIGINT(20) NOT NULL COMMENT '主键',
    customer_id VARCHAR(64) DEFAULT NULL COMMENT '客户ID',
    customer_name VARCHAR(128) DEFAULT NULL COMMENT '客户名称',
    route_code VARCHAR(32) DEFAULT NULL COMMENT '航线代码',
    port_from VARCHAR(32) DEFAULT NULL COMMENT '启运港',
    port_to VARCHAR(32) DEFAULT NULL COMMENT '目的港',
    transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT 'CONTAINER/BULK',
    period_start DATE DEFAULT NULL COMMENT '船期/周期起',
    period_end DATE DEFAULT NULL COMMENT '船期/周期止',
    cost_price DECIMAL(12,2) DEFAULT NULL COMMENT '成本价',
    quote_price DECIMAL(12,2) DEFAULT NULL COMMENT '报价/投标价',
    bid_result TINYINT DEFAULT 0 COMMENT '中标结果：0-未中 1-已中',
    bid_date DATE DEFAULT NULL COMMENT '投标日期',
    volume INT DEFAULT NULL COMMENT '货量（TEU 或 吨）',
    cargo_type VARCHAR(32) DEFAULT NULL COMMENT '货类',
    remark VARCHAR(255) DEFAULT NULL,
    create_by VARCHAR(64) DEFAULT NULL, create_time DATETIME DEFAULT NULL,
    update_by VARCHAR(64) DEFAULT NULL, update_time DATETIME DEFAULT NULL,
    sys_org_code VARCHAR(64) DEFAULT NULL, sys_company_code VARCHAR(64) DEFAULT NULL,
    PRIMARY KEY (id),
    INDEX idx_customer_route (customer_id, route_code, bid_date),
    INDEX idx_transport_route (transport_type, route_code, bid_date),
    INDEX idx_period (period_start, period_end),
    INDEX idx_bid_result (bid_result)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='历史报价库';

CREATE TABLE IF NOT EXISTS freight_forecast (
    id BIGINT(20) NOT NULL COMMENT '主键',
    route_code VARCHAR(32) NOT NULL COMMENT '航线代码',
    transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT 'CONTAINER/BULK',
    period_start DATE DEFAULT NULL COMMENT '预测周期起',
    period_end DATE DEFAULT NULL COMMENT '预测周期止',
    forecast_cost DECIMAL(12,2) DEFAULT NULL COMMENT '预测成本',
    forecast_quote_low DECIMAL(12,2) DEFAULT NULL COMMENT '建议报价下限',
    forecast_quote_high DECIMAL(12,2) DEFAULT NULL COMMENT '建议报价上限',
    forecast_model VARCHAR(32) DEFAULT 'LINEAR' COMMENT '预测模型',
    confidence DECIMAL(5,2) DEFAULT NULL COMMENT '置信度',
    remark VARCHAR(255) DEFAULT NULL,
    create_by VARCHAR(64) DEFAULT NULL, create_time DATETIME DEFAULT NULL,
    update_by VARCHAR(64) DEFAULT NULL, update_time DATETIME DEFAULT NULL,
    sys_org_code VARCHAR(64) DEFAULT NULL, sys_company_code VARCHAR(64) DEFAULT NULL,
    PRIMARY KEY (id), UNIQUE KEY uk_route_period (route_code, period_start, period_end)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='航线价格预测';

CREATE TABLE IF NOT EXISTS freight_customer_strategy (
    id BIGINT(20) NOT NULL COMMENT '主键',
    customer_id VARCHAR(64) DEFAULT NULL COMMENT '客户ID',
    customer_name VARCHAR(128) DEFAULT NULL COMMENT '客户名称',
    route_code VARCHAR(32) DEFAULT NULL COMMENT '航线代码',
    transport_type VARCHAR(16) DEFAULT 'CONTAINER',
    period_start DATE DEFAULT NULL COMMENT '周期起',
    period_end DATE DEFAULT NULL COMMENT '周期止',
    market_index_avg DECIMAL(12,2) DEFAULT NULL COMMENT '同期市场均价',
    customer_avg_cost DECIMAL(12,2) DEFAULT NULL COMMENT '该客户历史平均成本',
    customer_avg_quote DECIMAL(12,2) DEFAULT NULL COMMENT '该客户历史平均报价',
    customer_win_rate DECIMAL(5,2) DEFAULT NULL COMMENT '该客户历史中标率',
    suggested_cost DECIMAL(12,2) DEFAULT NULL COMMENT '预测本次成本',
    suggested_quote DECIMAL(12,2) DEFAULT NULL COMMENT '建议报价',
    expected_profit DECIMAL(12,2) DEFAULT NULL COMMENT '预期毛利',
    win_probability VARCHAR(16) DEFAULT NULL COMMENT '中标概率评估（高/中/低）',
    strategy_text TEXT COMMENT '策略文字说明',
    create_by VARCHAR(64) DEFAULT NULL, create_time DATETIME DEFAULT NULL,
    update_by VARCHAR(64) DEFAULT NULL, update_time DATETIME DEFAULT NULL,
    sys_org_code VARCHAR(64) DEFAULT NULL, sys_company_code VARCHAR(64) DEFAULT NULL,
    PRIMARY KEY (id), INDEX idx_customer (customer_id, route_code), INDEX idx_period (period_start, period_end)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户报价策略';

CREATE TABLE IF NOT EXISTS freight_calculate_log (
    id BIGINT(20) NOT NULL COMMENT '主键',
    customer_id VARCHAR(64) DEFAULT NULL COMMENT '客户ID',
    customer_name VARCHAR(128) DEFAULT NULL COMMENT '客户名称',
    route_code VARCHAR(32) DEFAULT NULL COMMENT '航线代码',
    transport_type VARCHAR(16) DEFAULT 'CONTAINER',
    input_cost DECIMAL(12,2) DEFAULT NULL COMMENT '输入成本',
    input_quote DECIMAL(12,2) DEFAULT NULL COMMENT '输入报价（场景A）',
    target_win_rate TINYINT DEFAULT NULL COMMENT '目标中标率（场景B）',
    suggested_quote_50 DECIMAL(12,2) DEFAULT NULL COMMENT '50%中标率建议价',
    suggested_quote_80 DECIMAL(12,2) DEFAULT NULL COMMENT '80%中标率建议价',
    suggested_quote_95 DECIMAL(12,2) DEFAULT NULL COMMENT '95%中标率建议价',
    profit_estimate DECIMAL(12,2) DEFAULT NULL COMMENT '预估毛利',
    result_type TINYINT DEFAULT NULL COMMENT '1-验证合理性 2-反推报价',
    calc_reason TEXT COMMENT '系统评判理由',
    create_by VARCHAR(64) DEFAULT NULL, create_time DATETIME DEFAULT NULL,
    update_by VARCHAR(64) DEFAULT NULL, update_time DATETIME DEFAULT NULL,
    sys_org_code VARCHAR(64) DEFAULT NULL, sys_company_code VARCHAR(64) DEFAULT NULL,
    PRIMARY KEY (id), INDEX idx_customer_route (customer_id, route_code, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报价测算记录';

CREATE TABLE IF NOT EXISTS freight_collection_config (
    id BIGINT(20) NOT NULL COMMENT '主键',
    index_name VARCHAR(32) NOT NULL COMMENT '指数名称',
    source_url VARCHAR(255) DEFAULT NULL COMMENT '数据源URL',
    collect_type VARCHAR(16) DEFAULT 'MANUAL' COMMENT '采集方式：API/SPIDER/FILE/MANUAL',
    cron_expr VARCHAR(32) DEFAULT '0 0 9 * * ?' COMMENT '定时表达式',
    enabled TINYINT DEFAULT 1 COMMENT '是否启用',
    last_collect_time DATETIME DEFAULT NULL COMMENT '上次采集时间',
    last_collect_status VARCHAR(16) DEFAULT NULL COMMENT '上次采集状态',
    config_json TEXT COMMENT '扩展配置（JSON）',
    remark VARCHAR(255) DEFAULT NULL,
    create_by VARCHAR(64) DEFAULT NULL, create_time DATETIME DEFAULT NULL,
    update_by VARCHAR(64) DEFAULT NULL, update_time DATETIME DEFAULT NULL,
    sys_org_code VARCHAR(64) DEFAULT NULL, sys_company_code VARCHAR(64) DEFAULT NULL,
    PRIMARY KEY (id), UNIQUE KEY uk_index_name (index_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据采集配置';

CREATE TABLE IF NOT EXISTS freight_import_log (
    id BIGINT(20) NOT NULL COMMENT '主键',
    import_type VARCHAR(16) NOT NULL COMMENT '导入类型：INDEX/QUOTE/CUSTOMER/PORT/ROUTE',
    file_name VARCHAR(128) DEFAULT NULL COMMENT '文件名',
    total_rows INT DEFAULT 0 COMMENT '总条数',
    success_rows INT DEFAULT 0 COMMENT '成功条数',
    fail_rows INT DEFAULT 0 COMMENT '失败条数',
    fail_reason TEXT COMMENT '失败原因摘要',
    status VARCHAR(16) DEFAULT 'PROCESSING' COMMENT '状态',
    create_by VARCHAR(64) DEFAULT NULL, create_time DATETIME DEFAULT NULL,
    update_by VARCHAR(64) DEFAULT NULL, update_time DATETIME DEFAULT NULL,
    sys_org_code VARCHAR(64) DEFAULT NULL, sys_company_code VARCHAR(64) DEFAULT NULL,
    PRIMARY KEY (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='批量导入日志';
