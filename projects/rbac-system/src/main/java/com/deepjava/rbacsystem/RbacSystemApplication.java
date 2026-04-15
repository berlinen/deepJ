package com.deepjava.rbacsystem;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 企业权限管理系统 (RBAC) — 启动入口
 *
 * 学习重点：
 * 1. 用户-角色-权限三层模型设计
 * 2. Spring Security + JWT 鉴权
 * 3. 菜单/接口粒度的权限控制
 */
@SpringBootApplication
public class RbacSystemApplication {
    public static void main(String[] args) {
        SpringApplication.run(RbacSystemApplication.class, args);
    }
}
