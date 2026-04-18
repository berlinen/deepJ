# 笔记：阶段二 · 模块二 Lambda/函数式（2026-04-18）

## 背景

对齐 `learning/advanced/TARGET.md` 模块二：

- `PermissionChecker`：`hasRole` / `hasPermission` 返回 `Predicate<SecurityUser>`，用 `and`、`or`、`negate` 组合。
- `Pipeline<T>`：`addStage(Function<T,T>)` 链式追加，`execute` 顺序执行。

## 设计取舍

- `SecurityUser` 独立在 `functional` 包：避免依赖 `learning-foundation` 模块，进阶练习自洽。
- `PermissionChecker` 对 `null` 用户返回 false，避免 NPE 扩散到业务判断外。

## 验证

```bash
cd learning/advanced && mvn test
```
