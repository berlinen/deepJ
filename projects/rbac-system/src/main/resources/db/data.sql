-- ================================================================
-- 种子数据：管理员用户 + 基础角色 + 权限
-- 密码统一为 BCrypt 加密后的 "admin123" / "user123"
-- ================================================================

-- 角色
INSERT INTO sys_role (id, role_name, role_code, description, version, is_deleted)
VALUES (1, '超级管理员', 'ROLE_ADMIN', '系统最高权限角色', 0, 0);

INSERT INTO sys_role (id, role_name, role_code, description, version, is_deleted)
VALUES (2, '普通用户', 'ROLE_USER', '基础查看权限', 0, 0);

-- 权限
INSERT INTO sys_permission (id, perm_name, perm_code, resource_url, method, sort_order, version, is_deleted)
VALUES (1, '用户列表', 'user:list', '/api/v1/users', 'GET', 1, 0, 0);

INSERT INTO sys_permission (id, perm_name, perm_code, resource_url, method, sort_order, version, is_deleted)
VALUES (2, '创建用户', 'user:create', '/api/v1/users', 'POST', 2, 0, 0);

INSERT INTO sys_permission (id, perm_name, perm_code, resource_url, method, sort_order, version, is_deleted)
VALUES (3, '更新用户', 'user:update', '/api/v1/users/*', 'PUT', 3, 0, 0);

INSERT INTO sys_permission (id, perm_name, perm_code, resource_url, method, sort_order, version, is_deleted)
VALUES (4, '删除用户', 'user:delete', '/api/v1/users/*', 'DELETE', 4, 0, 0);

INSERT INTO sys_permission (id, perm_name, perm_code, resource_url, method, sort_order, version, is_deleted)
VALUES (5, '角色管理', 'role:manage', '/api/v1/roles/**', NULL, 5, 0, 0);

INSERT INTO sys_permission (id, perm_name, perm_code, resource_url, method, sort_order, version, is_deleted)
VALUES (6, '分配角色', 'user:assign-role', '/api/v1/users/*/roles', 'PUT', 6, 0, 0);

-- 用户（密码: BCrypt("admin123")）
INSERT INTO sys_user (id, username, password, nickname, email, status, version, is_deleted)
VALUES (1, 'admin', '$2a$10$w3vWf82OyA3oJXVI2rK/V.XDA90qW/M/c4IrMqAiYdOn9lV.ssuOm', '管理员', 'admin@deepjava.com', 1, 0, 0);

-- 用户（密码: BCrypt("user123")）
INSERT INTO sys_user (id, username, password, nickname, email, status, version, is_deleted)
VALUES (2, 'zhangsan', '$2a$10$aR97gC2DxlfluSOSwKV39eeRMl5x1fA9D4Lm4BaSXGuyPUNlWlMhK', '张三', 'zhangsan@deepjava.com', 1, 0, 0);

-- 用户-角色关联
INSERT INTO sys_user_role (user_id, role_id) VALUES (1, 1);
INSERT INTO sys_user_role (user_id, role_id) VALUES (2, 2);

-- 角色-权限关联（管理员拥有全部权限）
INSERT INTO sys_role_permission (role_id, permission_id) VALUES (1, 1);
INSERT INTO sys_role_permission (role_id, permission_id) VALUES (1, 2);
INSERT INTO sys_role_permission (role_id, permission_id) VALUES (1, 3);
INSERT INTO sys_role_permission (role_id, permission_id) VALUES (1, 4);
INSERT INTO sys_role_permission (role_id, permission_id) VALUES (1, 5);
INSERT INTO sys_role_permission (role_id, permission_id) VALUES (1, 6);

-- 普通用户只有查看权限
INSERT INTO sys_role_permission (role_id, permission_id) VALUES (2, 1);
