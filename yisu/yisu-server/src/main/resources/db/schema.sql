CREATE DATABASE IF NOT EXISTS yisu_config CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE yisu_config;

-- 菜单配置表
CREATE TABLE site_menu (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    parent_id BIGINT DEFAULT NULL COMMENT '父级ID',
    label VARCHAR(100) NOT NULL COMMENT '显示文本',
    link VARCHAR(500) NOT NULL COMMENT '链接URL或路由路径',
    target VARCHAR(20) DEFAULT '_self' COMMENT '打开方式',
    sort_order INT DEFAULT 0 COMMENT '排序号',
    icon VARCHAR(200) DEFAULT NULL COMMENT '图标',
    is_deleted TINYINT DEFAULT 0 COMMENT '是否删除',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_parent (parent_id),
    INDEX idx_sort (sort_order)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站点导航菜单配置';

-- 样式/主题配置表
CREATE TABLE site_config (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    config_type VARCHAR(50) NOT NULL COMMENT '配置类型: theme_preset | active_theme | css_var | button_preset',
    config_key VARCHAR(100) NOT NULL COMMENT '配置键',
    config_value TEXT COMMENT '配置值(JSON字符串)',
    sort_order INT DEFAULT 0,
    is_deleted TINYINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_type_key (config_type, config_key),
    INDEX idx_type (config_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='站点主题/样式配置';

-- 页面区块内容表
CREATE TABLE site_page_block (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    page_key VARCHAR(50) NOT NULL COMMENT '页面标识: home | services | solutions | support | about | footer | contact-form',
    block_key VARCHAR(100) NOT NULL COMMENT '区块标识',
    tab_key VARCHAR(100) DEFAULT NULL COMMENT '子页签标识',
    title VARCHAR(200) DEFAULT NULL,
    description TEXT DEFAULT NULL,
    content_json LONGTEXT COMMENT '区块内容JSON',
    visible TINYINT DEFAULT 1,
    sort_order INT DEFAULT 0,
    is_deleted TINYINT DEFAULT 0,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_page (page_key),
    INDEX idx_page_block (page_key, block_key),
    INDEX idx_page_tab (page_key, tab_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='页面区块内容配置';
