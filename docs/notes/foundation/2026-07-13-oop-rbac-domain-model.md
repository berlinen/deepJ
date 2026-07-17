# 笔记：RBAC 领域模型与通知模板方法（2026-07-13）

## 背景

这次继续对齐 `learning/foundation/TARGET.md` 的模块三：面向对象。

目标不是“把类写出来”这么简单，而是借 RBAC 这个真实后端场景，把下面 4 个 OOP 核心点做成可以反复复盘的样例：

- 抽象类和接口分别解决什么问题
- 组合关系怎么落在领域模型里
- `equals/hashCode` 为什么必须围绕 identity 设计
- Builder、只读视图、防御性拷贝为什么属于工程基本功

---

## 这次补齐了什么

代码位置：

- `learning/foundation/src/main/java/learning/foundation/oop/entity/`
- `learning/foundation/src/main/java/learning/foundation/oop/notification/`
- `learning/foundation/src/test/java/learning/foundation/oop/`

核心增强点：

1. `BaseEntity`
   - 作为抽象类承载公共字段：`id/createTime/updateTime/deleted`
   - `equals/hashCode` 基于业务 ID
   - 增加统一文本校验 `requireText`

2. `User -> Role -> Permission`
   - 不再只是 3 个孤立实体
   - `User` 持有角色集合
   - `Role` 持有权限集合
   - `User.hasRole/hasPermission` 体现“通过组合表达业务能力”

3. Builder 工程化
   - `createTime/updateTime` 提供默认值
   - 对 `roles/permissions` 做防御性拷贝
   - 暴露只读集合，防止外部随手改状态

4. 通知模板方法
   - `NotificationChannel` 负责定义契约
   - `AbstractNotification` 负责流程骨架：校验 -> 开关判断 -> 具体发送
   - `EmailNotification/SmsNotification` 只关心渠道差异

---

## 为什么这里用抽象类，不用接口

`BaseEntity` 不是一种“能力”，而是一组稳定共享状态：

- `id`
- `createTime`
- `updateTime`
- `deleted`

这类场景更适合抽象类，因为抽象类可以：

- 放共享字段
- 放构造器不变式
- 放通用实现（例如 `equals/hashCode`）

如果硬改成接口，你会发现接口只能描述“会什么”，却不适合沉淀“共有什么状态”。

---

## 为什么通知通道要接口 + 抽象类一起用

这个点很典型，面试也很爱问。

### `NotificationChannel` 用接口

因为这里表达的是“发送通知”这项能力，而不是一类共享状态。

接口的价值：

- 定义契约
- 支持多实现
- 对调用方隐藏具体渠道

### `AbstractNotification` 用抽象类

因为邮件和短信虽然实现不同，但发送流程骨架相同：

1. 校验目标地址
2. 校验内容
3. 判断通道开关
4. 执行具体发送

这正是模板方法模式的使用点。

---

## 为什么组合优于继承

`User` 不是 `Role`，`Role` 也不是 `Permission`。

它们之间不是 is-a，而是 has-a：

- `User has Roles`
- `Role has Permissions`

所以建模方式应该是组合，而不是继承。

继承适合“稳定的类型层次”，组合适合“业务关系拼装”。

RBAC 本质就是把权限通过角色聚合，再把角色分配给用户。这个领域如果建成继承树，后面几乎一定会变形。

---

## 这次最值得记住的工程细节

### 1. `equals/hashCode` 基于业务 ID

实体对象最重要的是 identity，不是展示名，不是描述，也不是更新时间。

如果把可变字段放进 `hashCode`，对象放进 `HashSet/HashMap` 后再修改字段，就可能出现：

- 查不到
- 重复元素
- 桶位置漂移

这类 bug 很隐蔽，而且很真实。

### 2. Builder 不是“花哨写法”

Builder 在这里解决的是：

- 参数多且有默认值
- 避免 telescoping constructor
- 让建模代码在测试里更清楚

### 3. 防御性拷贝不是可选项

如果外部传进来的 `roles/permissions` 集合直接被实体持有：

- 外部清空集合，实体内部状态也会被改
- 调试时非常难定位

所以这里做了两层保护：

- 构建时复制一份
- 对外只返回只读集合

---

## 这次测试覆盖了什么

- 业务 ID 相同的实体相等，且 hashCode 一致
- 不同类型即使 ID 相同也不能相等
- `User` 能通过角色间接拿到权限
- Builder 默认补齐时间字段
- 角色/权限集合去重
- 集合对外不可变
- 通知模板方法的开关、校验、只读快照契约

---

## 学习结论

一句话总结：

> OOP 在企业代码里不是“背四大特性”，而是用抽象类、接口、组合、Builder 和对象契约，把变化隔离在合理的位置。

---

## 下一步

基础阶段还差两块最值得继续追：

1. 异常体系：把 `BizException` 和错误码设计讲透
2. 泛型封装：把 `PageResult<T>` / `Result<T>` 和 PECS 串起来

如果继续按项目驱动走，下一步建议先做异常体系，因为它和 RBAC/Spring API 返回直接相关。
