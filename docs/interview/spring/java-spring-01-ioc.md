# Spring · 模块一：IOC（面试）

来源：`learning/spring/TARGET.md` 模块一。

> **RBAC 项目关联**：RBAC 项目中 `SecurityConfig`、`MybatisPlusConfig`、`AuditingMetaObjectHandler` 都通过 IOC 容器注册为 Bean。
> `@Autowired` 注入 Mapper、PasswordEncoder 等依赖，就是 DI 的体现。
> 下次看到 `@Autowired private UserMapper userMapper`，想想：容器帮你做了什么？

---

## 1. Spring IOC 和 DI 是什么关系？

**答要点：**

- **IOC**：把对象创建与装配的控制权交给容器（框架反转控制权）。
- **DI**：IOC 的实现手段之一，通过构造器/Setter/字段等把依赖注入到对象里。
- 面试一句话：**IOC 是思想，DI 是落地方式；Spring 用容器 + DI 实现 IOC**。

---

## 2. Bean 生命周期是什么？`@PostConstruct` 和 `InitializingBean` 顺序？

**答要点（按 TARGET 背下来）**：

1. 实例化（constructor）  
2. 属性填充（populateBean / `@Autowired`）  
3. Aware 回调（`BeanNameAware` / `BeanFactoryAware` 等）  
4. `BeanPostProcessor#postProcessBeforeInitialization`  
5. `@PostConstruct` / `InitializingBean#afterPropertiesSet`（常见顺序：**先 `@PostConstruct` 再 `afterPropertiesSet`**；本质取决于具体处理器执行点，但背此结论即可）  
6. `BeanPostProcessor#postProcessAfterInitialization`（此处常返回代理对象）  
7. 使用  
8. 销毁：`@PreDestroy` / `DisposableBean#destroy`  

---

## 3. Spring 如何解决循环依赖？为什么构造器注入不行？

**答要点：**

- 单例字段/Setter 注入循环依赖：Spring 通过**三级缓存**（`singletonObjects`、`earlySingletonObjects`、`singletonFactories`）暴露“早期引用”，让对方先拿到引用完成注入。
- **构造器注入**：对象在构造阶段就必须拿到依赖，没法先生成“半成品对象”，因此通常无法靠三级缓存解。

---

## 4. `@Autowired` 和 `@Resource` 的区别？

**答要点：**

- `@Autowired`：Spring 注解，默认按类型注入，配合 `@Qualifier` / `@Primary` 控制。
- `@Resource`：JSR-250，默认按名称（name）优先，再按类型；语义更偏“资源引用”。

---

## 5. `BeanFactory` 和 `ApplicationContext` 的区别？

**答要点：**

- `BeanFactory`：更底层的 IOC 容器接口，偏懒加载，功能更轻。
- `ApplicationContext`：在 `BeanFactory` 之上提供更多企业能力：事件、国际化、资源加载、AOP 集成等；实际项目几乎都用它。

---

## 6. 追问方向

- **三级缓存源码级追问**：`singletonFactories` 里放的 lambda 是什么？（`() -> getEarlyBeanReference()` — 用于提前创建 AOP 代理）
- **Spring Boot 的自动配置如何与 IOC 结合**：`@ConditionalOnMissingBean` 决定是否注册 Bean → 模块三详细讲
- **Prototype Bean 生命周期**：每次获取都新建，不进三级缓存，不可解决循环依赖
- **FactoryBean vs BeanFactory**：前者是"工厂 Bean"（创建复杂对象，如 MyBatis-Plus 的 MapperFactoryBean），后者是容器接口

> **面试加分回答**："RBAC 项目中每个 Mapper 接口（如 UserMapper）之所以能被注入，是因为 MyBatis-Plus 通过 MapperFactoryBean 在 IOC 容器中为每个 Mapper 接口创建了代理 Bean。这就是 FactoryBean 的实际应用。"

