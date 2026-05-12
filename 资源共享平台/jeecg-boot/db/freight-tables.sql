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
    port_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT '港口类型：CONTAINER/BULK/GENERAL',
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
    container_type VARCHAR(16) COMMENT '箱型：FCL/LCL',
    cargo_type VARCHAR(32) COMMENT '商品类型：IronOre/Coal/Grain等',
    vessel_type VARCHAR(32) COMMENT '船型：Capesize/Panamax等',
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
    area_from VARCHAR(32) COMMENT '启运区域',
    area_to VARCHAR(32) COMMENT '目的区域',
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
    INDEX idx_index_date (index_name, index_date),
    INDEX idx_transport (transport_type, index_date)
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
    volume INT COMMENT '货量（TEU）',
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
    INDEX idx_bid_result (bid_result),
    INDEX idx_transport_route (transport_type, route_code, bid_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='历史报价库';

-- --------------------------------------------------------
-- 5. 航线预测结果表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_forecast (
    id BIGINT PRIMARY KEY COMMENT '主键',
    route_code VARCHAR(32) NOT NULL COMMENT '航线代码',
    transport_type VARCHAR(16) DEFAULT 'CONTAINER' COMMENT 'CONTAINER/BULK',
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
    transport_type VARCHAR(16) DEFAULT 'CONTAINER',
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
    transport_type VARCHAR(16) DEFAULT 'CONTAINER',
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
    import_type VARCHAR(32) COMMENT '导入类型：INDEX/QUOTE/CUSTOMER/PORT/ROUTE',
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

-- --------------------------------------------------------
-- 11. 运价指数航线映射表
-- --------------------------------------------------------
CREATE TABLE IF NOT EXISTS freight_index_route_mapping (
    id BIGINT PRIMARY KEY COMMENT '主键',
    index_name VARCHAR(32) NOT NULL COMMENT '指数名称（CCFI/SCFI/NCFI/FBX）',
    index_route_code VARCHAR(32) NOT NULL COMMENT '指数源航线代码（如 CCFI-S01）',
    index_route_name VARCHAR(64) COMMENT '指数源航线名称（如 日本航线）',
    system_route_code VARCHAR(32) COMMENT '系统航线代码（如 CNSHA-JPOSA）',
    port_from VARCHAR(32) COMMENT '启运港',
    port_to VARCHAR(32) COMMENT '目的港',
    area_from VARCHAR(32) COMMENT '启运区域',
    area_to VARCHAR(32) COMMENT '目的区域',
    unit VARCHAR(16) COMMENT '单位',
    weight_pct DECIMAL(5,2) COMMENT '权重%（SCFI 用）',
    remark VARCHAR(255) COMMENT '备注',
    create_by VARCHAR(64) COMMENT '创建人',
    create_time DATETIME COMMENT '创建时间',
    update_by VARCHAR(64) COMMENT '更新人',
    update_time DATETIME COMMENT '更新时间',
    sys_org_code VARCHAR(64) COMMENT '所属部门',
    sys_company_code VARCHAR(64) COMMENT '所属公司',
    UNIQUE KEY uk_index_route (index_name, index_route_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='运价指数航线映射表';

-- ========================================================
-- 航线映射预置数据
-- ========================================================

-- CCFI 映射 (13条)
INSERT INTO freight_index_route_mapping (id, index_name, index_route_code, index_route_name, system_route_code, port_from, port_to, unit, weight_pct)
VALUES
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-T',   '综合指数',    NULL,            NULL,    NULL,    '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S01', '日本航线',    'CNSHA-JPOSA',   'CNSHA', 'JPOSA', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S02', '欧洲航线',    'CNSHA-DEHAM',   'CNSHA', 'DEHAM', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S03', '美西航线',    'CNSHA-USLAX',   'CNSHA', 'USLAX', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S04', '美东航线',    'CNSHA-USNYC',   'CNSHA', 'USNYC', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S06', '韩国航线',    'CNSHA-KRPUS',   'CNSHA', 'KRPUS', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S07', '东南亚航线',  'CNSHA-SGSIN',   'CNSHA', 'SGSIN', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S08', '地中海航线',  'CNSHA-ITGOA',   'CNSHA', 'ITGOA', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S09', '澳新航线',    'CNSHA-AUMEL',   'CNSHA', 'AUMEL', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S10', '南非航线',    'CNSHA-ZADUR',   'CNSHA', 'ZADUR', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S13', '南美航线',    'CNSHA-BRSTS',   'CNSHA', 'BRSTS', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S14', '东西非航线',  'CNSHA-NGLOS',   'CNSHA', 'NGLOS', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'CCFI', 'CCFI-S15', '波红航线',    'CNSHA-AEDXB',   'CNSHA', 'AEDXB', '指数点', NULL);

-- SCFI 映射 (14条)
INSERT INTO freight_index_route_mapping (id, index_name, index_route_code, index_route_name, system_route_code, port_from, port_to, unit, weight_pct)
VALUES
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-T',   '综合指数',          NULL,            NULL,    NULL,    '-',      100.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-EU',  '欧洲（基本港）',    'CNSHA-RTRTM',   'CNSHA', 'RTRTM', 'USD/TEU', 20.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-MED', '地中海（基本港）',  'CNSHA-ITGOA',   'CNSHA', 'ITGOA', 'USD/TEU', 10.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-USWC','美西（基本港）',    'CNSHA-USLAX',   'CNSHA', 'USLAX', 'USD/FEU', 20.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-USEC','美东（基本港）',    'CNSHA-USNYC',   'CNSHA', 'USNYC', 'USD/FEU', 7.5),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-PG',  '波斯湾（迪拜）',    'CNSHA-AEDXB',   'CNSHA', 'AEDXB', 'USD/TEU', 7.5),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-ANZ', '澳新（墨尔本）',    'CNSHA-AUMEL',   'CNSHA', 'AUMEL', 'USD/TEU', 5.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-WAF', '西非（拉各斯）',    'CNSHA-NGLOS',   'CNSHA', 'NGLOS', 'USD/TEU', 2.5),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-SAF', '南非（德班）',      'CNSHA-ZADUR',   'CNSHA', 'ZADUR', 'USD/TEU', 2.5),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-SAM', '南美（桑托斯）',    'CNSHA-BRSTS',   'CNSHA', 'BRSTS', 'USD/TEU', 5.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-JPW', '日本关西（基本港）','CNSHA-JPOSA',   'CNSHA', 'JPOSA', 'USD/TEU', 5.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-JPE', '日本关东（基本港）','CNSHA-JPTYO',   'CNSHA', 'JPTYO', 'USD/TEU', 5.0),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-SEA', '东南亚（新加坡）',  'CNSHA-SGSIN',   'CNSHA', 'SGSIN', 'USD/TEU', 7.5),
(REPLACE(UUID(),'-',''), 'SCFI', 'SCFI-KOR', '韩国（釜山）',      'CNSHA-KRPUS',   'CNSHA', 'KRPUS', 'USD/TEU', 2.5);

-- NCFI 映射 (22条)
INSERT INTO freight_index_route_mapping (id, index_name, index_route_code, index_route_name, system_route_code, port_from, port_to, unit, weight_pct)
VALUES
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-T',     '综合指数',   NULL,            'CNNGB', NULL,    '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-EU',    '欧洲',       'CNNGB-DEHAM',   'CNNGB', 'DEHAM', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-MEDW',  '地西',       'CNNGB-ESBCN',   'CNNGB', 'ESBCN', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-MEDE',  '地东',       'CNNGB-TRIST',   'CNNGB', 'TRIST', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-USWC',  '美西',       'CNNGB-USLAX',   'CNNGB', 'USLAX', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-USEC',  '美东',       'CNNGB-USNYC',   'CNNGB', 'USNYC', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-ME',    '中东',       'CNNGB-AEDXB',   'CNNGB', 'AEDXB', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-SAMW',  '南美西',     'CNNGB-CLSAN',   'CNNGB', 'CLSAN', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-SAME',  '南美东',     'CNNGB-BRSTS',   'CNNGB', 'BRSTS', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-IP',    '印巴',       'CNNGB-INMUN',   'CNNGB', 'INMUN', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-RS',    '红海',       'CNNGB-SAJED',   'CNNGB', 'SAJED', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-ANZ',   '澳新',       'CNNGB-AUMEL',   'CNNGB', 'AUMEL', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-JPE',   '日本关东',   'CNNGB-JPTYO',   'CNNGB', 'JPTYO', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-JPW',   '日本关西',   'CNNGB-JPOSA',   'CNNGB', 'JPOSA', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-TH',    '泰越',       'CNNGB-THBKK',   'CNNGB', 'THBKK', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-SM',    '新马',       'CNNGB-SGSIN',   'CNNGB', 'SGSIN', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-PH',    '菲律宾',     'CNNGB-PHMNL',   'CNNGB', 'PHMNL', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-BS',    '黑海',       'CNNGB-UAODE',   'CNNGB', 'UAODE', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-WAF',   '西非',       'CNNGB-NGLOS',   'CNNGB', 'NGLOS', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-SAF',   '南非',       'CNNGB-ZADUR',   'CNNGB', 'ZADUR', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-EAF',   '东非',       'CNNGB-KEMBA',   'CNNGB', 'KEMBA', '指数点', NULL),
(REPLACE(UUID(),'-',''), 'NCFI', 'NCFI-NAF',   '北非',       'CNNGB-MACAS',   'CNNGB', 'MACAS', '指数点', NULL);

-- FBX 映射 (5条，占位，待从 Freightos 获取后补充)
INSERT INTO freight_index_route_mapping (id, index_name, index_route_code, index_route_name, system_route_code, port_from, port_to, unit, weight_pct) VALUES
(REPLACE(UUID(),'-',''), 'FBX', 'FBX-T',   '综合指数',    NULL,            NULL,    NULL,    'USD/FEU', NULL),
(REPLACE(UUID(),'-',''), 'FBX', 'FBX01',   '中国-美西',   'CNSHA-USLAX',   'CNSHA', 'USLAX', 'USD/FEU', NULL),
(REPLACE(UUID(),'-',''), 'FBX', 'FBX03',   '中国-美东',   'CNSHA-USNYC',   'CNSHA', 'USNYC', 'USD/FEU', NULL),
(REPLACE(UUID(),'-',''), 'FBX', 'FBX11',   '中国-欧洲',   'CNSHA-RTRTM',   'CNSHA', 'RTRTM', 'USD/FEU', NULL),
(REPLACE(UUID(),'-',''), 'FBX', 'FBX13',   '中国-地中海', 'CNSHA-ITGOA',   'CNSHA', 'ITGOA', 'USD/FEU', NULL);
