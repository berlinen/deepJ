-- MyBatis-Plus 学习模块测试 Schema
-- Spring Boot 自动加载此文件初始化 H2 内存数据库

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    username    VARCHAR(50)  NOT NULL,
    nickname    VARCHAR(50),
    email       VARCHAR(100),
    phone       VARCHAR(20),
    status      INT DEFAULT 1,
    created_at  TIMESTAMP,
    updated_at  TIMESTAMP,
    created_by  VARCHAR(50),
    updated_by  VARCHAR(50),
    version     INT DEFAULT 0,
    is_deleted  INT DEFAULT 0
);
