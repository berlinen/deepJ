package learning.concurrency.deadlock;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * 转账服务：按账户 ID 升序对“锁条纹”加锁，避免双向转账时循环等待死锁（阶段三 · 模块四）。
 *
 * <p>说明：本练习使用不可变 {@link Account}，锁用于演示并发场景下的加锁顺序；生产环境通常锁的是共享可变账户对象或账户行。</p>
 */
public final class TransferService {

    private TransferService() {
        throw new AssertionError("No instances.");
    }

    /**
     * 从 {@code from} 向 {@code to} 转账 {@code amount}。
     *
     * @param from 付款账户（非空）
     * @param to 收款账户（非空）
     * @param amount 金额（非空，&gt; 0）
     * @return 转账后的 [newFrom, newTo]
     */
    public static Account[] transfer(Account from, Account to, BigDecimal amount) {
        Objects.requireNonNull(from, "from must not be null");
        Objects.requireNonNull(to, "to must not be null");
        Objects.requireNonNull(amount, "amount must not be null");
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("amount must be > 0");
        }
        if (from.id() == to.id()) {
            throw new IllegalArgumentException("from and to must differ");
        }

        Account low = from.id() < to.id() ? from : to;
        Account high = from.id() < to.id() ? to : from;
        Object lockLow = lockFor(low.id());
        Object lockHigh = lockFor(high.id());

        synchronized (lockLow) {
            synchronized (lockHigh) {
                if (from.balance().compareTo(amount) < 0) {
                    throw new IllegalStateException("insufficient balance");
                }
                Account newFrom = new Account(from.id(), from.balance().subtract(amount));
                Account newTo = new Account(to.id(), to.balance().add(amount));
                return new Account[] {newFrom, newTo};
            }
        }
    }

    private static final Object[] LOCKS = new Object[1024];

    static {
        for (int i = 0; i < LOCKS.length; i++) {
            LOCKS[i] = new Object();
        }
    }

    private static Object lockFor(long id) {
        int idx = (int) (id % LOCKS.length);
        if (idx < 0) {
            idx += LOCKS.length;
        }
        return LOCKS[idx];
    }
}
