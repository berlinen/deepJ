-- ================================================================
-- RBAC 核心表设计（5 张表）
-- 兼容 H2 和 MySQL，MySQL 部署时替换为 ENGINE=InnoDB CHARSET=utf8mb4
-- ================================================================
--
-- RBAC 模型说明：
--   用户(SysUser) ←M:N→ 角色(SysRole) ←M:N→ 权限(SysPermission)
--   通过 sys_user_role 和 sys_role_permission 两张关联表实现多对多关系
--
-- 设计决策：
--   1. 所有业务表包含审计字段 (created_at/updated_at/created_by/updated_by)
--   2. 所有业务表包含 version (乐观锁) 和 is_deleted (逻辑删除)
--   3. 关联表不需要审计字段和逻辑删除（纯关系数据）
--   4. 唯一索引包含 is_deleted：逻辑删除后同一 username 可重新注册
-- ================================================================

-- ================================================================
-- 1. 系统用户表 (sys_user)
-- ================================================================
-- 存储用户基本信息，password 存 BCrypt 哈希（永远不存明文）
-- 联合索引 idx_user_status(status, is_deleted) 优化"查询所有启用用户"的查询
CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL,             -- 登录用户名，业务唯一
    password    VARCHAR(100) NOT NULL,             -- BCrypt 哈希密码
    nickname    VARCHAR(50),                       -- 显示名称
    email       VARCHAR(100),
    phone       VARCHAR(20),
    status      INT DEFAULT 1,                     -- 1:启用 0:禁用
    -- 审计字段（由 MetaObjectHandler 自动填充）
    created_at  TIMESTAMP,
    updated_at  TIMESTAMP,
    created_by  VARCHAR(50),
    updated_by  VARCHAR(50),
    -- 乐观锁版本号（由 @Version + OptimisticLockerInnerInterceptor 管理）
    version     INT DEFAULT 0,
    -- 逻辑删除标志（由 @TableLogic 管理，deleteById 实际是 UPDATE）
    is_deleted  INT DEFAULT 0
);
-- 唯一索引：username + is_deleted，逻辑删除后同一用户名可被重新注册
CREATE UNIQUE INDEX IF NOT EXISTS uk_user_username ON sys_user(username, is_deleted);
-- 组合索引：优化 "SELECT * FROM sys_user WHERE status=1 AND is_deleted=0"
CREATE INDEX IF NOT EXISTS idx_user_status ON sys_user(status, is_deleted);

-- ================================================================
-- 2. 角色表 (sys_role)
-- ================================================================
-- role_code 采用 ROLE_ 前缀，兼容 Spring Security 的 hasRole() 方法
-- （Spring Security 的 hasRole('ADMIN') 实际检查 'ROLE_ADMIN'）
CREATE TABLE IF NOT EXISTS sys_role (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_name   VARCHAR(50)  NOT NULL,             -- 角色显示名称（如"超级管理员"）
    role_code   VARCHAR(50)  NOT NULL,             -- 角色编码（如 ROLE_ADMIN）
    description VARCHAR(200),
    created_at  TIMESTAMP,
    updated_at  TIMESTAMP,
    created_by  VARCHAR(50),
    updated_by  VARCHAR(50),
    version     INT DEFAULT 0,
    is_deleted  INT DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_role_code ON sys_role(role_code, is_deleted);

-- ================================================================
-- 3. 权限表 (sys_permission)
-- ================================================================
-- perm_code 采用 "资源:操作" 格式（如 user:list, user:create）
-- 对应 Spring Security 的 hasAuthority('user:list') 判断
-- resource_url + method：将权限绑定到具体 API 端点，用于动态鉴权
-- parent_id：支持菜单树形结构（0 = 顶层菜单）
CREATE TABLE IF NOT EXISTS sys_permission (
    id           BIGINT AUTO_INCREMENT PRIMARY KEY,
    perm_name    VARCHAR(100) NOT NULL,             -- 权限显示名称
    perm_code    VARCHAR(100) NOT NULL,             -- 权限编码（如 user:list）
    resource_url VARCHAR(200),                      -- 对应 API URL（如 /api/v1/users）
    method       VARCHAR(10),                       -- HTTP 方法：GET/POST/PUT/DELETE
    parent_id    BIGINT DEFAULT 0,                  -- 父权限 ID（菜单树）
    sort_order   INT DEFAULT 0,                     -- 排序号
    created_at   TIMESTAMP,
    updated_at   TIMESTAMP,
    created_by   VARCHAR(50),
    updated_by   VARCHAR(50),
    version      INT DEFAULT 0,
    is_deleted   INT DEFAULT 0
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_perm_code ON sys_permission(perm_code, is_deleted);
-- 组合索引：优化动态鉴权时根据 URL+Method 反查所需权限
CREATE INDEX IF NOT EXISTS idx_perm_resource ON sys_permission(resource_url, method);

-- ================================================================
-- 4. 用户-角色关联表 (sys_user_role)
-- ================================================================
-- 纯关联表，不需要审计字段和逻辑删除
-- 唯一索引防止同一用户重复分配同一角色
CREATE TABLE IF NOT EXISTS sys_user_role (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_user_role ON sys_user_role(user_id, role_id);

-- ================================================================
-- 5. 角色-权限关联表 (sys_role_permission)
-- ================================================================
-- 纯关联表，唯一索引防止同一角色重复分配同一权限
CREATE TABLE IF NOT EXISTS sys_role_permission (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    role_id       BIGINT NOT NULL,
    permission_id BIGINT NOT NULL
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_role_perm ON sys_role_permission(role_id, permission_id);

-- ================================================================
-- 6. 操作日志表 (sys_operation_log)
-- ================================================================
-- 记录所有关键操作，用于安全审计和问题排查
-- 追加写入，不需要 version/is_deleted（日志不应被修改或软删除）
CREATE TABLE IF NOT EXISTS sys_operation_log (
    id         BIGINT AUTO_INCREMENT PRIMARY KEY,
    operator   VARCHAR(50),                           -- 操作人用户名
    module     VARCHAR(50),                           -- 业务模块
    action     VARCHAR(100),                          -- 操作动作
    method     VARCHAR(200),                          -- 被调用的方法签名
    params     TEXT,                                  -- 请求参数（JSON）
    result     VARCHAR(500),                          -- 操作结果
    cost_ms    BIGINT,                                -- 操作耗时（毫秒）
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_oplog_operator ON sys_operation_log(operator);
CREATE INDEX IF NOT EXISTS idx_oplog_created ON sys_operation_log(created_at);
