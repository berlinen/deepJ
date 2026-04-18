package learning.advanced.stream;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * 订单（阶段二 · 模块三 Stream 练习）。
 *
 * <p>说明：{@link #getAmount()} 表示订单金额；统计“消费”时通常仅汇总 {@link OrderStatus#PAID}。</p>
 */
public final class Order {

    private final long userId;
    private final BigDecimal amount;
    private final OrderStatus status;
    private final List<Long> productIds;

    /**
     * @param userId 用户 ID
     * @param amount 金额（非空，&gt;= 0）
     * @param status 状态（非空）
     * @param productIds 商品 ID 列表（可为 null，视为空列表）
     */
    public Order(long userId, BigDecimal amount, OrderStatus status, List<Long> productIds) {
        this.userId = userId;
        this.amount = Objects.requireNonNull(amount, "amount must not be null");
        if (amount.signum() < 0) throw new IllegalArgumentException("amount must be >= 0");
        this.status = Objects.requireNonNull(status, "status must not be null");
        this.productIds = productIds == null ? List.of() : List.copyOf(productIds);
    }

    /**
     * @return 用户 ID
     */
    public long getUserId() {
        return userId;
    }

    /**
     * @return 金额
     */
    public BigDecimal getAmount() {
        return amount;
    }

    /**
     * @return 状态
     */
    public OrderStatus getStatus() {
        return status;
    }

    /**
     * @return 本订单包含的商品 ID（只读）
     */
    public List<Long> getProductIds() {
        return productIds;
    }
}
