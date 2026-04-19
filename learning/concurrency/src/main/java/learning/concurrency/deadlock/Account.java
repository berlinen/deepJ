package learning.concurrency.deadlock;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 转账练习用账户（阶段三 · 模块四）。
 *
 * @param id 账户 ID（全局唯一，用于加锁排序）
 * @param balance 余额
 */
public record Account(long id, BigDecimal balance) {

    /**
     * @param id 账户 ID
     * @param balance 余额（非空，&gt;= 0）
     */
    public Account {
        Objects.requireNonNull(balance, "balance must not be null");
        if (balance.signum() < 0) {
            throw new IllegalArgumentException("balance must be >= 0");
        }
    }
}
