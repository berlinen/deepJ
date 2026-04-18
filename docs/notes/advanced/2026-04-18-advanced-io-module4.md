# 笔记：阶段二 · 模块四 IO/NIO（2026-04-18）

## 背景

对齐 `learning/advanced/TARGET.md` 模块四：

1. `NioFileCopy`：`ByteBuffer` 读写循环、`FileChannel#transferFrom`、BIO 对照。
2. `CsvParser`：表头 `id,username,displayName`，流式 `BufferedReader`，坏行跳过 + `Logger`。
3. `SimpleJson`：无第三方，支持 `null`/布尔/数字/字符串/`List`/`Map<String,?>` 嵌套。

## 本地压测（100MB）

文档要求可用 `System.nanoTime()` 对比 NIO/BIO；本仓库单测用小文件校验**字节级一致**。你可本地生成 100MB 文件后调用三种 copy 方法自行对比耗时。

## 验证

```bash
cd learning/advanced && mvn test
```
