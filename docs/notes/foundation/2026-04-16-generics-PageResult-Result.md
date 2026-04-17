# 笔记：PageResult/Result 泛型封装（2026-04-16）

## 背景

对齐 `learning/foundation/TARGET.md` 的模块六实战任务，需要实现：

- `PageResult<T>`：分页返回值封装（records/total/page/size）
- `Result<T>`：统一响应封装（code/message/data）

并通过 JUnit 5 测试验证边界条件与契约。

---

## 这次的关键实现点

1. **不可变优先**
   - `PageResult` / `Result` 内部字段使用 `final`
   - `PageResult.records` 使用 `List.copyOf` 做防御性拷贝，保证外部 list 修改不会影响结果

2. **工厂方法 + 类型推断**
   - `PageResult.of(...)`、`Result.success(...)`、`Result.fail(...)` 全部用静态泛型工厂
   - 调用方通常不需要显式写类型参数，体验更好

3. **边界校验**
   - `PageResult`：`records` 非空、`total>=0`、`page>=1`、`size>=1`
   - `Result`：`fail(code, message)` 要求 `code!=0` 且 `message` 非空白

---

## 我遇到的“常见坑”（复盘用）

- 泛型的类型参数在运行时会被擦除，因此不要幻想可以 `new T[]` 或根据 T 做运行时分派。
- 通配符（`? extends` / `? super`）决定“读/写”能力：
  - `extends` 更适合读（Producer）
  - `super` 更适合写（Consumer）

---

## 待补强

- 当前只实现了最小字段和基础校验；如果后续要更贴近真实项目，可加：
  - `equals/hashCode/toString`
  - `Result` 增加 `success(code, message, data)` 或统一错误码枚举

