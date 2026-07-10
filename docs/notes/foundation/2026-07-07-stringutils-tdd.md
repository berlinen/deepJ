# 笔记：StringUtils 的第一次工程化实现（2026-07-07）

## 背景

`learning/foundation/TARGET.md` 的模块二要求实现一个不依赖第三方库的 `StringUtils`。这不是在练 API 背诵，而是在练 4 个基础能力：

- `null` 安全
- 边界意识
- 字符串契约设计
- 用 JUnit 5 把工具类行为钉死

---

## 这次实现了什么

代码位置：

- `learning/foundation/src/main/java/learning/foundation/util/StringUtils.java`
- `learning/foundation/src/test/java/learning/foundation/util/StringUtilsTest.java`

包含 4 个方法：

1. `isBlank(String)`
2. `capitalize(String)`
3. `camelToSnake(String)`
4. `truncate(String, int, String)`

---

## 关键设计取舍

### 1. `isBlank`

- 直接使用 `String.isBlank()`
- 语义比 `trim().isEmpty()` 更完整，因为它能覆盖更多 Unicode 空白字符

### 2. `capitalize`

- 不只按 `charAt(0)` 处理，而是按第一个 code point 处理
- 这是为了避免把“字符”和“UTF-16 代码单元”混为一谈

### 3. `camelToSnake`

- 重点不是简单地遇到大写就加下划线
- 真正的坑在连续大写缩写：`URLValue` 不能被错误切成 `u_r_l_value`
- 本次实现按“单词边界”判断，`URLValue -> url_value`

### 4. `truncate`

- 明确限制 `maxLength >= 0`
- 明确限制 `suffix.length() <= maxLength`
- 工具类最怕“默默帮你猜”，企业代码更需要清晰契约

---

## 这次复盘到的坑

- `trim()` 和 `isBlank()` 语义不同，面试里经常被追问
- `equals` 风格的工具方法要先定义异常契约，再写实现
- 字符串处理代码看着短，边界条件通常比主体逻辑更重要

---

## 下一步建议

继续按 `foundation/TARGET.md` 往前推进时，优先补这两块：

1. OOP：RBAC 的 `BaseEntity / User / Role / Permission`
2. 泛型：`PageResult<T>` 和 `Result<T>`

这样基础阶段就会从“语法练习”开始过渡到“领域建模 + 通用封装”。
