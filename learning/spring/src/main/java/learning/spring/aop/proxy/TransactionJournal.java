package learning.spring.aop.proxy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 教学用「事务日志」：记录代理层对 begin / commit / rollback 的调用顺序，便于单测断言。
 */
public final class TransactionJournal {
    private final List<String> events = new ArrayList<>();

    /**
     * 记录一次 begin。
     */
    public void begin() {
        events.add("BEGIN");
    }

    /**
     * 记录一次 commit。
     */
    public void commit() {
        events.add("COMMIT");
    }

    /**
     * 记录一次 rollback。
     */
    public void rollback() {
        events.add("ROLLBACK");
    }

    /**
     * @return 不可变的事件序列副本
     */
    public List<String> events() {
        return Collections.unmodifiableList(new ArrayList<>(events));
    }
}
