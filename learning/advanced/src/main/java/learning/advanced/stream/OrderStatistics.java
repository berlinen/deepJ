package learning.advanced.stream;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 订单统计：同一题目提供 <strong>Stream</strong> 与 <strong>命令式 for</strong> 两种实现（阶段二 · 模块三）。
 *
 * <p>约定：</p>
 * <ul>
 *   <li>「消费金额」相关统计仅统计 {@link OrderStatus#PAID} 订单。</li>
 *   <li>金额汇总使用 {@link BigDecimal}，避免 double 精度问题。</li>
 * </ul>
 */
public final class OrderStatistics {

    private OrderStatistics() {
        throw new AssertionError("No instances.");
    }

    // --- 1. 按用户汇总已支付订单总金额 ---

    /**
     * Stream：按用户分组，汇总已支付金额。
     *
     * @param orders 订单列表（非空，元素非空）
     * @return userId -&gt; 总金额
     */
    public static Map<Long, BigDecimal> totalPaidAmountByUserStream(List<Order> orders) {
        Objects.requireNonNull(orders, "orders must not be null");
        return orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PAID)
                .collect(
                        Collectors.groupingBy(
                                Order::getUserId,
                                Collectors.reducing(
                                        BigDecimal.ZERO, Order::getAmount, BigDecimal::add)));
    }

    /**
     * 命令式：按用户分组，汇总已支付金额。
     *
     * @param orders 订单列表（非空，元素非空）
     * @return userId -&gt; 总金额
     */
    public static Map<Long, BigDecimal> totalPaidAmountByUserImperative(List<Order> orders) {
        Objects.requireNonNull(orders, "orders must not be null");
        Map<Long, BigDecimal> map = new HashMap<>();
        for (Order o : orders) {
            if (o.getStatus() != OrderStatus.PAID) {
                continue;
            }
            map.merge(o.getUserId(), o.getAmount(), BigDecimal::add);
        }
        return Collections.unmodifiableMap(map);
    }

    // --- 2. 消费金额 Top 3 的用户（仅已支付）---

    /**
     * Stream：已支付金额 Top3 用户 ID（金额降序；不足 3 个则返回全部）。
     *
     * @param orders 订单列表（非空）
     * @return userId 列表
     */
    public static List<Long> top3UserIdsByPaidSpendStream(List<Order> orders) {
        Map<Long, BigDecimal> totals = totalPaidAmountByUserStream(orders);
        return totals.entrySet().stream()
                .sorted(
                        Map.Entry.<Long, BigDecimal>comparingByValue()
                                .reversed()
                                .thenComparing(Map.Entry::getKey))
                .limit(3)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    /**
     * 命令式：已支付金额 Top3 用户 ID。
     *
     * @param orders 订单列表（非空）
     * @return userId 列表
     */
    public static List<Long> top3UserIdsByPaidSpendImperative(List<Order> orders) {
        Map<Long, BigDecimal> totals = totalPaidAmountByUserImperative(orders);
        List<Map.Entry<Long, BigDecimal>> entries = new ArrayList<>(totals.entrySet());
        entries.sort(
                Map.Entry.<Long, BigDecimal>comparingByValue()
                        .reversed()
                        .thenComparing(Map.Entry::getKey));
        List<Long> out = new ArrayList<>(Math.min(3, entries.size()));
        for (int i = 0; i < entries.size() && i < 3; i++) {
            out.add(entries.get(i).getKey());
        }
        return out;
    }

    // --- 3. 各状态订单数量 ---

    /**
     * Stream：按状态计数。
     *
     * @param orders 订单列表（非空）
     * @return 状态 -&gt; 数量
     */
    public static Map<OrderStatus, Long> countByStatusStream(List<Order> orders) {
        Objects.requireNonNull(orders, "orders must not be null");
        return orders.stream().collect(Collectors.groupingBy(Order::getStatus, Collectors.counting()));
    }

    /**
     * 命令式：按状态计数。
     *
     * @param orders 订单列表（非空）
     * @return 状态 -&gt; 数量
     */
    public static Map<OrderStatus, Long> countByStatusImperative(List<Order> orders) {
        Objects.requireNonNull(orders, "orders must not be null");
        Map<OrderStatus, Long> map = new HashMap<>();
        for (Order o : orders) {
            map.merge(o.getStatus(), 1L, Long::sum);
        }
        return Collections.unmodifiableMap(map);
    }

    // --- 4. 购买指定商品的用户：去重 + userId 升序 ---

    /**
     * Stream：购买过指定 {@code productId} 的用户 ID（任意订单状态，只要订单行包含该商品）。
     *
     * @param orders 订单列表（非空）
     * @param productId 商品 ID
     * @return 去重后的 userId，升序
     */
    public static List<Long> buyerUserIdsForProductStream(List<Order> orders, long productId) {
        Objects.requireNonNull(orders, "orders must not be null");
        return orders.stream()
                .filter(o -> o.getProductIds().contains(productId))
                .map(Order::getUserId)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    /**
     * 命令式：购买过指定商品的用户 ID。
     *
     * @param orders 订单列表（非空）
     * @param productId 商品 ID
     * @return 去重后的 userId，升序
     */
    public static List<Long> buyerUserIdsForProductImperative(List<Order> orders, long productId) {
        Objects.requireNonNull(orders, "orders must not be null");
        Set<Long> set = new HashSet<>();
        for (Order o : orders) {
            if (o.getProductIds().contains(productId)) {
                set.add(o.getUserId());
            }
        }
        List<Long> list = new ArrayList<>(set);
        Collections.sort(list);
        return list;
    }

    // --- 5. 已支付订单的商品 ID 汇总（flatMap）---

    /**
     * Stream：所有已支付订单中的商品 ID（扁平化；不去重，保持出现顺序）。
     *
     * @param orders 订单列表（非空）
     * @return 商品 ID 列表
     */
    public static List<Long> paidOrderProductIdsFlatStream(List<Order> orders) {
        Objects.requireNonNull(orders, "orders must not be null");
        return orders.stream()
                .filter(o -> o.getStatus() == OrderStatus.PAID)
                .flatMap(o -> o.getProductIds().stream())
                .collect(Collectors.toList());
    }

    /**
     * 命令式：所有已支付订单中的商品 ID（扁平化）。
     *
     * @param orders 订单列表（非空）
     * @return 商品 ID 列表
     */
    public static List<Long> paidOrderProductIdsFlatImperative(List<Order> orders) {
        Objects.requireNonNull(orders, "orders must not be null");
        List<Long> out = new ArrayList<>();
        for (Order o : orders) {
            if (o.getStatus() != OrderStatus.PAID) {
                continue;
            }
            out.addAll(o.getProductIds());
        }
        return out;
    }
}
