package com.deepjava.rbac.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

/**
 * 用户服务启动类 — 用户/角色/权限 CRUD + 动态 RBAC 鉴权
 *
 * <h3>微服务架构中的定位</h3>
 * <p>user-service 负责所有用户管理、角色管理、权限分配相关的业务。<br>
 * 认证（登录/登出/刷新Token）由 auth-service 处理。<br>
 * JWT 校验由 Gateway 的 GlobalFilter 集中处理，本服务只需信任 Gateway 传递的 Header。</p>
 *
 * <h3>学习要点：微服务拆分原则</h3>
 * <p><b>1. 单一职责</b>：每个服务只做一件事。auth 管认证，user 管用户数据。</p>
 * <p><b>2. 独立部署</b>：每个服务可以独立打包、部署、扩缩容。</p>
 * <p><b>3. 数据隔离</b>：每个服务拥有自己的数据库（本例中 user-service 用独立 H2）。</p>
 * <p><b>4. 通信方式</b>：服务间通过 REST（OpenFeign）或消息队列通信。</p>
 *
 * @SpringBootApplication 的 scanBasePackages 包含 rbac.common 包，
 * 使 GlobalExceptionHandler 等共享组件能被 Spring 扫描到。
 */
@SpringBootApplication(scanBasePackages = {"com.deepjava.rbac.user", "com.deepjava.rbac.common"})
@EnableDiscoveryClient
public class UserApplication {
    public static void main(String[] args) {
        SpringApplication.run(UserApplication.class, args);
    }
}
