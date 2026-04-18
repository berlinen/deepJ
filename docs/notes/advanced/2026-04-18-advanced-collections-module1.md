# 笔记：阶段二 · 模块一集合实战（2026-04-18）

## 背景

对齐 `learning/advanced/TARGET.md` 模块一，完成：

- `LruCache`：`LinkedHashMap(accessOrder=true)` + `removeEldestEntry`
- `TopKFinder`：`PriorityQueue` 最小堆维护 TopK
- `RbacUserSort`：`Comparator` 链式：角色数降序 → 创建时间升序 → username 升序
- `WordFrequency`：`HashMap` 词频 + 小顶堆 TopN（不使用 Stream）

## 验证

本机请在仓库内执行：

```bash
cd learning/advanced && mvn test
```

（若环境未安装 Maven，可用 IDE 运行测试。）

## 复盘要点

- LRU：`get` 也会触发“最近使用”，需在测试中覆盖。
- TopK：堆大小取 `min(k, n)`，避免 k 大于数组长度时逻辑错误。
- 词频 TopN：小顶堆比较器要定义清楚“当前堆里最差元素是谁”，同频时是否用字典序打破平局。
