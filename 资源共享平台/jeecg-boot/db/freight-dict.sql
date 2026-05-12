-- ========================================================-- 运价模块数据字典
-- 模块: jeecg-module-freight
-- 日期: 2026-05-12
-- ========================================================

-- 字典: 客户类型
INSERT INTO sys_dict (id, dict_name, dict_code, description, del_flag, create_by, create_time, update_by, update_time, type, status)
VALUES ('freight_dict_001', '客户类型', 'freight_customer_type', '运价模块客户类型', 0, 'admin', NOW(), NULL, NULL, 0, 1)
ON DUPLICATE KEY UPDATE
    dict_name = VALUES(dict_name),
    dict_code = VALUES(dict_code),
    description = VALUES(description);

INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_001_1', 'freight_dict_001', '直客', 'DIRECT', NULL, 1, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), sort_order = VALUES(sort_order);
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_001_2', 'freight_dict_001', '货代', 'FORWARDER', NULL, 2, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), sort_order = VALUES(sort_order);
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_001_3', 'freight_dict_001', '船东', 'SHIPOWNER', NULL, 3, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), sort_order = VALUES(sort_order);
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_001_4', 'freight_dict_001', '其他', 'OTHER', NULL, 4, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), sort_order = VALUES(sort_order);

-- 字典: 中标结果
INSERT INTO sys_dict (id, dict_name, dict_code, description, del_flag, create_by, create_time, update_by, update_time, type, status)
VALUES ('freight_dict_002', '中标结果', 'freight_bid_result', '运价模块历史报价中标结果', 0, 'admin', NOW(), NULL, NULL, 0, 1)
ON DUPLICATE KEY UPDATE
    dict_name = VALUES(dict_name),
    dict_code = VALUES(dict_code),
    description = VALUES(description);

INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, item_color, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_002_0', 'freight_dict_002', '未中', '0', 'red', NULL, 1, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), item_color = VALUES(item_color), sort_order = VALUES(sort_order);
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, item_color, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_002_1', 'freight_dict_002', '已中', '1', 'green', NULL, 2, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), item_color = VALUES(item_color), sort_order = VALUES(sort_order);

-- 字典: 运输类型
INSERT INTO sys_dict (id, dict_name, dict_code, description, del_flag, create_by, create_time, update_by, update_time, type, status)
VALUES ('freight_dict_003', '运输类型', 'freight_transport_type', '运价模块运输类型', 0, 'admin', NOW(), NULL, NULL, 0, 1)
ON DUPLICATE KEY UPDATE
    dict_name = VALUES(dict_name),
    dict_code = VALUES(dict_code),
    description = VALUES(description);

INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_003_1', 'freight_dict_003', '集装箱', 'CONTAINER', NULL, 1, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), sort_order = VALUES(sort_order);
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_003_2', 'freight_dict_003', '干散货', 'BULK', NULL, 2, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), sort_order = VALUES(sort_order);

-- 字典: 指数名称
INSERT INTO sys_dict (id, dict_name, dict_code, description, del_flag, create_by, create_time, update_by, update_time, type, status)
VALUES ('freight_dict_004', '指数名称', 'freight_index_name', '运价模块外部指数名称', 0, 'admin', NOW(), NULL, NULL, 0, 1)
ON DUPLICATE KEY UPDATE
    dict_name = VALUES(dict_name),
    dict_code = VALUES(dict_code),
    description = VALUES(description);

INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_004_1', 'freight_dict_004', 'SCFI', 'SCFI', '上海出口集装箱运价指数', 1, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), description = VALUES(description), sort_order = VALUES(sort_order);
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_004_2', 'freight_dict_004', 'CCFI', 'CCFI', '中国出口集装箱运价指数', 2, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), description = VALUES(description), sort_order = VALUES(sort_order);
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_004_3', 'freight_dict_004', 'NCFI', 'NCFI', '宁波出口集装箱运价指数', 3, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), description = VALUES(description), sort_order = VALUES(sort_order);
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_004_4', 'freight_dict_004', 'BDI', 'BDI', '波罗的海干散货运价指数', 4, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), description = VALUES(description), sort_order = VALUES(sort_order);
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_004_5', 'freight_dict_004', 'CCBFI', 'CCBFI', '中国沿海散货运价指数', 5, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), description = VALUES(description), sort_order = VALUES(sort_order);
INSERT INTO sys_dict_item (id, dict_id, item_text, item_value, description, sort_order, status, create_by, create_time)
VALUES ('freight_dict_item_004_6', 'freight_dict_004', 'FBX', 'FBX', 'Freightos Baltic Index 波罗的海货运指数', 6, 1, 'admin', NOW())
ON DUPLICATE KEY UPDATE item_text = VALUES(item_text), item_value = VALUES(item_value), description = VALUES(description), sort_order = VALUES(sort_order);
