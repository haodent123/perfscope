-- Users
CREATE TABLE IF NOT EXISTS sys_user (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    username        VARCHAR(64)   NOT NULL UNIQUE,
    password_hash   VARCHAR(128)  NOT NULL,
    email           VARCHAR(128)  NOT NULL,
    real_name       VARCHAR(64)   DEFAULT '',
    enabled         TINYINT       DEFAULT 1,
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Roles
CREATE TABLE IF NOT EXISTS sys_role (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    role_code       VARCHAR(32)   NOT NULL UNIQUE COMMENT 'admin|developer|viewer',
    role_name       VARCHAR(64)   NOT NULL,
    description     VARCHAR(256)  DEFAULT '',
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Permissions
CREATE TABLE IF NOT EXISTS sys_permission (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    perm_code       VARCHAR(64)   NOT NULL UNIQUE COMMENT 'e.g. alert:read, config:write',
    perm_name       VARCHAR(128)  NOT NULL,
    resource_type   VARCHAR(32)   NOT NULL COMMENT 'alert|config|analysis|dashboard',
    action          VARCHAR(16)   NOT NULL COMMENT 'read|write|delete|execute',
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- User-Role mapping
CREATE TABLE IF NOT EXISTS sys_user_role (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT        NOT NULL,
    role_id         BIGINT        NOT NULL,
    UNIQUE KEY uk_user_role (user_id, role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Role-Permission mapping
CREATE TABLE IF NOT EXISTS sys_role_permission (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    role_id         BIGINT        NOT NULL,
    permission_id   BIGINT        NOT NULL,
    UNIQUE KEY uk_role_perm (role_id, permission_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- User-Project mapping (data scope)
CREATE TABLE IF NOT EXISTS sys_user_project (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT        NOT NULL,
    project_id      VARCHAR(32)   NOT NULL,
    UNIQUE KEY uk_user_project (user_id, project_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Audit log
CREATE TABLE IF NOT EXISTS audit_log (
    id              BIGINT UNSIGNED AUTO_INCREMENT PRIMARY KEY,
    user_id         BIGINT        DEFAULT NULL,
    username        VARCHAR(64)   DEFAULT '',
    action          VARCHAR(64)   NOT NULL COMMENT 'e.g. LOGIN, CONFIG_UPDATE, ALERT_ACK',
    resource_type   VARCHAR(32)   DEFAULT '' COMMENT 'alert|config|analysis|auth',
    resource_id     VARCHAR(128)  DEFAULT '',
    detail          TEXT          DEFAULT NULL,
    client_ip       VARCHAR(64)   DEFAULT '',
    user_agent      VARCHAR(512)  DEFAULT '',
    success         TINYINT       DEFAULT 1,
    created_at      TIMESTAMP     DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user (user_id),
    INDEX idx_action (action),
    INDEX idx_created (created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Seed roles
INSERT INTO sys_role (role_code, role_name, description) VALUES
('admin', 'Administrator', 'Full access to all features'),
('developer', 'Developer', 'Can view data and manage project configs'),
('viewer', 'Viewer', 'Read-only access to dashboards and traces')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name);

-- Seed permissions
INSERT INTO sys_permission (perm_code, perm_name, resource_type, action) VALUES
('dashboard:read', 'View Dashboard', 'dashboard', 'read'),
('interface:read', 'View Interfaces', 'interface', 'read'),
('trace:read', 'View Traces', 'trace', 'read'),
('alert:read', 'View Alerts', 'alert', 'read'),
('alert:write', 'Manage Alert Rules', 'alert', 'write'),
('config:read', 'View Config', 'config', 'read'),
('config:write', 'Manage Config', 'config', 'write'),
('analysis:execute', 'Run AI Analysis', 'analysis', 'execute'),
('analysis:read', 'View Analysis Results', 'analysis', 'read')
ON DUPLICATE KEY UPDATE perm_name = VALUES(perm_name);

-- Role-Permission mappings
INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE r.role_code = 'admin'
ON DUPLICATE KEY UPDATE role_id = role_id;

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE r.role_code = 'developer' AND p.perm_code IN (
    'dashboard:read','interface:read','trace:read',
    'alert:read','alert:write','config:read','config:write',
    'analysis:execute','analysis:read'
)
ON DUPLICATE KEY UPDATE role_id = role_id;

INSERT INTO sys_role_permission (role_id, permission_id)
SELECT r.id, p.id FROM sys_role r, sys_permission p
WHERE r.role_code = 'viewer' AND p.perm_code IN (
    'dashboard:read','interface:read','trace:read',
    'alert:read','analysis:read'
)
ON DUPLICATE KEY UPDATE role_id = role_id;
