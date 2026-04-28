-- 通用 CRUD 消息初始化
-- 执行前请确保 t_s_muti_lang 表存在

INSERT INTO t_s_muti_lang (ID, LANG_KEY, LANG_CONTEXT, LANG_CODE, CREATE_DATE, CREATE_BY, CREATE_NAME, UPDATE_DATE, UPDATE_BY, UPDATE_NAME) VALUES
('i18n-001', 'common.operate.success', '操作成功', 'zh-cn', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-002', 'common.operate.success', 'Operation successful', 'en', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-003', 'common.operate.success', 'Thao tác thành công', 'vi-VN', NOW(), 'system', 'system', NOW(), 'system', 'system'),

('i18n-004', 'common.operate.fail', '操作失败', 'zh-cn', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-005', 'common.operate.fail', 'Operation failed', 'en', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-006', 'common.operate.fail', 'Thao tác thất bại', 'vi-VN', NOW(), 'system', 'system', NOW(), 'system', 'system'),

('i18n-007', 'common.delete.success', '删除成功', 'zh-cn', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-008', 'common.delete.success', 'Deleted successfully', 'en', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-009', 'common.delete.success', 'Đã xóa thành công', 'vi-VN', NOW(), 'system', 'system', NOW(), 'system', 'system'),

('i18n-010', 'common.delete.fail', '删除失败', 'zh-cn', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-011', 'common.delete.fail', 'Delete failed', 'en', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-012', 'common.delete.fail', 'Xóa thất bại', 'vi-VN', NOW(), 'system', 'system', NOW(), 'system', 'system'),

('i18n-013', 'common.add.success', '添加成功', 'zh-cn', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-014', 'common.add.success', 'Added successfully', 'en', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-015', 'common.add.success', 'Thêm thành công', 'vi-VN', NOW(), 'system', 'system', NOW(), 'system', 'system'),

('i18n-016', 'common.add.fail', '添加失败', 'zh-cn', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-017', 'common.add.fail', 'Add failed', 'en', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-018', 'common.add.fail', 'Thêm thất bại', 'vi-VN', NOW(), 'system', 'system', NOW(), 'system', 'system'),

('i18n-019', 'common.update.success', '更新成功', 'zh-cn', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-020', 'common.update.success', 'Updated successfully', 'en', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-021', 'common.update.success', 'Cập nhật thành công', 'vi-VN', NOW(), 'system', 'system', NOW(), 'system', 'system'),

('i18n-022', 'common.update.fail', '更新失败', 'zh-cn', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-023', 'common.update.fail', 'Update failed', 'en', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-024', 'common.update.fail', 'Cập nhật thất bại', 'vi-VN', NOW(), 'system', 'system', NOW(), 'system', 'system'),

('i18n-025', 'common.import.success', '文件导入成功', 'zh-cn', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-026', 'common.import.success', 'File imported successfully', 'en', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-027', 'common.import.success', 'Nhập tệp thành công', 'vi-VN', NOW(), 'system', 'system', NOW(), 'system', 'system'),

('i18n-028', 'common.import.fail', '文件导入失败', 'zh-cn', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-029', 'common.import.fail', 'File import failed', 'en', NOW(), 'system', 'system', NOW(), 'system', 'system'),
('i18n-030', 'common.import.fail', 'Nhập tệp thất bại', 'vi-VN', NOW(), 'system', 'system', NOW(), 'system', 'system');
