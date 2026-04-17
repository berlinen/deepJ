# 笔记：PECS 通配符实战（2026-04-16）

## 背景

面试里“泛型通配符”很容易背口诀但写不出代码。本次用 3 个最小方法把 PECS 落地：

- `first(List<? extends T>)`：读（Producer）
- `addOne(List<? super T>, T)`：写（Consumer）
- `copyAll(List<? extends T>, List<? super T>)`：读写组合（经典 PECS）

---

## 结论（背诵版）

- **要读用 `extends`**：`List<? extends T>` 只能安全读为 `T`，不能安全写入 `T`
- **要写用 `super`**：`List<? super T>` 可以写入 `T`，读出来通常只能当 `Object`

---

## 常见误区

- `List<Object>` 不是“万能容器”：它不能接收 `List<String>` 作为参数（泛型不具备协变）。
- `List<?>` 基本等于只读视角：你几乎不能往里 add 任何非 null 的元素。

