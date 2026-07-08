package learning.foundation.util;

import java.util.Objects;

/**
 * String utility methods used by the foundation learning module.
 */
public final class StringUtils {

    private StringUtils() {
        throw new IllegalStateException("Utility class");
    }

    /**
     * Returns {@code true} when the input is {@code null}, empty, or only contains whitespace.
     *
     * @param text input text
     * @return whether the text is blank
     */
    public static boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    /**
     * Capitalizes the first code point and keeps the remaining content unchanged.
     *
     * @param text input text
     * @return capitalized text, or the original input when it is {@code null} or empty
     */
    public static String capitalize(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }

        int firstCodePoint = text.codePointAt(0);
        int titleCaseCodePoint = Character.toTitleCase(firstCodePoint);
        if (firstCodePoint == titleCaseCodePoint) {
            return text;
        }

        int firstCodePointLength = Character.charCount(firstCodePoint);
        return new StringBuilder(text.length())
                .appendCodePoint(titleCaseCodePoint)
                .append(text, firstCodePointLength, text.length())
                .toString();
    }

    /**
     * Converts camelCase or PascalCase text to snake_case.
     *
     * @param camelCase input text
     * @return snake_case text, or the original input when it is {@code null} or empty
     */
    public static String camelToSnake(String camelCase) {
        if (camelCase == null || camelCase.isEmpty()) {
            return camelCase;
        }

        StringBuilder builder = new StringBuilder(camelCase.length() + 8);
        for (int index = 0; index < camelCase.length(); index++) {
            char current = camelCase.charAt(index);
            if (Character.isUpperCase(current)) {
                if (shouldInsertUnderscore(camelCase, index)) {
                    builder.append('_');
                }
                builder.append(Character.toLowerCase(current));
                continue;
            }
            builder.append(current);
        }
        return builder.toString();
    }

    /**
     * Truncates text to the requested maximum length and appends a suffix when truncation happens.
     *
     * @param text input text
     * @param maxLength maximum allowed length
     * @param suffix suffix appended after truncation
     * @return truncated text or the original input when truncation is unnecessary
     */
    public static String truncate(String text, int maxLength, String suffix) {
        validateTruncateArguments(maxLength, suffix);
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength - suffix.length()) + suffix;
    }

    private static boolean shouldInsertUnderscore(String camelCase, int index) {
        if (index == 0) {
            return false;
        }

        char previous = camelCase.charAt(index - 1);
        if (previous == '_') {
            return false;
        }

        if (Character.isLowerCase(previous) || Character.isDigit(previous)) {
            return true;
        }

        boolean hasNextCharacter = index + 1 < camelCase.length();
        return hasNextCharacter && Character.isLowerCase(camelCase.charAt(index + 1));
    }

    private static void validateTruncateArguments(int maxLength, String suffix) {
        Objects.requireNonNull(suffix, "suffix must not be null");
        if (maxLength < 0) {
            throw new IllegalArgumentException("maxLength must not be negative");
        }
        if (suffix.length() > maxLength) {
            throw new IllegalArgumentException("suffix length must not exceed maxLength");
        }
    }
}
