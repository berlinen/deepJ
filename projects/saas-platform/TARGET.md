# 项目六：多租户 SaaS 架构平台 (saas-platform) — 学习目标与计划

> **定位**：高级架构设计实战。突破单客户应用思维，掌握 ToB (面向企业) 软件的核心架构：多租户隔离、动态数据源、权限模型延伸与计费体系。
> **预计周期**：14 天（每日 4 小时）
> **前置要求**：熟练掌握 MyBatis-Plus 高级特性、Spring AOP 底层逻辑、RBAC 权限系统设计。

---

## 项目背景

在做 ToB 业务时，我们通常不希望为每一个新客户部署一套独立的代码和数据库（成本极高且极难维护）。SaaS (Software as a Service) 模式让众多企业客户（租户 Tenant）共享同一套应用服务。本项目旨在设计一个多租户底座框架，解决不同租户间的数据隔离、租户路由、配置定制等核心痛点。

## 总体目标

完成本项目后，你必须能做到：
- 深刻理解多租户的三种数据隔离方案（独立数据库、共享库独立Schema、共享库共享数据表）。
- 利用 MyBatis-Plus 拦截器实现无代码侵入的“共享表”多租户隔离机制（`tenant_id` 过滤）。
- 利用 Spring 的 `AbstractRoutingDataSource` 实现动态数据源切换（独立数据库模式）。
- 扩展传统的 RBAC 模型，增加租户维度和系统超级管理员层级。
- 掌握在异步线程或定时任务中跨线程传递租户上下文的方法。

---

## 模块一：多租户数据隔离模型（共享库共享表方案）（第 1-5 天）

### 必须掌握
- **ThreadLocal 上下文**：用于在一次 HTTP 请求的整个生命周期中存储当前用户的 `tenant_id`。
- **租户解析拦截器**：在请求入口处（如网关或 Filter）从 Token 或 Header 解析出错 `tenant_id` 并存入上下文。
- **MyBatis-Plus 租户插件**：`TenantLineInnerInterceptor` 的工作原理。实现对业务代码完全透明的 SQL 改写（自动拼接 `WHERE tenant_id = ?`，插入时自动填充）。

### 实战任务
```java
// 任务 1：设计租户上下文工具类
public class TenantContextHolder {
    private static final ThreadLocal<Long> TENANT_ID_HOLDER = new ThreadLocal<>();
    
    public static void setTenantId(Long tenantId) {
        TENANT_ID_HOLDER.set(tenantId);
    }
    
    public static Long getTenantId() {
        return TENANT_ID_HOLDER.get();
    }
    
    public static void clear() {
        TENANT_ID_HOLDER.remove(); // 必须清除，防止内存泄漏和线程池复用串数据
    }
}

// 任务 2：配置 MyBatis-Plus 多租户拦截器
@Configuration
public class MybatisPlusConfig {
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        
        // 多租户插件配置
        TenantLineInnerInterceptor tenantInterceptor = new TenantLineInnerInterceptor(new TenantLineHandler() {
            @Override
            public Expression getTenantId() {
                // 返回当前线程上下文中的租户 ID
                Long tenantId = TenantContextHolder.getTenantId();
                if (tenantId == null) {
                    throw new BusinessException("缺少租户信息，无法执行 SQL");
                }
                return new LongValue(tenantId);
            }

            @Override
            public String getTenantIdColumn() {
                return "tenant_id"; // 表中区分租户的字段名
            }

            @Override
            public boolean ignoreTable(String tableName) {
                // 哪些表不需要隔离（如租户本身的信息表、公共字典表等）
                return "sys_tenant".equalsIgnoreCase(tableName) || 
                       "sys_dict".equalsIgnoreCase(tableName);
            }
        });
        
        interceptor.addInnerInterceptor(tenantInterceptor);
        // 分页插件需放在最后
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor());
        return interceptor;
    }
}
```

---

## 模块二：动态数据源与租户路由（独立数据库方案）（第 6-9 天）

### 必须掌握
- **方案对比**：共享表方案适合小型企业，成本低；独立库方案适合大型企业数据要求强物理隔离的场景。
- **`AbstractRoutingDataSource`**：Spring 提供的动态数据源路由基类，通过重写 `determineCurrentLookupKey()` 决定当前走哪个库。
- **多数据源配置与初始化**：应用启动时加载主库（管理租户信息的库），然后在运行时根据租户信息动态创建或切换 HikariCP 连接池。

### 实战任务
```java
// 任务：实现基于租户上下文的动态数据源路由
public class TenantRoutingDataSource extends AbstractRoutingDataSource {

    @Override
    protected Object determineCurrentLookupKey() {
        // 返回当前租户的标识，对应目标数据源的 Map Key
        Long tenantId = TenantContextHolder.getTenantId();
        // 如果未设置，返回 DEFAULT 走主库
        return tenantId != null ? tenantId : "DEFAULT";
    }
}

// 任务：多数据源切换注解实现 (类似 @DS)
// 自定义 @TargetDataSource("db1")，结合 AOP 在方法执行前修改 ThreadLocal，执行后恢复
```

---

## 模块三：多级权限体系与租户管理（第 10-12 天）

### 必须掌握
- **SaaS 平台的三层角色**：
  1. 平台超级管理员（平台侧）：管理所有租户账号开通、套餐分配、审计。
  2. 租户管理员（租户侧）：管理本企业的员工账号、角色划分。
  3. 租户普通员工（租户侧）：使用具体业务功能。
- **权限边界与继承**：租户的权限上限由其购买的“套餐(Package)”决定。套餐决定菜单和按钮集合，租户管理员只能在套餐范围内进行分配。
- **租户状态校验**：校验租户是否欠费停用或服务已过期。

### 实战任务
```sql
-- 任务：设计 SaaS 特色的权限核心表
CREATE TABLE sys_tenant (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(100) NOT NULL COMMENT '企业名称',
    domain VARCHAR(64) UNIQUE COMMENT '租户专属域名前缀',
    package_id BIGINT COMMENT '套餐ID',
    status TINYINT DEFAULT 1 COMMENT '0:停用 1:正常',
    expire_time DATETIME COMMENT '到期时间',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE sys_tenant_package (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(50) NOT NULL COMMENT '套餐名称，如基础版/专业版',
    menu_ids TEXT COMMENT '该套餐包含的菜单ID集合，JSON数组格式'
);

-- 所有原RBAC表必须加上 tenant_id
ALTER TABLE sys_user ADD COLUMN tenant_id BIGINT NOT NULL;
ALTER TABLE sys_role ADD COLUMN tenant_id BIGINT NOT NULL;
-- sys_menu (菜单表) 通常是全局共享的，不加 tenant_id
```

---

## 模块四：异步线程上下文传递与安全陷阱（第 13-14 天）

### 必须掌握
- **上下文丢失问题**：在使用 `@Async` 或 `CompletableFuture` 创建新线程，以及消息队列消费端时，`ThreadLocal` 的值不会自动传递，导致后续 SQL 找不到租户 ID 报错。
- **`TransmittableThreadLocal` (TTL)**：阿里巴巴开源的组件，解决线程池复用时的上下文传递问题。或手动进行装饰者模式的封装。

### 实战任务
```java
// 任务：解决 @Async 方法中的租户上下文丢失问题
// 方案 1：自定义线程池任务包装器 (TaskDecorator)
@Configuration
public class AsyncConfig implements AsyncConfigurer {

    @Override
    public Executor getAsyncExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);
        
        // 设置 TaskDecorator
        executor.setTaskDecorator(runnable -> {
            // 捕获主线程的租户 ID
            Long tenantId = TenantContextHolder.getTenantId();
            return () -> {
                try {
                    // 放入子线程的 ThreadLocal
                    TenantContextHolder.setTenantId(tenantId);
                    runnable.run();
                } finally {
                    // 子线程执行完毕必须清理
                    TenantContextHolder.clear();
                }
            };
        });
        
        executor.initialize();
        return executor;
    }
}
```

---

## 完成标准（自测 Checklist）

- [ ] MyBatis-Plus 自动拼接 SQL 验证：调用普通的 `userMapper.selectList(null)`，查看打印的 SQL 是否带上了 `WHERE tenant_id = ?`。
- [ ] 跨租户数据隔离安全测试：使用租户 A 的 token 登录，尝试修改一条只属于租户 B 的订单记录（直接传入 ID），系统应返回更新失败或查不到数据，而不是影响其他租户。
- [ ] 平台管理员能够配置套餐功能树，租户管理员登录后，新建角色时勾选权限树只显示套餐允许的内容。
- [ ] 测试一个带有 `@Async` 注解的异步方法内部去执行数据库查询，不报错且生成的 SQL 带有正确的 `tenant_id`。

---

## 预期产出文件

```
projects/saas-platform/
├── src/main/java/com/example/saas/
│   ├── config/
│   │   ├── MybatisPlusConfig.java      # 租户拦截器核心配置
│   │   ├── AsyncConfig.java            # 解决线程池上下文传递
│   │   └── DynamicDataSourceConfig.java # 动态数据源配置 (备选方案)
│   ├── context/
│   │   └── TenantContextHolder.java    # ThreadLocal 管理类
│   ├── interceptor/
│   │   └── TenantAuthInterceptor.java  # 解析 Token 并注入租户 ID 的拦截器
│   ├── service/
│   │   ├── TenantService.java          # 平台侧：管理租户生命周期
│   │   └── TenantPackageService.java   # 平台侧：套餐定义与权限同步
│   └── controller/
│       ├── platform/                   # 平台级超管接口
│       └── tenant/                     # 租户级业务接口
└── sql/
    └── saas_init.sql                   # 包含租户结构与初始化数据的脚本
```