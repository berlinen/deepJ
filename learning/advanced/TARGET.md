# 阶段二：Java 进阶 — 学习目标与计划

> **定位**：掌握 Java 核心类库的实战使用与底层原理。资深工程师对集合、IO、函数式编程的理解必须深入到源码级别。
> **预计周期**：3 周（每日 4 小时）
> **对应项目**：projects/rbac-system（集合/分页）、projects/mall-system（文件处理）

---

## 总体目标

完成本阶段后，你必须能做到：
- 根据场景选择最合适的集合类，并解释底层数据结构
- 读懂并手写 Comparator 链式排序、Stream 流水线
- 用 NIO 实现高性能文件复制，理解 ByteBuffer
- 熟练使用 Lambda 和方法引用重构面向对象代码
- 通过阿里 Java 进阶面试题（集合/Stream/IO 方向）

---

## 模块一：集合框架深度（第 1-5 天，核心重点）

### 必须掌握

#### List 体系
- `ArrayList`：动态数组，扩容机制（1.5 倍，`Arrays.copyOf`），随机访问 O(1)
- `LinkedList`：双向链表，插入/删除 O(1)，不适合随机访问
- `CopyOnWriteArrayList`：写时复制，读无锁，适合读多写少场景

#### Map 体系（最重要）
- `HashMap`：数组 + 链表 + 红黑树（JDK8+），负载因子 0.75，扩容 2 倍
- `HashMap.put()` 完整流程：hash 计算 → 数组定位 → 链表/树插入 → 扩容
- 链表长度 ≥ 8 且数组长度 ≥ 64 时转红黑树
- `LinkedHashMap`：有序 Map，LRU 缓存实现基础
- `TreeMap`：红黑树，按 key 自然排序或自定义排序
- `ConcurrentHashMap`：分段锁（JDK7）→ CAS + synchronized（JDK8），线程安全

#### Set 体系
- `HashSet` = HashMap + dummy value
- `LinkedHashSet` = LinkedHashMap + dummy value
- `TreeSet` = TreeMap + dummy value

#### Queue/Deque 体系
- `ArrayDeque`：循环数组，双端队列，栈的首选
- `PriorityQueue`：最小堆，自定义 Comparator 实现最大堆
- `LinkedList` 实现 `Deque`

### 实战任务
```java
// 任务 1：手写 LRU 缓存（LinkedHashMap 版本）
// LruCache<K, V> 继承 LinkedHashMap，重写 removeEldestEntry
// 容量限制为 capacity，get/put 操作后最近访问放最后
// 完整单元测试

// 任务 2：TopK 问题 — 找出数组中前 K 个最大元素
// 要求：用 PriorityQueue（最小堆）实现，时间复杂度 O(n log k)
// 对比暴力排序方案的性能差异

// 任务 3：对 RBAC 系统的 User 列表进行复杂排序
// 先按 role 数量降序，再按 createTime 升序，最后按 username 字典序
// 使用 Comparator.comparing().thenComparing() 链式写法

// 任务 4：统计一篇文章中每个单词出现频率，返回 Top 10 高频词
// 使用 HashMap + PriorityQueue 实现，不允许用 Stream
```

### 面试题
1. `HashMap` 和 `HashTable` 的区别？为什么不推荐用 `HashTable`？
2. `HashMap` 在多线程下会出现什么问题？如何解决？
3. `HashMap` 的初始容量为什么是 16，负载因子为什么是 0.75？
4. `ConcurrentHashMap` 在 JDK8 中如何实现线程安全？
5. `ArrayList` 和 `LinkedList` 分别适合什么场景？如何选择？
6. 为什么重写 `equals` 必须重写 `hashCode`？在 `HashMap` 中体现在哪里？

---

## 模块二：Lambda 表达式与函数式接口（第 6-7 天）

### 必须掌握
- Lambda 本质：函数式接口的匿名内部类语法糖（invokedynamic 指令）
- 四大核心函数式接口：
  - `Function<T, R>`：`R apply(T t)` — 转换
  - `Predicate<T>`：`boolean test(T t)` — 判断
  - `Consumer<T>`：`void accept(T t)` — 消费
  - `Supplier<T>`：`T get()` — 生产
- 方法引用四种形式：静态方法、实例方法、任意对象方法、构造器
- 函数组合：`andThen()`、`compose()`、`and()`、`or()`、`negate()`
- 闭包捕获规则：只能捕获 effectively final 的变量

### 实战任务
```java
// 任务：用函数式接口重构 RBAC 系统中的权限校验逻辑
// 定义 PermissionChecker：Predicate<User> 组合
// 例：hasRole("admin").and(hasPermission("USER_DELETE"))
// 支持 and/or/not 组合，链式调用

// 任务 2：实现一个简单的管道处理器
// Pipeline<T> 支持 addStage(Function<T, T>) 链式添加处理器
// execute(T input) 顺序执行所有处理器
// 示例：字符串管道：trim → toLowerCase → removeSpecialChars
```

### 面试题
1. Lambda 表达式和匿名内部类有什么区别？
2. 什么是函数式接口？`@FunctionalInterface` 的作用是什么？
3. 方法引用是什么？有哪几种形式？
4. 为什么 Lambda 捕获的变量必须是 effectively final 的？

---

## 模块三：Stream API（第 8-10 天）

### 必须掌握
- Stream 流水线：源（Source）→ 中间操作（Lazy）→ 终止操作（触发执行）
- 中间操作：`filter`、`map`、`flatMap`、`distinct`、`sorted`、`limit`、`skip`、`peek`
- 终止操作：`collect`、`forEach`、`reduce`、`count`、`anyMatch`、`findFirst`
- `Collectors` 工具类：`toList`、`toSet`、`toMap`、`groupingBy`、`partitioningBy`、`joining`
- 并行流 `parallelStream()`：Fork/Join 框架，适用场景与陷阱
- `Optional<T>`：消灭 NPE，`map`、`flatMap`、`orElse`、`orElseGet`、`orElseThrow`

### 实战任务
```java
// 给定 List<Order>（订单列表，含 userId, productId, amount, status）
// 用 Stream 完成以下统计：

// 1. 按用户分组，计算每个用户的总消费金额
//    Map<Long, BigDecimal> totalByUser = orders.stream()...

// 2. 找出消费金额 Top 3 的用户，返回 userId 列表

// 3. 统计各状态（PENDING/PAID/CANCELLED）的订单数量
//    Map<OrderStatus, Long> countByStatus = ...

// 4. 找出购买了某商品（productId=100）的所有用户，去重，按 userId 排序
//    List<Long> buyers = ...

// 5. 将所有已支付订单的商品 ID 汇总（flatMap 场景）
//    每个 Order 含 List<Long> productIds

// 要求：每题同时写出命令式（for 循环）版本，对比代码量和可读性
```

### 面试题
1. Stream 的 `map` 和 `flatMap` 有什么区别？举例说明。
2. Stream 是懒加载的，具体是怎么实现的？
3. `parallelStream` 一定比 `stream` 快吗？什么情况下反而更慢？
4. `Optional` 的 `orElse` 和 `orElseGet` 有什么区别？（性能角度）
5. 如何用 `Stream` 实现自定义的 `Collector`？

---

## 模块四：IO 体系（第 11-12 天）

### 必须掌握
- IO 模型全景：BIO（阻塞）→ NIO（非阻塞）→ AIO（异步）
- 字节流 vs 字符流：`InputStream/OutputStream` vs `Reader/Writer`
- 装饰器模式：`BufferedInputStream` 包装 `FileInputStream` 加速读取
- 序列化：`Serializable`、`serialVersionUID`、`transient` 关键字
- `try-with-resources` 正确关闭 IO 资源

#### NIO 核心
- `Channel`：双向通信，`FileChannel`、`SocketChannel`
- `Buffer`：`ByteBuffer` 的 `position`、`limit`、`capacity`，`flip()` 切换读写模式
- `Selector`：单线程处理多个 Channel（I/O 多路复用）
- `Files` 工具类（NIO.2）：`Files.copy`、`Files.readAllLines`、`Files.walk`

### 实战任务
```java
// 任务 1：用 NIO FileChannel + ByteBuffer 实现高性能文件复制
// 对比 FileInputStream 字节流方案，用 System.nanoTime() 测量耗时
// 文件大小：100MB

// 任务 2：CSV 文件导入解析器
// 读取用户数据 CSV（带表头），解析为 List<User>
// 要求：支持大文件（流式处理，不全量加载内存）
// 错误行跳过并记录日志

// 任务 3：实现对象的 JSON 序列化（不用第三方库）
// 仅支持基本类型 + String + List + 嵌套对象
// 理解序列化的本质：将对象状态转换为可传输的格式
```

### 面试题
1. BIO、NIO、AIO 的区别？Java 中 NIO 的核心组件是什么？
2. `ByteBuffer` 的 `flip()` 方法做了什么？为什么必须调用？
3. `Selector` 如何实现单线程处理多个连接？
4. Java 序列化的缺点是什么？企业中通常用什么替代？

---

## 模块五：时间 API 与其他工具类（第 13 天）

### 必须掌握
- Java 8 时间 API（`java.time`）：`LocalDate`、`LocalTime`、`LocalDateTime`、`ZonedDateTime`
- `DateTimeFormatter`：线程安全，替代 `SimpleDateFormat`
- `Duration`（时间段）vs `Period`（日期段）
- `Instant`：时间戳，与旧 API 转换

### 实战任务
```java
// 为 RBAC 系统 BaseEntity 的时间字段选型：
// 存储：数据库用 DATETIME，Java 用 LocalDateTime
// 前端展示：格式化为 "yyyy-MM-dd HH:mm:ss"
// API 传输：ISO-8601 格式（ZonedDateTime）
// 写出完整的时间转换工具类 DateUtils
```

---

## 完成标准（自测 Checklist）

完成本阶段，必须全部达到：

- [ ] 能徒手画出 `HashMap` 的数据结构，解释 put 过程和扩容
- [ ] `LruCache` 已实现，单元测试覆盖边界条件
- [ ] Stream 实战任务 5 道题均有实现 + 命令式对比
- [ ] NIO 文件复制实现，能解释 Buffer 的 flip 原理
- [ ] 所有代码通过 `mvn test`，覆盖率 ≥ 80%
- [ ] 能不看资料回答本阶段所有面试题

---

## 预期产出文件

```
src/main/java/learning/advanced/
├── collection/
│   ├── LruCache.java
│   ├── TopKFinder.java
│   └── WordFrequency.java
├── functional/
│   ├── PermissionChecker.java
│   └── Pipeline.java
├── stream/
│   └── OrderStatistics.java
├── io/
│   ├── NioFileCopy.java
│   └── CsvParser.java
└── util/
    └── DateUtils.java
src/test/java/learning/advanced/
└── （对应测试类）
```
