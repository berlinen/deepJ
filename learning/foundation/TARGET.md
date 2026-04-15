# 阶段一：Java 语言基础 — 学习目标与计划

> **定位**：打牢地基。资深工程师的基础不是"会用"，而是"懂原理、写得规范、说得清"。
> **预计周期**：3 周（每日 4 小时）
> **对应项目**：projects/rbac-system（同步推进，边学边用）

---

## 总体目标

完成本阶段后，你必须能做到：
- 徒手写出符合大厂编码规范的 Java 类，不依赖 IDE 提示
- 清晰解释 OOP 四大特性在实际项目中的用途，而不是背定义
- 设计一套合理的自定义异常体系
- 运用泛型写出可复用的工具类
- 通过阿里 Java 基础面试题（中级难度）

---

## 模块一：开发环境与工具链（第 1 天）

### 必须掌握
- JDK / JRE / JVM 三者关系与职责边界
- JAVA_HOME、PATH 配置原理（不是复制命令，是理解为什么）
- `javac` 编译流程：`.java` → `.class` → JVM 执行
- IntelliJ IDEA 核心快捷键：重构、调试、查看字节码

### 实战任务
```
任务 1：不用 IDE，纯命令行编译运行一个多包结构的 Java 程序
任务 2：用 javap -c 反编译 .class 文件，读懂字节码基本结构
任务 3：配置 IDEA 的 Code Style 为阿里巴巴 Java 编码规范插件
```

### 面试题
1. JVM、JRE、JDK 的区别？
2. Java 是编译型还是解释型语言？为什么说两者都有？
3. Java 的 `main` 方法为什么必须是 `public static void`？

---

## 模块二：Java 语法基础（第 2-3 天）

### 必须掌握
- 8 种基本数据类型的内存占用、取值范围、默认值
- 包装类与自动装箱/拆箱的底层实现（`Integer.valueOf()` 缓存池 -128~127）
- `String` 的不可变性（`final char[]` → JDK9 后 `byte[]`）
- `String`、`StringBuilder`、`StringBuffer` 的选择时机
- `switch` 的 Java 14+ 新写法（switch expression）

### 实战任务
```java
// 任务：写一个 StringUtils 工具类，包含以下方法（不允许用 Apache Commons）
// - isBlank(String s)
// - capitalize(String s)
// - camelToSnake(String camelCase)  // userName → user_name
// - truncate(String s, int maxLen, String suffix)
// 要求：每个方法都有 JUnit 5 单元测试，覆盖边界条件
```

### 面试题
1. `Integer a = 128; Integer b = 128; a == b` 结果是什么？为什么？
2. `String s = new String("abc")` 创建了几个对象？
3. 为什么 `String` 设计为不可变？从安全性、线程安全、hashCode 角度回答。

---

## 模块三：面向对象（第 4-7 天，核心重点）

### 必须掌握

#### 封装
- `private` 字段 + `public` 方法的本质：控制变更影响范围
- 记录类 `record`（Java 16+）与传统 POJO 的对比
- Builder 模式解决构造参数过多问题

#### 继承
- `extends` 的本质：is-a 关系，代码复用的有限手段
- 方法重写规则：返回值协变、访问权限只能放大
- `super` 调用时机
- 为什么组合优于继承（Effective Java 原则）

#### 多态
- 编译时类型 vs 运行时类型
- 方法分派：虚方法表（vtable）
- 重写（Override）vs 重载（Overload）的本质区别

#### 抽象类 vs 接口
- 何时用抽象类（共享状态），何时用接口（定义契约）
- Java 8 接口的 `default` 方法，解决了什么问题
- 接口的 `static` 方法

#### Object 根类
- `equals()` + `hashCode()` 契约（必须同时重写）
- `toString()` 规范写法
- `Comparable` vs `Comparator`

### 实战任务
```
任务 1：设计 RBAC 系统的基础领域模型
  - User（用户）
  - Role（角色）
  - Permission（权限）
  - BaseEntity（公共字段：id, createTime, updateTime, deleted）
  要求：
  - BaseEntity 用抽象类
  - 正确重写 equals/hashCode（基于业务 ID）
  - 使用 Builder 模式构造对象
  - 每个类有 Javadoc
  - 完整单元测试

任务 2：用接口 + 抽象类设计一套"消息通知"框架骨架
  - NotificationChannel 接口（send、isEnabled）
  - AbstractNotification 抽象类（模板方法）
  - EmailNotification、SmsNotification 实现类
```

### 面试题
1. 抽象类和接口的区别？什么场景选哪个？
2. 重写和重载有什么区别？各自的判断时机是编译期还是运行期？
3. 为什么重写 `equals` 必须重写 `hashCode`？如果不重写会发生什么？
4. 多态的实现原理是什么？JVM 如何做方法分派？
5. `final` 修饰类、方法、变量分别意味着什么？

---

## 模块四：数组与字符串（第 8 天）

### 必须掌握
- 数组在 JVM 中的内存布局（连续空间，引用类型存地址）
- `Arrays` 工具类核心方法
- `String.intern()` 方法与字符串常量池
- UTF-8 编码规则，Java 的 `char` 为何是 2 字节

### 实战任务
```java
// 实现以下算法（大厂笔试常见）：
// 1. 反转字符串（不用 StringBuilder.reverse()）
// 2. 判断回文字符串
// 3. 找出字符串中第一个不重复的字符
// 4. 二维数组顺时针旋转 90 度
// 要求：每题写测试用例，分析时间/空间复杂度
```

---

## 模块五：异常机制（第 9-10 天）

### 必须掌握
- `Checked Exception` vs `Unchecked Exception` 的设计哲学
- 异常继承体系：`Throwable → Error / Exception → RuntimeException`
- `try-with-resources`（Java 7+）原理：实现 `AutoCloseable`
- `finally` 块的执行时机（return 前还是后？）
- 异常链：`new RuntimeException("msg", cause)`

### 企业级异常设计规范
```
✅ 正确做法：
  - 业务异常继承 RuntimeException（无需强制 catch）
  - 定义全局异常码枚举
  - 统一 GlobalExceptionHandler（Spring @ControllerAdvice）
  - 日志记录异常时带上上下文参数

❌ 错误做法：
  - catch(Exception e) { e.printStackTrace(); }
  - 吞掉异常不处理
  - 用异常做流程控制
```

### 实战任务
```java
// 为 RBAC 系统设计异常体系：
// BizException（业务基类，包含 errorCode、errorMsg）
// ├── AuthException（认证异常：未登录、Token过期）
// ├── ForbiddenException（权限不足）
// ├── ResourceNotFoundException（资源不存在）
// └── DuplicateException（数据重复）
// 
// ErrorCode 枚举：定义所有错误码和错误消息
// 要求：写完整的单元测试验证异常抛出和消息正确性
```

### 面试题
1. `Error` 和 `Exception` 的区别？`OutOfMemoryError` 能 catch 吗？
2. `finally` 一定会执行吗？什么情况不执行？
3. `try-with-resources` 的原理是什么？比 `finally` 关闭资源好在哪里？
4. 自定义异常为什么继承 `RuntimeException` 而不是 `Exception`？

---

## 模块六：泛型（第 11-12 天）

### 必须掌握
- 泛型的本质：编译期类型检查，消除强制转换
- 类型擦除：运行时泛型信息丢失，`List<String>` 与 `List<Integer>` 是同一个类
- 通配符：
  - `<?>` 未知类型（只读）
  - `<? extends T>` 上界（Producer Extends，生产者）
  - `<? super T>` 下界（Consumer Super，消费者）
- `PECS` 原则记忆法

### 实战任务
```java
// 任务 1：实现一个泛型分页结果类
// PageResult<T> {
//   private List<T> records;
//   private long total;
//   private int page;
//   private int size;
//   public static <T> PageResult<T> of(List<T> records, long total, int page, int size)
// }

// 任务 2：实现一个泛型 Result 响应封装
// Result<T> {
//   private int code;
//   private String message;
//   private T data;
//   public static <T> Result<T> success(T data)
//   public static <T> Result<T> fail(int code, String message)
// }
// 这两个类将在 RBAC 项目中直接使用
```

### 面试题
1. 什么是类型擦除？为什么 Java 泛型这样设计？
2. `List<Object>` 和 `List<?>` 有什么区别？
3. 为什么不能创建泛型数组 `new T[]`？
4. PECS 原则是什么？举例说明。

---

## 完成标准（自测 Checklist）

完成本阶段，必须全部达到：

- [ ] `StringUtils`、`PageResult`、`Result` 三个工具类已完成，测试全绿
- [ ] RBAC 领域模型（User/Role/Permission/BaseEntity）已完成，equals/hashCode 正确
- [ ] 异常体系（BizException 及子类 + ErrorCode 枚举）已完成
- [ ] 所有代码通过 `mvn test`，覆盖率 ≥ 80%
- [ ] 能不看资料回答本阶段所有面试题
- [ ] 代码无任何 Checkstyle 警告

---

## 进入下一阶段的门槛

在 `learning/foundation` 下至少完成以下文件：
```
src/main/java/learning/foundation/
├── oop/
│   ├── entity/BaseEntity.java
│   ├── entity/User.java
│   ├── notification/NotificationChannel.java
│   └── notification/AbstractNotification.java
├── generic/
│   ├── PageResult.java
│   └── Result.java
├── exception/
│   ├── BizException.java
│   ├── ErrorCode.java (enum)
│   └── AuthException.java
└── util/
    └── StringUtils.java
src/test/java/learning/foundation/
└── （与 main 对应的测试类）
```
