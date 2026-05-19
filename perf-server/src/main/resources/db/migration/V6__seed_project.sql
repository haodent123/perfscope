-- Seed default project for local development
INSERT INTO project_config (project_id, project_name, description, default_threshold_ms)
VALUES ('test-project', '测试项目', '默认测试项目', 1000)
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;
