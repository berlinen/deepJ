# 阶段七 · Spring 全家桶 — 基于 TARGET 的一页总览

来源：`learning/spring/TARGET.md`（验收以该文件为准）。  \n关联：面试索引 `docs/interview/spring/README.md` · 项目主线 `projects/rbac-system/TARGET.md`。

---

## 1. 阶段定位与周期

| 项 | 内容 |
|----|------|
| 定位 | Spring 原理（IOC/AOP）+ 工程实践（Boot/MVC/Security）+ 持久化（MyBatis-Plus） |
| 周期 | 约 4 周，每日约 4 小时 |
| 对齐项目 | `projects/rbac-system`（完整实现）、`projects/mall-system`（多模块应用） |

---

## 2. 总体目标（完成后应能）

- 解释 IOC 容器与 Bean 生命周期。  
- 能写出最小 AOP（动态代理）并理解 Spring AOP。  
- 能搭建 Boot 项目并理解自动配置，能写自定义 Starter。  
- 能用 Security + JWT 做完整认证授权（含动态权限）。  
- 能闭卷应对 Spring 面试（IOC/AOP/事务/Security）。  

---

## 3. 模块拆解（掌握点 + 实战 + 面试文档）

### 模块一：IOC（1–5 天）

**实战**：简版 IOC 容器（扫描/注入/getBean）、BPP 代理、循环依赖三级缓存断点分析、手写 `@ConditionalOnProperty`。  
**面试**：`docs/interview/spring/java-spring-01-ioc.md`。  

### 模块二：AOP（6–8 天）

**实战**：手写 JDK 代理事务；Spring AOP 切面（日志/限流/缓存）；复现事务失效并修复。  
**面试**：`docs/interview/spring/java-spring-02-aop.md`。  

### 模块三：Boot 自动配置（9–11 天）

**实战**：自定义 starter；跟踪 DataSourceAutoConfiguration；自定义 actuator endpoint 并受保护。  
**面试**：`docs/interview/spring/java-spring-03-boot-autoconfig.md`。  

### 模块四：MVC 与接口规范（12–14 天）

**实战**：RBAC RESTful API + 统一响应 + 全局异常 + 校验 + 版本化路由。  
**面试**：`docs/interview/spring/java-spring-04-mvc-api.md`。  

### 模块五：Security + JWT（15–21 天，重点）

**实战**：双 Token；JWT filter 注入 SecurityContext；动态权限（URL → 权限）与热更新；防重放/限流等加固。  
**面试**：`docs/interview/spring/java-spring-05-security-jwt.md`。  

### 模块六：MyBatis-Plus（22–23 天）

**实战**：RBAC DAO 全实现；基础字段自动填充；慢 SQL 拦截器告警。  
**面试**：`docs/interview/spring/java-spring-06-mybatis-plus.md`。  

---

## 4. 自测 Checklist（来自 TARGET）

- [ ] 能手写简版 IOC 容器（扫描 + 注入 + getBean）
- [ ] 能解释 Bean 生命周期，画出时序图
- [ ] AOP 切面已实现：操作日志、限流、缓存
- [ ] JWT 认证授权体系完整运行，接口权限可控
- [ ] RBAC 系统 RESTful API 完成，统一响应 + 全局异常处理
- [ ] MyBatis-Plus CRUD 操作全部实现，分页查询正常
- [ ] 能不看资料回答本阶段所有面试题

---

## 5. 产出落地位置（先盘点缺口再实现）

TARGET 指向的最终落地主要在 `projects/rbac-system/src/main/java/`（SecurityConfig、JwtUtils、Filter、Aspect、Result、异常处理、MyBatis-Plus 配置等）。当前仓库 `rbac-system` 仍只有启动类，后续按模块逐步补齐。  

