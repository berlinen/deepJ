package learning.advanced.collection;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 基于 {@link LinkedHashMap} 的 LRU 缓存（阶段二 · 模块一）。
 *
 * <p>访问顺序模式：最近访问的 entry 会移到链表尾部；超出容量时移除最久未使用的（头部）。</p>
 *
 * @param <K> 键类型
 * @param <V> 值类型
 */
public class LruCache<K, V> extends LinkedHashMap<K, V> {

    private final int capacity;

    /**
     * @param capacity 最大容量（必须 &gt; 0）
     */
    public LruCache(int capacity) {
        super(16, 0.75f, true);
        if (capacity < 1) throw new IllegalArgumentException("capacity must be >= 1");
        this.capacity = capacity;
    }

    /**
     * @return 最大容量
     */
    public int capacity() {
        return capacity;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > capacity;
    }

    /**
     * 获取值；若 key 存在则视为访问，更新 LRU 顺序。
     *
     * @param key 键（非空）
     * @return 值，可能为 null（若允许存 null 值）
     */
    @Override
    public V get(Object key) {
        Objects.requireNonNull(key, "key must not be null");
        return super.get(key);
    }

    /**
     * 放入键值；若 key 已存在则更新并视为最近使用。
     *
     * @param key 键（非空）
     * @param value 值
     * @return 旧值
     */
    @Override
    public V put(K key, V value) {
        Objects.requireNonNull(key, "key must not be null");
        return super.put(key, value);
    }
}
