package learning.foundation.generic;

import java.util.List;
import java.util.Objects;

/**
 * 泛型通配符与 PECS 练习（学习用）。
 */
public final class GenericExercises {
    private GenericExercises() {
        throw new AssertionError("No instances.");
    }

    /**
     * 读取列表第一个元素（Producer: extends）。
     *
     * @param list 生产者列表
     * @param <T> 元素类型
     * @return 第一个元素
     */
    public static <T> T first(List<? extends T> list) {
        Objects.requireNonNull(list, "list must not be null");
        if (list.isEmpty()) throw new IllegalArgumentException("list must not be empty");
        return list.getFirst();
    }

    /**
     * 向列表添加一个元素（Consumer: super）。
     *
     * @param list 消费者列表
     * @param value 要添加的值
     * @param <T> 元素类型
     */
    public static <T> void addOne(List<? super T> list, T value) {
        Objects.requireNonNull(list, "list must not be null");
        list.add(value);
    }

    /**
     * 把 src 的元素复制到 dst（PECS：src extends，dst super）。
     *
     * @param src 生产者
     * @param dst 消费者
     * @param <T> 元素类型
     */
    public static <T> void copyAll(List<? extends T> src, List<? super T> dst) {
        Objects.requireNonNull(src, "src must not be null");
        Objects.requireNonNull(dst, "dst must not be null");
        for (T t : src) {
            dst.add(t);
        }
    }
}

