# Java 进阶 · 模块三：Stream API（面试）

来源：`learning/advanced/TARGET.md` 模块三。

---

## 1. Stream 的 `map` 和 `flatMap` 有什么区别？

- **`map`**：一对一映射，`Stream<T>` → `Stream<R>`。
- **`flatMap`**：一对多映射再“flatten”，例如 `Stream<List<OrderLine>>` → `Stream<OrderLine>`。

典型例子：订单里每个订单有多个商品 ID：

```java
orders.stream()
    .filter(o -> o.getStatus() == OrderStatus.PAID)
    .flatMap(o -> o.getProductIds().stream());
```

---

## 2. Stream 是懒加载的，具体是怎么实现的？

面试要点：

- **中间操作**（`filter/map/sorted`）返回**新的 Stream 节点**，不会立刻遍历数据。
- **终止操作**（`collect/count/forEach`）触发流水线执行，才会真正消费数据源。
- 实现上常见为“管道 + 迭代器/ Spliterator”，终止操作驱动整条链执行。

---

## 3. `parallelStream` 一定比 `stream` 快吗？什么情况下反而更慢？

不一定。

- **可能更快**：数据量大、操作可并行拆分、无共享可变状态、CPU 核数充足。
- **可能更慢**：数据量小、拆分开销大于收益、需要同步/锁、存在装箱/频繁合并结果、或数据源不适合并行（如 `LinkedList`、顺序敏感）。

---

## 4. `Optional` 的 `orElse` 和 `orElseGet` 有什么区别？（性能角度）

- **`orElse(value)`**：每次都会**计算/传入** value（即使 Optional 有值）。
- **`orElseGet(Supplier)`**：只有 Optional 为空时才执行 supplier。

因此当默认值计算昂贵时，优先 `orElseGet`。

---

## 5. 如何用 `Stream` 实现自定义的 `Collector`？

面试回答要点：

- 实现 `Collector<T, A, R>` 的四个函数：`supplier`、`accumulator`、`combiner`、`finisher`，以及 `characteristics`。
- 简单场景优先用 `Collector.of(...)`；复杂聚合（如滑动窗口、自定义数据结构）才手写类。

---

## 与本仓库练习的对应关系

见 `learning/advanced/stream/OrderStatistics.java`：订单分组汇总、TopK、分组计数、`flatMap` 扁平化商品 ID，并提供 **Stream / 命令式** 双实现便于对比。
