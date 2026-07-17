package learning.foundation.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StringUtilsTest {

    @ParameterizedTest
    @NullSource
    @EmptySource
    @ValueSource(strings = {" ", "   ", "\t", "\n", "\u3000"})
    @DisplayName("isBlank should return true for null, empty, and whitespace-only text")
    void isBlank_blankInput_returnsTrue(String input) {
        assertTrue(StringUtils.isBlank(input));
    }

    @ParameterizedTest
    @ValueSource(strings = {"java", " java ", "0", "hello\tworld"})
    @DisplayName("isBlank should return false when non-whitespace characters exist")
    void isBlank_nonBlankInput_returnsFalse(String input) {
        assertFalse(StringUtils.isBlank(input));
    }

    @ParameterizedTest
    @CsvSource({
            "java, Java",
            "helloWorld, HelloWorld",
            "j, J",
            "1name, 1name",
            "Java, Java"
    })
    @DisplayName("capitalize should uppercase the first code point when needed")
    void capitalize_validInput_returnsExpectedText(String input, String expected) {
        assertEquals(expected, StringUtils.capitalize(input));
    }

    @Test
    @DisplayName("capitalize should preserve null and empty input")
    void capitalize_nullOrEmpty_returnsOriginalInput() {
        assertNull(StringUtils.capitalize(null));
        assertEquals("", StringUtils.capitalize(""));
    }

    @ParameterizedTest
    @CsvSource({
            "userName, user_name",
            "UserName, user_name",
            "userID, user_id",
            "URLValue, url_value",
            "user_name, user_name"
    })
    @DisplayName("camelToSnake should convert camel case boundaries to underscores")
    void camelToSnake_validInput_returnsSnakeCase(String input, String expected) {
        assertEquals(expected, StringUtils.camelToSnake(input));
    }

    @Test
    @DisplayName("camelToSnake should preserve null and empty input")
    void camelToSnake_nullOrEmpty_returnsOriginalInput() {
        assertNull(StringUtils.camelToSnake(null));
        assertEquals("", StringUtils.camelToSnake(""));
    }

    @Test
    @DisplayName("truncate should return original text when truncation is unnecessary")
    void truncate_textWithinLimit_returnsOriginalText() {
        assertNull(StringUtils.truncate(null, 5, "..."));
        assertEquals("java", StringUtils.truncate("java", 4, "..."));
        assertEquals("java", StringUtils.truncate("java", 8, "..."));
    }

    @Test
    @DisplayName("truncate should append suffix after trimming to the target length")
    void truncate_textExceedsLimit_returnsTruncatedText() {
        assertEquals("deep...", StringUtils.truncate("deepjava-learning", 7, "..."));
        assertEquals("", StringUtils.truncate("java", 0, ""));
    }

    @Test
    @DisplayName("truncate should reject invalid arguments")
    void truncate_invalidArguments_throwsException() {
        assertThrows(IllegalArgumentException.class, () -> StringUtils.truncate("java", -1, ""));
        assertThrows(IllegalArgumentException.class, () -> StringUtils.truncate("java", 2, "..."));
        assertThrows(NullPointerException.class, () -> StringUtils.truncate("java", 4, null));
    }
}
