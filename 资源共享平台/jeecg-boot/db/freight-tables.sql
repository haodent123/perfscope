-- ========================================================
-- 运价智能分析与报价系统 — 数据库表结构
-- 模块: jeecg-module-freight
-- 日期: 2026-05-12
-- ========================================================

-- --------------------------------------------------------
-- 1. 港口基础表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_port (
    id BIGINT PRIMARY KEY COMMENT '主键（雪花ID）',
    port_code VARCHAR(32) NOT NULL COMMENT '港口代码（如 CNSHA）',
    port_name VARCHAR(64) COMMENT '港口中文名',
    port_name_en VARCHAR(64) COMMENT '港口英文名',
    country VARCHAR(32) COMMENT '国家',
    region VARCHAR(32) COMMENT '区域（如 东北亚）',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司',
    UNIQUE KEY uk_port_code (port_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='港口基础表';

-- --------------------------------------------------------
-- 2. 航线基础表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_route (
    id BIGINT PRIMARY KEY COMMENT '主键',
    route_code VARCHAR(32) NOT NULL COMMENT '航线代码（如 SHA-LAX）',
    route_name VARCHAR(64) COMMENT '航线名称',
    port_from VARCHAR(32) COMMENT '启运港代码',
    port_to VARCHAR(32) COMMENT '目的港代码',
    transit_port VARCHAR(32) COMMENT '中转港',
    transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '运输类型（CONTAINER-集装箱/BULK-干散货）',
    distance_nm INT COMMENT '海里数',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司',
    UNIQUE KEY uk_route_code (route_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='航线基础表';

-- --------------------------------------------------------
-- 3. 外部运价指数表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_index (
    id BIGINT PRIMARY KEY COMMENT '主键',
    index_name VARCHAR(32) COMMENT '指数名称（SCFI/CCFI/NCFI）',
    index_code VARCHAR(32) COMMENT '指数代码',
    route_code VARCHAR(32) COMMENT '关联航线',
    port_from VARCHAR(32) COMMENT '启运港',
    port_to VARCHAR(32) COMMENT '目的港',
    transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '运输类型（CONTAINER/BULK）',
    index_date DATE NOT NULL COMMENT '指数日期',
    index_value DECIMAL(12,2) COMMENT '指数值',
    unit VARCHAR(16) DEFAULT 'USD/TEU' COMMENT '单位',
    data_source VARCHAR(64) COMMENT '数据来源',
    remark VARCHAR(255) COMMENT '备注',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司',
    INDEX idx_route_date (route_code, index_date),
    INDEX idx_index_date (index_name, index_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='外部运价指数';

-- --------------------------------------------------------
-- 4. 历史报价表（核心主数据）
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_quote_history (
    id BIGINT PRIMARY KEY COMMENT '主键',
    customer_id VARCHAR(64) COMMENT '客户ID（关联客户表或sys_user）',
    customer_name VARCHAR(128) COMMENT '客户名称（冗余，方便查询）',
    route_code VARCHAR(32) COMMENT '航线代码',
    port_from VARCHAR(32) COMMENT '启运港',
    port_to VARCHAR(32) COMMENT '目的港',
    transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '运输类型（CONTAINER/BULK）',
    period_start DATE COMMENT '船期/周期起',
    period_end DATE COMMENT '船期/周期止',
    cost_price DECIMAL(12,2) COMMENT '成本价',
    quote_price DECIMAL(12,2) COMMENT '报价/投标价',
    bid_result TINYINT DEFAULT 0 COMMENT '中标结果：0-未中 1-已中',
    bid_date DATE COMMENT '投标日期',
    volume DECIMAL(12,2) COMMENT '货量（TEU）',
    cargo_type VARCHAR(32) COMMENT '货类',
    remark VARCHAR(255) COMMENT '备注',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司',
    INDEX idx_customer_route (customer_id, route_code, bid_date),
    INDEX idx_period (period_start, period_end),
    INDEX idx_bid_result (bid_result)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='历史报价库';

-- --------------------------------------------------------
-- 5. 航线预测结果表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_forecast (
    id BIGINT PRIMARY KEY COMMENT '主键',
    route_code VARCHAR(32) NOT NULL COMMENT '航线代码',
    period_start DATE COMMENT '预测周期起',
    period_end DATE COMMENT '预测周期止',
    forecast_cost DECIMAL(12,2) COMMENT '预测成本',
    forecast_quote_low DECIMAL(12,2) COMMENT '建议报价下限',
    forecast_quote_high DECIMAL(12,2) COMMENT '建议报价上限',
    forecast_model VARCHAR(32) DEFAULT 'LINEAR' COMMENT '预测模型（LINEAR/MA/ML）',
    confidence DECIMAL(5,2) COMMENT '置信度（0-1）',
    remark VARCHAR(255) COMMENT '备注',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司',
    UNIQUE KEY uk_route_period (route_code, period_start, period_end)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='航线价格预测';

-- --------------------------------------------------------
-- 6. 客户策略表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_customer_strategy (
    id BIGINT PRIMARY KEY COMMENT '主键',
    customer_id VARCHAR(64) COMMENT '客户ID',
    customer_name VARCHAR(128) COMMENT '客户名称',
    route_code VARCHAR(32) COMMENT '航线代码',
    period_start DATE COMMENT '周期起',
    period_end DATE COMMENT '周期止',
    market_index_avg DECIMAL(12,2) COMMENT '同期市场均价',
    customer_avg_cost DECIMAL(12,2) COMMENT '该客户历史平均成本',
    customer_avg_quote DECIMAL(12,2) COMMENT '该客户历史平均报价',
    customer_win_rate DECIMAL(5,2) COMMENT '该客户历史中标率',
    suggested_cost DECIMAL(12,2) COMMENT '预测本次成本',
    suggested_quote DECIMAL(12,2) COMMENT '建议报价',
    expected_profit DECIMAL(12,2) COMMENT '预期毛利',
    win_probability VARCHAR(16) COMMENT '中标概率评估（高/中/低）',
    strategy_text TEXT COMMENT '策略文字说明',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司',
    INDEX idx_customer (customer_id, route_code),
    INDEX idx_period (period_start, period_end)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户报价策略';

-- --------------------------------------------------------
-- 7. 测算记录表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_calculate_log (
    id BIGINT PRIMARY KEY COMMENT '主键',
    customer_id VARCHAR(64) COMMENT '客户ID',
    customer_name VARCHAR(128) COMMENT '客户名称',
    route_code VARCHAR(32) COMMENT '航线代码',
    input_cost DECIMAL(12,2) COMMENT '输入成本',
    input_quote DECIMAL(12,2) COMMENT '输入报价（场景A）',
    target_win_rate TINYINT COMMENT '目标中标率（场景B）',
    suggested_quote_50 DECIMAL(12,2) COMMENT '50%中标率建议价',
    suggested_quote_80 DECIMAL(12,2) COMMENT '80%中标率建议价',
    suggested_quote_95 DECIMAL(12,2) COMMENT '95%中标率建议价',
    profit_estimate DECIMAL(12,2) COMMENT '预估毛利',
    result_type TINYINT COMMENT '1-验证合理性 2-反推报价',
    calc_reason TEXT COMMENT '系统评判理由',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司',
    INDEX idx_customer_route (customer_id, route_code, create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='报价测算记录';

-- --------------------------------------------------------
-- 8. 客户档案表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_customer (
    id BIGINT PRIMARY KEY COMMENT '主键',
    customer_code VARCHAR(32) COMMENT '客户编码',
    customer_name VARCHAR(128) COMMENT '客户名称',
    customer_type VARCHAR(32) COMMENT '客户类型',
    contact_person VARCHAR(64) COMMENT '联系人',
    phone VARCHAR(32) COMMENT '电话',
    email VARCHAR(64) COMMENT '邮箱',
    industry VARCHAR(32) COMMENT '所属行业',
    source VARCHAR(32) COMMENT '客户来源',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户档案';

-- --------------------------------------------------------
-- 9. 数据采集配置表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_collection_config (
    id BIGINT PRIMARY KEY COMMENT '主键',
    index_name VARCHAR(32) COMMENT '指标名称',
    source_url VARCHAR(255) COMMENT '来源地址',
    collect_type VARCHAR(16) COMMENT '采集类型（MANUAL/AUTO/API）',
    cron_expr VARCHAR(32) COMMENT 'Cron表达式',
    enabled TINYINT DEFAULT 1 COMMENT '是否启用：0-禁用 1-启用',
    last_collect_time DATETIME COMMENT '上次采集时间',
    last_collect_status VARCHAR(16) COMMENT '上次采集状态（SUCCESS/FAIL）',
    config_json TEXT COMMENT '配置JSON',
    remark VARCHAR(255) COMMENT '备注',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='数据采集配置';

-- --------------------------------------------------------
-- 10. 导入日志表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_import_log (
    id BIGINT PRIMARY KEY COMMENT '主键',
    import_type VARCHAR(32) COMMENT '导入类型',
    file_name VARCHAR(128) COMMENT '文件名称',
    total_rows INT COMMENT '总行数',
    success_rows INT COMMENT '成功行数',
    fail_rows INT COMMENT '失败行数',
    fail_reason TEXT COMMENT '失败原因',
    status VARCHAR(16) COMMENT '状态',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='导入日志';
