package learning.foundation.util;

import java.util.Objects;

/**
 * 字符串工具类（基础阶段练习）。
 *
 * <p>设计约定：</p>
 * <ul>
 *   <li>工具类不可实例化</li>
 *   <li>方法对 null 的处理遵循“显式约定”</li>
 *   <li>不引入第三方库</li>
 * </ul>
 */

public class StringUtils {
    private StringUtils() {
        throw new AssertionError("No instances.");
    }

    /**
     * 判断字符串是否为空白。
     *
     * <p>当且仅当满足以下任一条件时返回 true：</p>
     * <ul>
     *   <li>s == null</li>
     *   <li>s 只包含空白字符（空格/制表/换行等）</li>
     * </ul>
     *
     * @param s 输入字符串
     * @return 是否为空白
     */
    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    /**
     * 将字符串首字符大写（仅处理首字符，其余字符保持原样）。
     *
     * <p>约定：</p>
     * <ul>
     *   <li>null 返回 null</li>
     *   <li>空串返回空串</li>
     *   <li>仅对第一个字符做 Character.toUpperCase</li>
     * </ul>
     *
     * @param s 输入字符串
     * @return 首字符大写后的字符串
     */
    public static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        char first = s.charAt(0);
        char upperFirst = Character.toUpperCase(first);
        if (first == upperFirst) return s;
        return upperFirst + s.substring(1);
    }
    /**
     * 将 camelCase / PascalCase 转换为 snake_case。
     *
     * <p>目标行为示例：</p>
     * <ul>
     *   <li>userName -> user_name</li>
     *   <li>UserName -> user_name</li>
     *   <li>URLValue -> url_value（连续大写作为一个缩写词处理）</li>
     * </ul>
     *
     * <p>约定：</p>
     * <ul>
     *   <li>null 返回 null</li>
     *   <li>空串返回空串</li>
     *   <li>如果包含下划线 '_'，默认认为已是 snake 风格，原样返回</li>
     * </ul>
     *
     * @param camelCase 输入字符串
     * @return snake_case 字符串
     */
    public static String camelToSnake(String camelCase) {
        if (camelCase == null || camelCase.isEmpty()) return camelCase;
        if (camelCase.indexOf('_') >= 0) return camelCase;
        StringBuilder sb = new StringBuilder(camelCase.length() + 8);
        for (int i = 0; i < camelCase.length(); i++) {
            char c = camelCase.charAt(i);
            boolean isUpper = Character.isUpperCase(c);
            if (isUpper) {
                boolean hasPrev = i > 0;
                boolean prevIsLowerOrDigit =
                        hasPrev && (Character.isLowerCase(camelCase.charAt(i - 1)) || Character.isDigit(camelCase.charAt(i - 1)));
                boolean nextIsLower =
                        i + 1 < camelCase.length() && Character.isLowerCase(camelCase.charAt(i + 1));
                // 插入下划线的两类典型边界：
                // 1) lower/digit + Upper：userName -> user_name
                // 2) acronym boundary：URLValue，在 L|V 处插入：url_value（prev upper, next lower）
                if (hasPrev && (prevIsLowerOrDigit || nextIsLower)) {
                    sb.append('_');
                }
                sb.append(Character.toLowerCase(c));
            } else {
                sb.append(Character.toLowerCase(c));
            }
        }
        return sb.toString();
    }


    /**
     * 截断字符串到指定长度，并追加后缀。
     *
     * <p>约定：</p>
     * <ul>
     *   <li>maxLen &lt; 0：抛 IllegalArgumentException</li>
     *   <li>s == null：返回 null</li>
     *   <li>suffix == null：视为 ""</li>
     *   <li>当 s.length() &lt;= maxLen：原样返回</li>
     *   <li>否则：返回 s.substring(0, maxLen) + suffix</li>
     * </ul>
     *
     * @param s 输入字符串
     * @param maxLen 最大保留长度（不含 suffix）
     * @param suffix 后缀（可为 null）
     * @return 截断后的字符串
     */
    public static String truncate(String s, int maxLen, String suffix) {
        if (maxLen < 0) throw new IllegalArgumentException("maxLen must be >= 0");
        if (s == null) return null;
        String actualSuffix = Objects.requireNonNullElse(suffix, "");
        if (s.length() <= maxLen) return s;
        return s.substring(0, maxLen) + actualSuffix;
    }

}
