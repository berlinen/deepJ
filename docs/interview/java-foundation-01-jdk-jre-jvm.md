# Java 基础 · 模块一：JDK / 编译与入口（面试）

来源：`learning/foundation/TARGET.md` 模块一。

---

## 1. JVM、JRE、JDK 的区别？

**答要点：**

- **JVM（Java Virtual Machine）**：执行字节码（`.class`）的运行时，负责内存管理、垃圾回收、字节码解释/ JIT 编译等。同一份字节码可在不同操作系统上由各自 JVM 实现执行，体现「一次编写，到处运行」。
- **JRE（Java Runtime Environment）**：**运行** Java 程序所需环境，通常包含 JVM + 标准类库（`rt.jar` / 模块化的 `java.*` 等）。终端用户部署应用往往只需 JRE（或内含 JRE 的发行包）。
- **JDK（Java Development Kit）**：**开发** Java 程序所需工具集，在 JRE 之上增加编译器 `javac`、调试器、诊断工具（`jcmd`、`jmap` 等）、可能包含源码与文档。

**一句话**：JDK ⊃ JRE ⊃ JVM（常见产品布局如此表述即可）。

---

## 2. Java 是编译型还是解释型语言？为什么说两者都有？

**答要点：**

- **编译**：`.java` 经 `javac` 编译为与平台无关的**字节码**（`.class`），不是直接生成机器码。
- **执行**：字节码由 JVM **解释执行**，同时 HotSpot 等 JVM 会对热点代码 **JIT 编译**为本地机器码，兼顾启动速度与长期运行性能。

因此常说 Java **先编译后执行**，运行时又带**解释 + JIT**，不宜简单归为「纯编译」或「纯解释」。

---

## 3. Java 的 `main` 方法为什么必须是 `public static void`？

**答要点：**

- **`public`**：JVM 作为类外部调用方需要能访问入口；非 `public` 则对 JVM 不可见（标准入口约定）。
- **`static`**：程序启动时尚未创建实例，无法通过对象调用实例方法；`static` 使 JVM 可直接通过类名加载并调用。
- **`void`**：约定不向调用方返回退出码；进程退出码由 `System.exit` 等机制表达，而非 `main` 返回值（与 C 等不同）。
- **签名**：`public static void main(String[] args)` — `String[] args` 承载命令行参数。

（若追问：Java 21 起有未标准化的「无 `static` 的 main」预览特性，面试仍以传统 `static main` 为准。）

---

## 延伸：JAVA_HOME 与 PATH（简述）

- **PATH**：操作系统查找可执行文件的目录列表；把 `JAVA_HOME/bin` 加入 PATH 后，命令行可直接执行 `java`、`javac`。
- **JAVA_HOME**：指向 JDK 安装根目录，便于脚本、IDE、构建工具（Maven、Gradle）统一引用，避免把绝对路径写死在各处。
