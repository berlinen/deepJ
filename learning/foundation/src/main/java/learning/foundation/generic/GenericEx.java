package learning.foundation.generic;

import java.util.List;
import java.util.Objects;

public final class GenericEx {
    private GenericEx() {
        throw new AssertionError("No instances");
    }

    public static <T> T first(List<? extends T> list) {
        Objects.requireNonNull(list, "list must not be null");
        if(list.isEmpty()) throw new IllegalArgumentException("list must not be empty");
        return list.getFirst();
    }

    public static <T> void add(List<? super T> list, T v) {
        Objects.requireNonNull(list, "list must not be null");
        list.add(v);
    }

    public static <T> void copyAll(List<? extends T> src, List<? super T> dst) {
        Objects.requireNonNull(src, "src must not be null");
        Objects.requireNonNull(dst, "dst must not be null");
        for(T t: src){
            dst.add(t);
        }

    }
}
