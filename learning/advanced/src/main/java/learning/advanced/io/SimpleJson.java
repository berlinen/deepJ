package learning.advanced.io;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 极简 JSON 序列化（练习用，不依赖第三方库）。
 *
 * <p>支持类型：</p>
 * <ul>
 *   <li>{@code null}</li>
 *   <li>{@link Boolean}、{@link Number}</li>
 *   <li>{@link String}</li>
 *   <li>{@link List}（元素递归序列化）</li>
 *   <li>{@link Map}，且 key 必须为 {@link String}</li>
 * </ul>
 */
public final class SimpleJson {

    private SimpleJson() {
        throw new AssertionError("No instances.");
    }

    /**
     * 将值序列化为 JSON 文本。
     *
     * @param value 任意支持的值
     * @return JSON 字符串
     */
    public static String toJson(Object value) {
        if (value == null) {
            return "null";
        }
        if (value instanceof Boolean b) {
            return Boolean.toString(b);
        }
        if (value instanceof Number n) {
            return n.toString();
        }
        if (value instanceof String s) {
            return "\"" + escape(s) + "\"";
        }
        if (value instanceof List<?> list) {
            StringBuilder sb = new StringBuilder();
            sb.append('[');
            for (int i = 0; i < list.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(toJson(list.get(i)));
            }
            sb.append(']');
            return sb.toString();
        }
        if (value instanceof Map<?, ?> map) {
            StringBuilder sb = new StringBuilder();
            sb.append('{');
            boolean first = true;
            for (Map.Entry<?, ?> e : map.entrySet()) {
                if (!(e.getKey() instanceof String key)) {
                    throw new IllegalArgumentException("map keys must be String");
                }
                if (!first) {
                    sb.append(',');
                }
                first = false;
                sb.append(toJson(key));
                sb.append(':');
                sb.append(toJson(e.getValue()));
            }
            sb.append('}');
            return sb.toString();
        }
        throw new IllegalArgumentException("unsupported type: " + value.getClass().getName());
    }

    private static String escape(String s) {
        Objects.requireNonNull(s);
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '\\' -> sb.append("\\\\");
                case '"' -> sb.append("\\\"");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> sb.append(c);
            }
        }
        return sb.toString();
    }
}
