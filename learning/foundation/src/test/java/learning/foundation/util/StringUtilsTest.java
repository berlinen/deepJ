package learning.foundation.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

@DisplayName("StringUtils")
class StringUtilsTest {
  @Nested
  @DisplayName("isBlank")
  class IsBlankTests {
    @Test
    void null_is_blank() {
      assertTrue(StringUtils.isBlank(null));
    }

    @Test
    void empty_is_blank() {
      assertTrue(StringUtils.isBlank(""));
    }

    @Test
    void spaces_is_blank() {
      assertTrue(StringUtils.isBlank("   "));
    }

    @Test
    void tabs_newlines_is_blank() {
      assertTrue(StringUtils.isBlank("\n\t"));
    }

    @Test
    void non_blank_is_not_blank() {
      assertFalse(StringUtils.isBlank("a"));
      assertFalse(StringUtils.isBlank(" a "));
    }
  }

  @Nested
  @DisplayName("capitalize")
  class CapitalizeTests {
    @Test
    void null_returns_null() {
      assertNull(StringUtils.capitalize(null));
    }

    @Test
    void empty_returns_empty() {
      assertEquals("", StringUtils.capitalize(""));
    }

    @Test
    void lowercase_first_char_becomes_uppercase() {
      assertEquals("Hello", StringUtils.capitalize("hello"));
    }

    @Test
    void only_first_char_changes_rest_kept() {
      assertEquals("HELLO", StringUtils.capitalize("hELLO"));
    }

    @Test
    void non_letter_first_char_kept() {
      assertEquals("1abc", StringUtils.capitalize("1abc"));
    }
  }

  @Nested
  @DisplayName("camelToSnake")
  class CamelToSnakeTests {
    @Test
    void null_returns_null() {
      assertNull(StringUtils.camelToSnake(null));
    }

    @Test
    void empty_returns_empty() {
      assertEquals("", StringUtils.camelToSnake(""));
    }

    @Test
    void basic_camel_case() {
      assertEquals("user_name", StringUtils.camelToSnake("userName"));
    }

    @Test
    void pascal_case() {
      assertEquals("user_name", StringUtils.camelToSnake("UserName"));
    }

    @Test
    void acronym_boundary() {
      assertEquals("url_value", StringUtils.camelToSnake("URLValue"));
    }

    @Test
    void already_snake_kept() {
      assertEquals("already_snake", StringUtils.camelToSnake("already_snake"));
    }
  }

  @Nested
  @DisplayName("truncate")
  class TruncateTests {
    @Test
    void negative_maxLen_throws() {
      assertThrows(IllegalArgumentException.class, () -> StringUtils.truncate("abcd", -1, "..."));
    }

    @Test
    void null_input_returns_null() {
      assertNull(StringUtils.truncate(null, 3, "..."));
    }

    @Test
    void shorter_or_equal_returns_original() {
      assertEquals("abc", StringUtils.truncate("abc", 3, "..."));
    }

    @Test
    void longer_truncates_and_appends_suffix() {
      assertEquals("abc...", StringUtils.truncate("abcd", 3, "..."));
    }

    @Test
    void zero_maxLen_returns_suffix_only() {
      assertEquals("...", StringUtils.truncate("abcd", 0, "..."));
    }

    @Test
    void null_suffix_treated_as_empty() {
      assertEquals("ab", StringUtils.truncate("abcd", 2, null));
    }
  }


}