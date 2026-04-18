# Java 进阶 · 模块四：IO 体系（面试）

来源：`learning/advanced/TARGET.md` 模块四。

---

## 1. BIO、NIO、AIO 的区别？Java 中 NIO 的核心组件是什么？

- **BIO（阻塞 IO）**：传统 `InputStream/OutputStream`，读写常阻塞线程。
- **NIO（New IO）**：`Channel` + `Buffer` + `Selector`（多路复用），适合高并发网络与块传输。
- **AIO（异步 IO）**：异步回调模型（Java 7 `AsynchronousFileChannel` 等），使用场景相对少。

Java NIO 核心（面试抓关键词）：

- **`Channel`**：与 `Buffer` 交互的数据通道（如 `FileChannel`）。
- **`Buffer`**：读写缓冲区（`position/limit/capacity`，`flip/clear`）。
- **`Selector`**：单线程监听多 `Channel` 的就绪事件（网络多路复用）。

---

## 2. `ByteBuffer` 的 `flip()` 做了什么？为什么必须调用？

- `flip()`：把 `limit` 设为当前 `position`，再把 `position` 置 0，用于**从写模式切换到读模式**（准备读取刚写入的数据）。
- 不 `flip()` 就读：读位置/边界错误，可能读到空数据或错误区间。

---

## 3. `Selector` 如何实现单线程处理多个连接？

面试要点：

- `Selector` 注册多个 `SelectableChannel`（如 `SocketChannel`）与感兴趣的事件（读/写/连接）。
- `select()` 阻塞直到有就绪事件，返回后遍历 `selectedKeys` 处理。
- 单线程事件循环避免大量线程上下文切换（Reactor 模式基础）。

---

## 4. Java 序列化（`Serializable`）的缺点是什么？企业中通常用什么替代？

缺点：

- **脆弱**：类结构变更容易导致反序列化失败（`serialVersionUID` 管理成本）。
- **安全风险**：反序列化_gadget 攻击面（历史上多次漏洞）。
- **性能/体积**：相比 JSON/Protobuf 等通常更差。

替代：

- **JSON**（Jackson / Gson）、**Protobuf**、**Avro** 等显式 schema 或契约化格式。

---

## 与本仓库练习的对应关系

- `NioFileCopy`：`FileChannel` + `ByteBuffer` 循环复制；`transferFrom` 批量传输；BIO 对照。
- `CsvParser`：`BufferedReader` 流式读取 + 容错日志。
- `SimpleJson`：手写最小 JSON 序列化（理解“状态 → 文本”）。
