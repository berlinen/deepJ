-- 测试种子数据
INSERT INTO sys_user (username, nickname, email, phone, status, version, is_deleted)
VALUES ('alice', 'Alice Wang', 'alice@example.com', '13800000001', 1, 0, 0);

INSERT INTO sys_user (username, nickname, email, phone, status, version, is_deleted)
VALUES ('bob', 'Bob Li', 'bob@example.com', '13800000002', 1, 0, 0);

INSERT INTO sys_user (username, nickname, email, phone, status, version, is_deleted)
VALUES ('charlie', 'Charlie Zhang', 'charlie@example.com', '13800000003', 0, 0, 0);
