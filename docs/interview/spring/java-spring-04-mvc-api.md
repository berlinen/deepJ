# Spring MVC · 模块四：接口规范（面试）

来源：`learning/spring/TARGET.md` 模块四。

---

## 1. 一次请求在 Spring MVC 里怎么走？

**答要点：**

- `DispatcherServlet` 统一入口
- `HandlerMapping` 找 handler
- `HandlerAdapter` 调用 handler
- 返回值解析（message converter / view resolver）
- 最终写回响应

---

## 2. 如何做统一响应体？为什么要这么做？

**答要点：**

- 统一 `Result<T>`：让前端/调用方稳定处理成功/失败；便于网关、日志、监控。
- 最重要是**错误码体系**与**message**一致。

---

## 3. 全局异常处理怎么做？

**答要点：**

- `@ControllerAdvice` + `@ExceptionHandler`
- 区分：参数校验异常、业务异常、系统异常（500）
- 生产实践：记录 traceId、关键参数脱敏、可观测性（metrics/log）

---

## 4. 参数校验怎么做？如何返回字段级错误？

**答要点：**

- `@Valid` / `@Validated` + `@NotNull` / `@Size` / `@Pattern`
- 自定义注解 + 自定义 `ConstraintValidator`
- 捕获 `MethodArgumentNotValidException` 并返回字段错误列表

---

## 5. 接口版本化有哪些做法？

**答要点：**

- URL 版本：`/api/v1/...`（直观，常见）
- Header 版本 / 参数版本（更灵活，但复杂）
- Spring 侧可通过自定义注解 + HandlerMapping 做路由分发（TARGET 练习方向）

