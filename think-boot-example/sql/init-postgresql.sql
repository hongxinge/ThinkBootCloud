-- ============================================================
-- ThinkBootCloud 示例库初始化脚本 · PostgreSQL 方言
--
-- 适用：PostgreSQL 12+（本机环境为 127.0.0.1:5432）
-- 与 init.sql（MySQL）保持同一张表结构，供切换数据库时使用。
--
-- 使用前置条件：
--   1. 自行创建数据库：CREATE DATABASE think_boot_example;
--   2. 在应用 classpath 中加入 PostgreSQL JDBC 驱动（本仓库默认只带 MySQL 驱动）
--   3. spring.datasource.driver-class-name=org.postgresql.Driver
--      spring.datasource.url=jdbc:postgresql://localhost:5432/think_boot_example
--   4. 分页方言由框架按 JDBC URL 自动推断为 POSTGRE_SQL；
--      如推断不符可显式配置 thinkboot.mybatis.db-type=POSTGRE_SQL
--
-- 说明：update_time 由框架 MetaObjectHandler 在应用层填充，
-- 因此这里不使用 MySQL 专有的 ON UPDATE CURRENT_TIMESTAMP，也不需要建触发器。
-- ============================================================

CREATE TABLE IF NOT EXISTS sys_user
(
    id          BIGINT       NOT NULL,
    username    VARCHAR(50)  NOT NULL,
    password    VARCHAR(100) NOT NULL,
    nickname    VARCHAR(50)  DEFAULT NULL,
    email       VARCHAR(100) DEFAULT NULL,
    phone       VARCHAR(20)  DEFAULT NULL,
    avatar      VARCHAR(255) DEFAULT NULL,
    status      INTEGER      DEFAULT 0,
    create_by   VARCHAR(50)  DEFAULT 'system',
    create_time TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    update_by   VARCHAR(50)  DEFAULT 'system',
    update_time TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    deleted     INTEGER      DEFAULT 0,
    PRIMARY KEY (id)
);

COMMENT ON TABLE sys_user IS 'User table';
COMMENT ON COLUMN sys_user.id IS 'Primary key ID';
COMMENT ON COLUMN sys_user.username IS 'Username';
COMMENT ON COLUMN sys_user.password IS 'Password';
COMMENT ON COLUMN sys_user.status IS 'Status: 0=disabled, 1=enabled';
COMMENT ON COLUMN sys_user.deleted IS 'Logical delete: 0=active, 1=deleted';

CREATE UNIQUE INDEX IF NOT EXISTS uk_username ON sys_user (username);

INSERT INTO sys_user (id, username, password, nickname, email, phone, status, create_by, update_by, deleted)
VALUES (1, 'admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVEFDa', 'Administrator', 'admin@thinkboot.com', '13800138000', 1, 'system', 'system', 0),
       (2, 'user', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iKTVEFDa', 'Test User', 'user@thinkboot.com', '13800138001', 1, 'system', 'system', 0)
ON CONFLICT (id) DO NOTHING;
