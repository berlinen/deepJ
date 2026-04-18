# 笔记：阶段二 · 模块三 Stream（2026-04-18）

## 背景

对齐 `learning/advanced/TARGET.md` 模块三：

- `Order` / `OrderStatus`：最小订单模型（含 `List<Long> productIds`）。
- `OrderStatistics`：5 道题均提供 **Stream** 与 **for 循环** 两套实现，并用单测保证结果一致。

## 约定

- “消费金额”相关：只统计 `PAID`（`totalPaidAmountByUser*`、`top3*`、`paidOrderProductIds*`）。
- 状态统计 `countByStatus*`：统计全部订单。
- 购买某商品用户：订单 `productIds` 包含该商品即算（不区分状态）。

## 验证

```bash
cd learning/advanced && mvn test
```
