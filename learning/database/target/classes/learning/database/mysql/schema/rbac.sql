-- RBAC 示例库（阶段五 · TARGET 模块一任务 1）
-- 字符集与引擎：InnoDB + utf8mb4，便于线上对齐

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

DROP TABLE IF EXISTS sys_role_permission;
DROP TABLE IF EXISTS sys_user_role;
DROP TABLE IF EXISTS sys_permission;
DROP TABLE IF EXISTS sys_role;
DROP TABLE IF EXISTS sys_user;

SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------------
-- 用户
-- ---------------------------------------------------------------------------
CREATE TABLE sys_user (
    id            BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    username      VARCHAR(64)     NOT NULL COMMENT '登录名',
    email         VARCHAR(128)    NOT NULL COMMENT '邮箱（唯一业务键）',
    password_hash VARCHAR(255)    NOT NULL COMMENT '密码哈希',
    status        TINYINT         NOT NULL DEFAULT 1 COMMENT '1=启用 0=禁用',
    is_deleted    TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '0=否 1=软删',
    deleted_at    DATETIME(3)     NULL DEFAULT NULL COMMENT '软删时间',
    created_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at    DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_user_username (username),
    UNIQUE KEY uk_sys_user_email (email),
    KEY idx_sys_user_deleted_created (is_deleted, created_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户';

-- ---------------------------------------------------------------------------
-- 角色
-- ---------------------------------------------------------------------------
CREATE TABLE sys_role (
    id          BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    role_name   VARCHAR(64)     NOT NULL COMMENT '角色编码/名称（业务唯一）',
    role_label  VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '展示名',
    is_deleted  TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '软删',
    deleted_at  DATETIME(3)     NULL DEFAULT NULL,
    created_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at  DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_role_name (role_name),
    KEY idx_sys_role_deleted (is_deleted)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色';

-- ---------------------------------------------------------------------------
-- 权限点
-- ---------------------------------------------------------------------------
CREATE TABLE sys_permission (
    id         BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
    perm_code  VARCHAR(128)    NOT NULL COMMENT '权限码，如 user:read',
    perm_name  VARCHAR(128)    NOT NULL DEFAULT '' COMMENT '权限名称',
    created_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    updated_at DATETIME(3)     NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3),
    PRIMARY KEY (id),
    UNIQUE KEY uk_sys_permission_code (perm_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='权限';

-- ---------------------------------------------------------------------------
-- 用户-角色（多对多）
-- ---------------------------------------------------------------------------
CREATE TABLE sys_user_role (
    user_id BIGINT UNSIGNED NOT NULL COMMENT '用户 id',
    role_id BIGINT UNSIGNED NOT NULL COMMENT '角色 id',
    created_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (user_id, role_id),
    KEY idx_sys_user_role_role_user (role_id, user_id),
    CONSTRAINT fk_sur_user FOREIGN KEY (user_id) REFERENCES sys_user (id),
    CONSTRAINT fk_sur_role FOREIGN KEY (role_id) REFERENCES sys_role (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关系';

-- ---------------------------------------------------------------------------
-- 角色-权限（多对多）
-- ---------------------------------------------------------------------------
CREATE TABLE sys_role_permission (
    role_id       BIGINT UNSIGNED NOT NULL,
    permission_id BIGINT UNSIGNED NOT NULL,
    created_at    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
    PRIMARY KEY (role_id, permission_id),
    KEY idx_sys_rp_perm (permission_id),
    CONSTRAINT fk_srp_role FOREIGN KEY (role_id) REFERENCES sys_role (id),
    CONSTRAINT fk_srp_perm FOREIGN KEY (permission_id) REFERENCES sys_permission (id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色权限关系';
