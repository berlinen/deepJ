# 笔记：BizException + MessageEnum 的设计取舍（2026-04-16）

## 背景

在 `learning/foundation` 的模块五（异常机制）里，需要一套“接近企业实践”的异常体系：

- 业务异常基类：`BizException`
- 全局错误码：`MessageEnum`（或 `ErrorCode`）

目标是：**上层能统一处理异常**（比如未来在 Web 层做全局异常处理器），同时具备可测试性与可定位性。

---

## 这次的约定

- **错误码（code）是机器可读**：用于日志检索、监控聚合、埋点统计，必须稳定且全局唯一。
- **提示信息（message）是人可读**：默认来自枚举，但允许在抛异常时覆盖（补充上下文）。
- **异常链（cause）必须保留**：不要用“吞掉原异常”的方式包装。

---

## 为什么 BizException 继承 RuntimeException？

业务异常属于“可预期的规则违背”，通常由上层统一转换为响应，不希望污染方法签名（避免层层 `throws`）。

---

## 设计实现要点（便于复述）

- `BizException(MessageEnum error)`：默认 message
- `BizException(MessageEnum error, String message)`：覆盖 message
- `BizException(MessageEnum error, String message, Throwable cause)`：覆盖 message + 异常链
- `getErrorCode()` 返回 `error.getCode()`，便于上层统一处理

---

## 我还没搞懂/待验证

- 什么时候更适合用 `int` 错误码，什么时候更适合用 `String` 错误码？
- 错误码规范（命名、分段、模块化）在真实项目里如何制定？

