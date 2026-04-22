# Spring 阶段启动笔记（2026-04-22）

对照：`learning/spring/TARGET.md`。

---

## 1. 阶段目标（4 周 · 约每日 4h）

- 能解释 IOC 容器与 Bean 生命周期；能用断点看懂循环依赖三级缓存。  
- 能手写最小 AOP（JDK 动态代理），并理解 Spring AOP 的代理机制。  
- 能解释 Boot 自动配置与条件装配；能做一个最小 Starter。  
- 能写出标准 RESTful API：统一响应、全局异常、校验、版本化。  
- 能落地 Security + JWT：认证/授权链路、动态权限、接口加固。  
- 能用 MyBatis-Plus 完成 RBAC 数据访问与基础字段自动填充。  

---

## 2. 模块与学习顺序（建议）

| 约第几天 | 模块 | 主产出（对应 TARGET） |
|----------|------|------------------------|
| 1–5 | IOC | 简版 IOC 容器 + BPP 代理 + 循环依赖分析 |
| 6–8 | AOP | JDK 代理事务 demo + 切面：日志/限流/缓存 + 事务失效复现 |
| 9–11 | Boot 自动配置 | Starter + 条件装配 + Profile + Actuator |
| 12–14 | MVC | RESTful API + 统一响应 + 异常 + 校验 + 版本化 |
| 15–21 | Security/JWT | 双 Token + 动态权限 + 安全加固 |
| 22–23 | MyBatis-Plus | CRUD + wrapper + 分页 + 逻辑删 + 自动填充 + 慢 SQL 拦截 |

---

## 3. 自测 Checklist（摘自 TARGET）

- [ ] 能手写简版 IOC 容器（扫描 + 注入 + getBean）
- [ ] 能解释 Bean 生命周期，画出时序图
- [ ] AOP 切面已实现：操作日志、限流、缓存
- [ ] JWT 认证授权体系完整运行，接口权限可控
- [ ] RBAC 系统 RESTful API 完成，统一响应 + 全局异常处理
- [ ] MyBatis-Plus CRUD 操作全部实现，分页查询正常
- [ ] 能不看资料回答本阶段所有面试题

---

## 4. 先做哪条线？

建议先做 `learning/spring` 的「IOC + AOP 最小可测实现」作为原理打底，然后同步推进 `projects/rbac-system` 的落地实现（安全、接口、持久化）。  

