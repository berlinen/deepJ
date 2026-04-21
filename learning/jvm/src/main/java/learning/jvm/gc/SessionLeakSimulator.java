package learning.jvm.gc;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 模拟「静态 Map 持有 Session」导致的堆泄漏场景（TARGET 模块二 · 内存泄漏排查）。
 *
 * <p>静态集合使对象无法被 GC，配合 {@code jstat -gcutil}、{@code jmap -histo}、MAT Dominator Tree 练习。</p>
 */
public final class SessionLeakSimulator {

    /** 典型反模式：静态容器持有业务对象。 */
    @SuppressWarnings("MismatchedQueryAndUpdateOfCollection")
    private static final Map<String, Session> GLOBAL_SESSIONS = new ConcurrentHashMap<>();

    private SessionLeakSimulator() {
        throw new AssertionError("No instances.");
    }

    /**
     * 注册一个 Session；key 长期存活则对应 Session 无法回收。
     *
     * @param id 会话 id（非空）
     * @param payloadBytes 模拟会话态的字节数组（非空）
     */
    public static void register(String id, byte[] payloadBytes) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(payloadBytes, "payloadBytes");
        GLOBAL_SESSIONS.put(id, new Session(id, payloadBytes));
    }

    /**
     * @return 当前静态 Map 中的 Session 数量
     */
    public static int sessionCount() {
        return GLOBAL_SESSIONS.size();
    }

    /**
     * 测试或演示后清空（生产泄漏不会有人调用，此处仅便于单测与重复运行）。
     */
    static void resetForTests() {
        GLOBAL_SESSIONS.clear();
    }

    /**
     * 会话值对象：持有大块字节模拟堆占用。
     *
     * @param id 会话 id
     * @param payload 负载
     */
    public record Session(String id, byte[] payload) {}
}
