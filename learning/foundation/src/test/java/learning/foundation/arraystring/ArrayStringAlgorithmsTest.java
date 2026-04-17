package learning.foundation.arraystring;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("模块四：数组与字符串算法")
class ArrayStringAlgorithmsTest {

    @Test
    void reverse_should_reverse_string() {
        assertEquals("cba", ArrayStringAlgorithms.reverse("abc"));
        assertEquals("", ArrayStringAlgorithms.reverse(""));
        assertEquals("a", ArrayStringAlgorithms.reverse("a"));
    }

    @Test
    void reverse_null_should_throw() {
        assertThrows(NullPointerException.class, () -> ArrayStringAlgorithms.reverse(null));
    }

    @Test
    void palindrome_should_work() {
        assertTrue(ArrayStringAlgorithms.isPalindrome(""));
        assertTrue(ArrayStringAlgorithms.isPalindrome("a"));
        assertTrue(ArrayStringAlgorithms.isPalindrome("abba"));
        assertFalse(ArrayStringAlgorithms.isPalindrome("abca"));
    }

    @Test
    void palindrome_null_should_throw() {
        assertThrows(NullPointerException.class, () -> ArrayStringAlgorithms.isPalindrome(null));
    }

    @Test
    void first_non_repeating_char_should_work() {
        assertEquals(Optional.of('w'), ArrayStringAlgorithms.firstNonRepeatingChar("swiss"));
        assertEquals(Optional.of('a'), ArrayStringAlgorithms.firstNonRepeatingChar("aabbcddee"));
        assertEquals(Optional.empty(), ArrayStringAlgorithms.firstNonRepeatingChar("aabbcc"));
        assertEquals(Optional.empty(), ArrayStringAlgorithms.firstNonRepeatingChar(""));
    }

    @Test
    void first_non_repeating_char_null_should_throw() {
        assertThrows(NullPointerException.class, () -> ArrayStringAlgorithms.firstNonRepeatingChar(null));
    }

    @Test
    void rotate_clockwise_90_should_rotate_square_matrix() {
        int[][] input = {
                {1, 2, 3},
                {4, 5, 6},
                {7, 8, 9}
        };

        int[][] rotated = ArrayStringAlgorithms.rotateClockwise90(input);

        assertArrayEquals(new int[]{7, 4, 1}, rotated[0]);
        assertArrayEquals(new int[]{8, 5, 2}, rotated[1]);
        assertArrayEquals(new int[]{9, 6, 3}, rotated[2]);
    }

    @Test
    void rotate_should_validate_square_matrix() {
        assertThrows(NullPointerException.class, () -> ArrayStringAlgorithms.rotateClockwise90(null));
        assertThrows(IllegalArgumentException.class, () -> ArrayStringAlgorithms.rotateClockwise90(new int[][]{}));
        assertThrows(IllegalArgumentException.class, () -> ArrayStringAlgorithms.rotateClockwise90(new int[][]{{1, 2}}));
        assertThrows(IllegalArgumentException.class, () -> ArrayStringAlgorithms.rotateClockwise90(new int[][]{{1}, {2, 3}}));
    }
}

