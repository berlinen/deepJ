# Java 进阶 · 模块二：Lambda 与函数式接口（面试）

来源：`learning/advanced/TARGET.md` 模块二。

---

## 1. Lambda 表达式和匿名内部类有什么区别？

- **类型**：Lambda 只能用于**函数式接口**（单一抽象方法）；匿名内部类可实现任意接口/类、多个方法。
- **this**：Lambda 的 `this` 指向**外部 enclosing 实例**；匿名内部类有自己的 `this`。
- **字节码**：Lambda 常通过 `invokedynamic` + 生成桥接；匿名内部类生成独立类文件。
- **捕获变量**：Lambda 只能使用 **effectively final** 的局部变量；匿名内部类可访问 final 或事实 final。

---

## 2. 什么是函数式接口？`@FunctionalInterface` 的作用是什么？

- **函数式接口**：只有一个抽象方法的接口（Java 8+ 允许 `default`/`static` 方法不计入）。
- **`@FunctionalInterface`**：编译期校验“确实只有一个抽象方法”，并作为文档标记；不是运行时必须。

---

## 3. 方法引用是什么？有哪几种形式？

方法引用是 Lambda 的语法糖，常见四类：

1. **静态方法**：`String::valueOf`
2. **特定对象实例方法**：`System.out::println`
3. **任意对象实例方法（第一个参数为接收者）**：`String::trim`
4. **构造器**：`ArrayList::new`

---

## 4. 为什么 Lambda 捕获的变量必须是 effectively final 的？

- Lambda 可能**延迟执行**（或异步执行），局部变量生命周期随栈帧结束而消失。
- Java 通过**复制**捕获变量值实现闭包语义；若变量可变，并发/延迟执行下语义不可推理。
- **effectively final** 保证捕获值稳定，避免“外部改了变量，Lambda 里看到不一致”的问题。

---

## 与本仓库练习的对应关系

- `PermissionChecker`：`Predicate<SecurityUser>` 的 `and/or/negate` 组合。
- `Pipeline`：`Function<T,T>` 链式 `addStage`，`execute` 顺序 `apply`。
