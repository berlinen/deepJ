# Java 基础 · 模块二：基本类型、包装类、String 与语法（面试）

来源：`learning/foundation/TARGET.md` 模块二；与 `learning/foundation` 中 `StringUtils` 练习配套。

---

## 1. `Integer a = 128; Integer b = 128; a == b` 结果是什么？为什么？

**答：** `false`。

**原因：**

- 赋值 `Integer a = 128` 发生**自动装箱**，等价于 `Integer.valueOf(128)`。
- `Integer.valueOf(int)` 对 **`i` 在 -128～127（含）** 范围内会使用**缓存**的同一对象；超出范围则 **new Integer**（Java 9+ 内部实现为 `new Integer` 或等价构造，规范上应理解为可能新建对象）。
- 因此 `128` 不在默认缓存区间内，`a` 与 `b` 是两个不同对象，`==` 比较**引用**为 `false`。
- 值比较应使用 `Objects.equals(a, b)` 或 `Integer.compare` / `a.intValue() == b.intValue()`。

**延伸（加分）：** 缓存上界可通过 JVM 参数 `-XX:AutoBoxCacheMax=<n>` 调整（需在实现允许范围内）；`Byte`、`Short`、`Long`、`Character` 等也有各自缓存策略，面试常问 `Integer` 与 `Long`。

---

## 2. `String s = new String("abc")` 创建了几个对象？

**答（常见标准答法）：** **至少 1 个堆上 String 对象**；若常量池中**尚不存在**字面量 `"abc"`，则 `new` 之前类加载/解析字面量时还会在**字符串常量池**中创建对应 intern 字符串，此时常表述为 **2 个**（池 1 + 堆 1）。

**注意：**

- 「几个对象」依赖类是否已加载、池中是否已有 `"abc"`，严谨说法应带前提。
- `new String("abc")` 会在堆上新建实例，其内容与池可能重复；重复创建无必要时应直接 `"abc"` 或 `String.intern()` 按场景使用。

---

## 3. 为什么 `String` 设计为不可变？从安全性、线程安全、hashCode 角度回答。

**答要点：**

1. **安全性**：可作为参数传递（如网络、文件路径、类名），调用方无法修改原字符串内容，降低被篡改风险；敏感数据仍不应长期驻留字符串（不可变不等于安全清除内存）。
2. **线程安全**：不可变对象天然**可被多线程共享**而无需同步，读多场景下简单可靠。
3. **hashCode**：`String` 缓存 `hash` 字段；若内容可变则 hash 失效，无法安全用作 `HashMap` 等结构的 key；不可变保证「同一内容同一 hash」，与 equals 契约一致。

**实现补充（面试）：** 早期 JDK 内部为 `final char[]`；JDK 9 起为压缩字符串 **`byte[]` + 编码标志（LATIN1 / UTF16）**，仍为不可变语义（无对外可变 API）。

---

## 4. `String`、`StringBuilder`、`StringBuffer` 如何选择？

| 场景 | 选择 |
|------|------|
| 字面量或少量拼接、不变语义 | `String` |
| 单线程下大量/循环拼接 | `StringBuilder` |
| 多线程共享可变字符序列且需要同步 | `StringBuffer`（实际业务中较少；常改用局部 `StringBuilder` + 同步块或并发安全设计） |

**原理：** `String` 拼接可能产生多个中间对象；`StringBuilder` 内部可扩容数组，减少分配。`StringBuffer` 方法带 `synchronized`，有锁开销。

---

## 5. `switch` 语句与 Java 14+ `switch` 表达式有什么区别？

**答要点：**

- **传统 `switch` 语句**：分支穿透（fall-through），需 `break`；不返回值。
- **`switch` 表达式**：分支可 **`->` 单表达式**且无穿透；多语句块用 `yield` 返回值；编译器检查**穷尽性**（如 `enum` 覆盖所有常量、`sealed` 层次等场景）。

**示例（记忆用）：**

```java
int day = 1;
String label = switch (day) {
    case 1, 2, 3, 4, 5 -> "工作日";
    case 6, 7 -> "周末";
    default -> "未知";
};
```

---

## 6. 八种基本类型与默认值（速记表）

| 类型 | 内存（常见 64 位 JVM） | 默认值（字段） |
|------|------------------------|----------------|
| `boolean` | 1 byte（JVM 规范未强制大小，实现相关） | `false` |
| `byte` | 1 | `(byte)0` |
| `short` | 2 | `(short)0` |
| `char` | 2 | `'\u0000'` |
| `int` | 4 | `0` |
| `long` | 8 | `0L` |
| `float` | 4 | `0.0f` |
| `double` | 8 | `0.0d` |

**注意：** **局部变量**无默认值，使用前必须赋值，否则编译错误。

---

## 7. 实战延伸：`isBlank` 用 `trim()` 还是 `strip()`？

- **`trim()`**：去除码点 **≤ U+0020** 的前导/尾随「空白」。
- **`strip()`（Java 11+）**：按 **`Character.isWhitespace`** 判断 Unicode 空白，范围更广。

若工具类语义对齐「任意 Unicode 空白」，倾向 `strip()` 或显式循环；与 Spring `StringUtils.hasText` 等库语义对比时能说清差异即可。

---

## 与仓库练习的对应关系

- `learning/foundation/util/StringUtils.java`：装箱与本篇无直接代码依赖，但模块二整体与「字符串规范处理」面试叙事一致，可在面试中举例 **null 安全、契约、边界测试**。
