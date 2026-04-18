# Java 进阶 · 模块五：时间 API（面试）

来源：`learning/advanced/TARGET.md` 模块五。

---

## 1. `LocalDateTime` 与 `ZonedDateTime` 有什么区别？

- **`LocalDateTime`**：只有“墙钟时间”（年月日时分秒），**不绑定时区**，不表示绝对时间点。
- **`ZonedDateTime`**：**绑定时区/偏移**，可唯一对应到时间轴上的 **`Instant`**，适合 API 传输与跨区协作。

面试句：数据库 `DATETIME` 若只存墙钟时间，常用 `LocalDateTime`；跨系统对齐绝对时间用 `Instant` 或 `ZonedDateTime`。

---

## 2. `DateTimeFormatter` 与 `SimpleDateFormat` 有什么区别？

- **`DateTimeFormatter`（`java.time`）**：**不可变且线程安全**，推荐。
- **`SimpleDateFormat`**：可变、**非线程安全**，并发下易出错。

---

## 3. `Duration` 和 `Period` 有什么区别？

- **`Duration`**：基于时间的**时长**（秒/纳秒量级），适合“经历了多久”（`PT2H30M`）。
- **`Period`**：基于日历字段的**日期差**（年/月/日），适合“过了几个月几天”（处理闰月/不同月份天数）。

---

## 4. `Instant` 是什么？什么时候用？

- **`Instant`**：UTC 时间轴上的**时间点**（纳秒精度），适合日志、序列化、跨服务对齐。
- 与 `LocalDateTime` 互转必须带 **`ZoneId`**：`LocalDateTime.ofInstant(instant, zone)` / `ldt.atZone(zone).toInstant()`。

---

## 与本仓库练习的对应关系

见 `learning/advanced/util/DateUtils.java`：

- 展示：`yyyy-MM-dd HH:mm:ss`
- API：`ZonedDateTime` + `ISO_ZONED_DATE_TIME`
- 桥接：`Instant` ↔ `LocalDateTime`（显式 `ZoneId`）
