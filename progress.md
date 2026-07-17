# Progress - Java 深度学习记录

## 2026-04-15
- [x] 环境验证：已完成环境检查；后续以实际 `java -version` 为准维护记录。
- [x] 结构初始化：创建 `learning/` 与 `projects/` 物理目录。
- [x] 1.1 环境搭建与 JVM 初探：运行 `EnvCheck.java` 成功验证环境并了解 JDK/JRE/JVM 关系。
- [ ] 1.2 面向对象深度实战：准备在 `learning/01-foundation` 下深挖 OOP。

## 2026-07-07
- [x] 阶段一模块二：完成 `StringUtils` 的 `isBlank`、`capitalize`、`camelToSnake`、`truncate`。
- [x] 测试补齐：新增 `StringUtilsTest`，覆盖 `null`、空串、Unicode 空白、缩写驼峰、截断边界与异常路径。
- [x] 学习沉淀：新增 `docs/notes/foundation/2026-07-07-stringutils-tdd.md` 记录设计取舍与常见坑。
- [ ] 下一步：进入阶段一模块三，开始 RBAC 基础领域模型与 OOP 深挖。

## 2026-07-13
- [x] 阶段一模块三：增强 RBAC 基础领域模型，形成 `User -> Role -> Permission` 组合关系。
- [x] OOP 设计落实：`BaseEntity` 统一身份与公共字段，`NotificationChannel + AbstractNotification` 落地接口 + 模板方法模式。
- [x] 测试补齐：新增 `RbacDomainModelTest`，覆盖 Builder 默认值、防御性拷贝、只读集合、角色权限推导与快速失败契约。
- [x] 学习沉淀：新增 `docs/notes/foundation/2026-07-13-oop-rbac-domain-model.md`，并增强 OOP 面试文档。
- [ ] 下一步：进入阶段一模块五/六，继续异常体系与泛型封装。
