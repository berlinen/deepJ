package learning.jvm.memory;

import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;

/**
 * 基于 {@link WeakHashMap} 的简易缓存（阶段四 · 模块二弱引用实验与 TARGET 预期产出对齐）。
 *
 * <p>当 key 仅被弱引用可达时，条目可在 GC 后被回收；适合“缓存可有可无、内存紧张时让路”的场景。</p>
 *
 * @param <K> 键类型（通常避免使用会被 intern 或长期强引用的对象作 key，以免无法回收）
 * @param <V> 值类型
 */
public final class WeakRefCache<K, V> {

    private final Map<K, V> store = new WeakHashMap<>();

    /**
     * @param key 键（非空）
     * @param value 值（可为 null）
     */
    public void put(K key, V value) {
        store.put(Objects.requireNonNull(key, "key must not be null"), value);
    }

    /**
     * @param key 键（非空）
     * @return 值；不存在则 {@code null}
     */
    public V get(K key) {
        return store.get(Objects.requireNonNull(key, "key must not be null"));
    }

    /**
     * @return 当前条目数（近似；与 {@link WeakHashMap#size()} 一致，弱语义下仅作观测）
     */
    public int size() {
        return store.size();
    }
}
