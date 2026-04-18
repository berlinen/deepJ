# Java 进阶 · 模块一：集合框架（面试）

来源：`learning/advanced/TARGET.md` 模块一。

---

## 1. `HashMap` 和 `Hashtable` 的区别？为什么不推荐用 `Hashtable`？

- **`HashMap`**：非同步；允许 `null` key（一个）与 `null` value；API 更现代（Java 8+ 优化多）。
- **`Hashtable`**：方法级 `synchronized`，并发性能差；不允许 `null` key/value；属于历史遗留类。
- **不推荐原因**：高并发用 `ConcurrentHashMap`；单线程用 `HashMap`；`Hashtable` 基本被替代。

---

## 2. `HashMap` 在多线程下会出现什么问题？如何解决？

常见问题：

- **数据不一致/丢失**：并发 put 可能导致结构破坏或覆盖。
- **死循环（历史问题）**：JDK7 及以前在并发扩容场景可能出现环形链表（JDK8+ 已缓解结构，但仍非线程安全）。

解决：

- **读多写少且可接受同步**：`Collections.synchronizedMap`（简单但粗粒度锁）。
- **高并发**：`ConcurrentHashMap`（JDK8：分段/桶级 CAS + synchronized 等实现）。

---

## 3. `HashMap` 初始容量为什么是 16，负载因子为什么是 0.75？

- **16**：2 的幂，利于位运算与扩容迁移；默认值是经验折中（空间与冲突）。
- **0.75**：在时间/空间上的统计折中——更高负载因子省空间但冲突增多；更低冲突少但更费空间。

---

## 4. `ConcurrentHashMap` 在 JDK8 中如何实现线程安全？

面试要点（抓主干）：

- **桶级并发**：对桶头结点使用 **CAS** 插入；冲突链表/树阶段使用 **synchronized** 锁住桶头（粒度更细）。
- **读操作**：通常无需加锁（volatile 可见性配合节点结构）。

---

## 5. `ArrayList` 和 `LinkedList` 分别适合什么场景？

- **`ArrayList`**：动态数组；随机访问 O(1)；尾部追加均摊快；适合大多数顺序访问/随机读。
- **`LinkedList`**：双向链表；中间插入删除快但定位慢；随机访问差；更适合频繁头尾插入删除的 deque 场景。

---

## 6. 为什么重写 `equals` 必须重写 `hashCode`？在 `HashMap` 中体现在哪里？

- **契约**：`equals` 相等的 key 必须 `hashCode` 相同，否则可能落到不同桶，导致 get/contains 失败。
- **在 HashMap 中**：先用 `hash` 定位桶，再用 `equals` 在链/树中比对 key。

---

## 与本仓库练习的对应关系

- `LruCache`：`LinkedHashMap` + `removeEldestEntry` + 访问顺序。
- `TopKFinder`：`PriorityQueue` 最小堆维护 TopK。
- `RbacUserSort`：`Comparator.comparing().thenComparing()` 链式排序。
- `WordFrequency`：`HashMap` 计数 + `PriorityQueue` 维护 TopN。
