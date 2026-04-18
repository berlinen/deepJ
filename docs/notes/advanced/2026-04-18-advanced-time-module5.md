# 笔记：阶段二 · 模块五 java.time（2026-04-18）

## 背景

对齐 `learning/advanced/TARGET.md` 模块五：为 RBAC 场景约定：

- DB `DATETIME` ↔ `LocalDateTime`（墙钟语义由业务/库约定）
- 前端展示：`yyyy-MM-dd HH:mm:ss`
- API：`ZonedDateTime` ISO-8601

实现类：`learning/advanced/util/DateUtils.java`。

## 注意点

- `LocalDateTime` 本身没有时区；与 `Instant` 互转必须显式传入 `ZoneId`，避免“隐式系统默认时区”在服务器迁移时踩坑。
- `ZonedDateTime.toLocalDateTime()` 取的是该时区下的墙钟时间；若要做“同一瞬间换时区”，用 `withZoneSameInstant`。

## 验证

```bash
cd learning/advanced && mvn test
```
