# Spring MVC · 模块四：接口规范（面试）

来源：`learning/spring/TARGET.md` 模块四。

> **RBAC 项目关联**：项目中的 `Result<T>` 统一响应体、`GlobalExceptionHandler` 全局异常处理、
> `ErrorCode` 枚举错误码，就是本模块面试题的直接落地。
> 后续模块会添加 Controller 层，使用 `@Valid` 校验 + `@RestControllerAdvice` 统一处理。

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

---

## 6. 追问方向

- **DispatcherServlet 的初始化时机**：Boot 默认懒加载（首次请求才初始化），可通过 `spring.main.lazy-initialization=false` 改为启动时初始化
- **请求参数绑定原理**：`WebDataBinder` 把 HTTP 参数转为 Java 对象，`@InitBinder` 可自定义转换规则
- **HTTP 方法语义**：GET 查询、POST 创建、PUT 全量更新、PATCH 部分更新、DELETE 删除。RBAC 项目用 `/api/v1/users` 严格遵循
- **Content Negotiation**：同一 URL 返回 JSON 或 XML，通过 Accept Header 或 `produces` 属性控制

> **面试加分回答**："RBAC 项目中 Result<T> 统一响应体就是面试题 2 的实现。
> GlobalExceptionHandler 拦截了 BusinessException、AccessDeniedException、AuthenticationException、MethodArgumentNotValidException 四类异常，
> 分别返回不同错误码，这就是面试题 3 的企业实践版本。"

