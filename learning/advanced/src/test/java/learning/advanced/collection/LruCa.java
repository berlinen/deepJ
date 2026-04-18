package learning.advanced.collection;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

public class LruCa<K, V> extends LinkedHashMap<K, V> {
    private final int capacity;

    public LruCa(int capacity) {
        super(16, 0.75f, true);
        if(capacity < 1) throw new IllegalArgumentException("");
        this.capacity = capacity;
    }

    public int capacity() {
        return capacity;
    }

    @Override
    protected boolean removeEldestEntry(Map.Entry<K, V> eldest) {
        return size() > capacity;
    }

    @Override
    public V get(Object key) {
        Objects.requireNonNull(key, "");
        return super.get(key);
    }

    @Override
    public V put(K key, V value) {
        Objects.requireNonNull(key, "");
        return super.put(key, value);
    }
}
