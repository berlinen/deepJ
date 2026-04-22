# Spring · 模块二：AOP（面试）

来源：`learning/spring/TARGET.md` 模块二。

---

## 1. Spring AOP 和 AspectJ 的区别？

**答要点：**

- **Spring AOP**：运行时代理（JDK/CGLIB），主要用于方法级增强，功能覆盖常见企业场景。
- **AspectJ**：更完整的 AOP 方案（可编译期/类加载期织入），能力更强（如对构造器/字段等），但引入成本更高。

---

## 2. JDK 动态代理 vs CGLIB？Spring 如何选择？

**答要点：**

- **JDK 动态代理**：基于接口，`Proxy` + `InvocationHandler`；目标类必须有接口。
- **CGLIB**：子类继承生成代理；`final` 类/方法不能被代理。
- 选择：有接口优先 JDK；无接口用 CGLIB。Boot 2.x 常见全 CGLIB（面试可这样答，强调“可配置”）。

---

## 3. `@Transactional` 为什么同类调用失效？怎么解决？

**答要点：**

- Spring 事务基于 AOP 代理：从容器取到的是代理对象，事务在代理的拦截器里开启/提交。
- **同类内部调用** `this.method()` 不走代理，等价于直接调用目标方法 → 事务拦截器不执行。
- 常见解决：把方法拆到另一个 Bean；或用 `AopContext.currentProxy()` 通过代理调用（需开启暴露代理）；或设计上避免同类互调承担事务边界。

---

## 4. 通知执行顺序？`@Around` 如何控制执行？

**答要点：**

- `@Around` 能在 `proceed()` 前后包裹目标方法，是最强通知类型。
- 顺序在多切面/多通知下与优先级（`@Order`）相关；面试先答「Around 包裹，Before 在前，After 在后」，再补「可通过 Order 控制切面顺序」即可。

---

## 5. 传播行为有哪些？`REQUIRED` vs `REQUIRES_NEW`？

**答要点：**

- `REQUIRED`：默认；有事务加入，没有就新建。
- `REQUIRES_NEW`：总是新建事务，若外层有事务先挂起；用于“内层必须独立提交/回滚”的场景。

