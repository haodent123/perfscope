-- 一级菜单：运价管理
INSERT INTO sys_permission (id, parent_id, name, url, component, component_name, menu_type, icon, sort_no, del_flag, rule_flag, status)
VALUES ('20240511001', '', '运价管理', '/freight', 'layouts/default/index', NULL, 0, 'ant-design:dollar-outlined', 200, 0, 0, '1');

-- 子菜单：客户档案
INSERT INTO sys_permission (id, parent_id, name, url, component, component_name, menu_type, icon, sort_no, del_flag, rule_flag, status)
VALUES ('20240511007', '20240511001', '客户档案', '/freight/customer', '/freight/customer/CustomerManage', 'CustomerManage', 1, 'ant-design:user-outlined', 0, 0, 0, '1');

-- 子菜单：数据采集 - 指数管理
INSERT INTO sys_permission (id, parent_id, name, url, component, component_name, menu_type, icon, sort_no, del_flag, rule_flag, status)
VALUES ('20240511002', '20240511001', '指数管理', '/freight/data/index', '/freight/data/IndexManage', 'IndexManage', 1, 'ant-design:database-outlined', 1, 0, 0, '1');

-- 子菜单：数据采集 - 历史报价
INSERT INTO sys_permission (id, parent_id, name, url, component, component_name, menu_type, icon, sort_no, del_flag, rule_flag, status)
VALUES ('20240511008', '20240511001', '历史报价', '/freight/data/quote', '/freight/data/QuoteHistory', 'QuoteHistory', 1, 'ant-design:file-text-outlined', 2, 0, 0, '1');

-- 子菜单：数据采集 - 采集配置
INSERT INTO sys_permission (id, parent_id, name, url, component, component_name, menu_type, icon, sort_no, del_flag, rule_flag, status)
VALUES ('20240511009', '20240511001', '采集配置', '/freight/data/collection', '/freight/data/CollectionConfig', 'CollectionConfig', 1, 'ant-design:setting-outlined', 3, 0, 0, '1');

-- 子菜单：分析看板
INSERT INTO sys_permission (id, parent_id, name, url, component, component_name, menu_type, icon, sort_no, del_flag, rule_flag, status)
VALUES ('20240511003', '20240511001', '分析看板', '/freight/analysis/trend', '/freight/analysis/TrendAnalysis', 'TrendAnalysis', 1, 'ant-design:line-chart-outlined', 4, 0, 0, '1');

-- 子菜单：价格预测
INSERT INTO sys_permission (id, parent_id, name, url, component, component_name, menu_type, icon, sort_no, del_flag, rule_flag, status)
VALUES ('20240511004', '20240511001', '价格预测', '/freight/forecast/route', '/freight/forecast/RouteForecast', 'RouteForecast', 1, 'ant-design:rise-outlined', 5, 0, 0, '1');

-- 子菜单：客户策略
INSERT INTO sys_permission (id, parent_id, name, url, component, component_name, menu_type, icon, sort_no, del_flag, rule_flag, status)
VALUES ('20240511005', '20240511001', '客户策略', '/freight/strategy', '/freight/strategy/CustomerStrategy', 'CustomerStrategy', 1, 'ant-design:team-outlined', 6, 0, 0, '1');

-- 子菜单：报价测算
INSERT INTO sys_permission (id, parent_id, name, url, component, component_name, menu_type, icon, sort_no, del_flag, rule_flag, status)
VALUES ('20240511006', '20240511001', '报价测算', '/freight/calculator/price', '/freight/calculator/PriceCalculator', 'PriceCalculator', 1, 'ant-design:calculator-outlined', 7, 0, 0, '1');
