# Java 基础 · 模块五：异常机制（面试）

来源：`learning/foundation/TARGET.md` 模块五。

---

## 1. `Error` 和 `Exception` 的区别？`OutOfMemoryError` 能 catch 吗？

### 1.1 区别（面试要点）

- **共同父类**：`Throwable`
- **Error**
  - 通常表示 JVM 级别或环境级别的严重问题（例如内存耗尽、类加载器问题）。
  - 一般**不建议**业务代码捕获并“尝试恢复”，更多是记录日志、告警、快速失败或降级退出。
- **Exception**
  - 表示程序可预期、可处理的异常情形（业务校验失败、资源不存在、调用超时等）。
  - 其中 `RuntimeException`（非受检）在企业里常用作业务异常基类。

### 1.2 `OutOfMemoryError` 能 catch 吗？

**能 catch**（因为它也是 `Throwable`），但通常：

- catch 到时系统往往已处于不稳定状态（分配对象、记录日志都可能再次触发 OOM）。
- 正确做法更多是：**尽量提前预防**（容量治理、限流、内存监控、压测）+ 失败时**保护现场**（尽可能少的操作、输出关键指标、触发告警/重启策略）。

面试表达建议：**“能 catch，但不代表能恢复；生产中以治理与快速失败为主。”**

---

## 2. `finally` 一定会执行吗？什么情况不执行？

### 2.1 常规结论

通常 `finally` 会执行：无论 `try` 正常结束、抛异常、还是 `return`。

### 2.2 例外情况（面试加分）

以下情形可能导致 `finally` **不执行或来不及执行**：

- **`System.exit(...)`**：直接终止 JVM，`finally` 不会执行。
- **进程被强杀**：例如 `kill -9`、操作系统崩溃/断电。
- **JVM 崩溃**：例如某些严重错误导致虚拟机直接退出（少见但存在）。
- **线程被强制停止**：历史上的 `Thread.stop()`（已废弃且不安全）可能打断正常流程。

---

## 3. `try-with-resources` 的原理是什么？比 `finally` 关闭资源好在哪里？

### 3.1 原理（要点）

- `try-with-resources` 要求资源实现 `AutoCloseable`（或 `Closeable`）。
- 编译器会把语法糖展开为 `try/finally`，在 `finally` 中调用 `close()`。
- 若 `try` 块内与 `close()` 同时抛异常，`close()` 的异常会作为 **suppressed exception** 挂到主异常上（`Throwable#getSuppressed`）。

### 3.2 为什么更好

- **更少样板代码**：不易漏写关闭。
- **异常信息更完整**：保留 suppressed，定位更准确。
- **多资源关闭顺序正确**：多个资源会按**逆序**关闭（后创建先关闭）。

---

## 4. 自定义异常为什么继承 `RuntimeException` 而不是 `Exception`？

### 4.1 核心理由（企业实践）

- **业务异常是“可预期但不需要强制捕获”**：在分层架构里更常由全局异常处理器统一转换为响应（如 Spring `@ControllerAdvice`）。
- **避免污染方法签名**：受检异常会迫使上层层层 `throws` 或层层 `catch`，导致接口噪音与糟糕的异常处理（常见“catch 后吞掉/打印”）。
- **更贴近领域模型**：业务异常属于领域/应用层的“规则违背”，不是调用者必须按 Java 编译器强制处理的 I/O 异常那类问题。

### 4.2 什么时候受检异常仍合理？

当异常代表**调用方必须显式处理**的情形（典型如 I/O、网络、反射等），受检异常仍有其价值；但业务异常通常不属于这一类。

---

## 本模块实战：RBAC 异常体系如何落地（面试可讲）

对齐 `TARGET.md` 的实战任务，推荐结构：

- `BizException`：业务异常基类，携带 `errorCode` 与 `errorMessage`，支持 `cause`
- 子类语义化：
  - `AuthException`：未登录、Token 过期（可再细分或用错误码区分）
  - `ForbiddenException`
  - `ResourceNotFoundException`
  - `DuplicateException`
- `ErrorCode`/`MessageEnum`：全局错误码枚举（code 全局唯一 + 默认 message）

面试表达要点：

- **“错误码是机器可读，message 是人可读；message 可覆盖，code 必须稳定。”**
- **“业务异常用 RuntimeException + 全局异常处理器统一落响应。”**

