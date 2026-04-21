# JVM · 模块三：类加载机制（面试）

来源：`learning/jvm/TARGET.md` 模块三。

---

## 1. 类加载的过程是什么？每个阶段做了什么？

**答要点：**

- **加载（Loading）**：通过类的全限定名获取二进制字节流，转化为方法区数据结构，生成 `java.lang.Class` 对象。
- **验证（Verification）**：文件格式、元数据、字节码、符号引用等合法性，保障安全。
- **准备（Preparation）**：为类变量（static）**分配内存并赋默认值**（0、null、false）；**非**代码中的用户赋值（`final` 特例见下）。
- **解析（Resolution）**：常量池内符号引用替换为直接引用。
- **初始化（Initialization）**：执行类构造器 **`<clinit>()`**，按顺序执行 static 块与 static 变量赋值语句。
- **使用 / 卸载**：常规使用；类卸载条件苛刻（无实例、ClassLoader 可回收等）。

---

## 2. 什么是双亲委派模型？为什么这样设计？

**答要点：**

- **模型**：类加载时先交给**父加载器**；父加载器无法加载时，才由**子加载器**尝试。层次（典型）：**Bootstrap** → **Platform/Extension（JDK 9+ 模块化后有变化）** → **Application**（系统类加载器）。
- **作用**：
  - **避免核心类被篡改**：如自定义 `java.lang.String` 不会被应用类加载器抢先加载。
  - **避免重复加载**：父已加载则子不再重复。

---

## 3. 如何破坏双亲委派？Tomcat 为什么要破坏双亲委派？

**答要点：**

**破坏方式（思想：父加载器委托子加载器或线程上下文加载器）：**

- **SPI**：如 JDBC，接口由 Bootstrap 加载，实现类在 classpath，需 **Thread Context ClassLoader** 加载实现。
- **OSGi / 模块化**：多版本共存、模块隔离。
- **热部署 / 应用服务器**：不同 Web 应用隔离依赖，**各自 WebAppClassLoader**。
- **自定义 ClassLoader**：按业务从特定路径加载类。

**Tomcat 原因（简述）：**

- **隔离**：多应用**不同版本**的同一 jar 互不干扰。
- **优先**：部分类**先由 Web 应用自己的加载器**加载，而非一律先给父加载器，避免父加载器加载了错误版本或冲突依赖。

---

## 4. `static` 变量在哪里初始化？`final static` 呢？

**答要点：**

- **准备阶段**：类变量分配空间，**默认零值**。
- **初始化阶段**：`<clinit>()` 中执行 static 赋值与 static 块，即**用户定义的初始化**。
- **`static final` 基本类型或 String 字面量**：可能在**编译期**入常量池，准备阶段即具备常量值（**无 `<clinit>` 赋值**也可能完成）；若为**运行时计算**的 `final static`，仍在 `<clinit>` 中赋值。

---

## 5. `Class.forName` 与 `ClassLoader.loadClass` 的区别？

**答要点：**

- **`Class.forName(String name)`**：默认 **`initialize=true`**，会触发**链接中的初始化**（执行 static），除非使用重载指定 `initialize=false`。
- **`ClassLoader.loadClass(String name)`**：默认只**加载**（不执行初始化），直到**首次主动使用**类时才初始化。

**选用**：需要立刻执行 static 块（如 JDBC 驱动注册）常用 `Class.forName`；仅探测类存在时可用 `loadClass` 延迟初始化。
