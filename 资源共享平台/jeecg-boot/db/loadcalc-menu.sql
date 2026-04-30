-- 装载计算菜单初始化 SQL
-- 执行前请确认 sys_permission 表中不存在 id='loadcalc_menu' 的记录

INSERT INTO sys_permission (id, parent_id, name, url, component,
  component_name, redirect, menu_type, perms, sort_no, icon, status, del_flag)
VALUES ('loadcalc_menu', '', '装载计算', '/loadcalc',
  'layouts/default/index', NULL, '/loadcalc/start', 0, NULL, 3000,
  'ion:cube-outline', '1', 0);
