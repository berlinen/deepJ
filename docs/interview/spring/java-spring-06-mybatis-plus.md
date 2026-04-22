# MyBatis-Plus · 模块六（面试）

来源：`learning/spring/TARGET.md` 模块六。

---

## 1. MyBatis 和 MyBatis-Plus 的区别？

**答要点：**

- MyBatis：更底层，SQL 更可控，复杂查询通常更适合。
- MyBatis-Plus：在 MyBatis 上提供通用 CRUD、Wrapper、分页、插件等，提升开发效率；复杂多表仍常回到 XML/手写 SQL。

---

## 2. `#{}` 和 `${}` 的区别？为什么 `${}` 有注入风险？

**答要点：**

- `#{}`：预编译占位符（PreparedStatement），参数绑定安全。
- `${}`：字符串拼接，直接进入 SQL 文本，若包含用户输入会产生 SQL 注入风险。

---

## 3. MyBatis 一级缓存/二级缓存是什么？问题？

**答要点：**

- 一级缓存：SqlSession 级别，默认开启。
- 二级缓存：Mapper 级别，需配置开启；一致性与失效更复杂。
- 生产常用：更偏向用 Redis/本地缓存组件做显式缓存，而非依赖 MyBatis 二级缓存。

---

## 4. MP 的逻辑删除怎么实现？为什么能“自动过滤”？

**答要点：**

- 通过 `@TableLogic` 标记逻辑删除字段，框架在生成 SQL 时自动附加过滤条件（如 `is_deleted=0`）。
- 本质是 SQL 注入/拼接发生在 MP 的 SQL 构造阶段。

