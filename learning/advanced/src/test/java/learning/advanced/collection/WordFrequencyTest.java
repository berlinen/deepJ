package learning.advanced.collection;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("WordFrequency")
class WordFrequencyTest {

    @Test
    void top_10_frequent_words() {
        String text = "the the the a a hello hello world world world world";
        List<Map.Entry<String, Long>> top = WordFrequency.topNFrequentWords(text, 10);
        assertFalse(top.isEmpty());
        assertEquals("world", top.get(0).getKey());
        assertEquals(4L, top.get(0).getValue());
        assertEquals("the", top.get(1).getKey());
        assertEquals(3L, top.get(1).getValue());
        assertEquals("a", top.get(2).getKey());
        assertEquals(2L, top.get(2).getValue());
        assertEquals("hello", top.get(3).getKey());
        assertEquals(2L, top.get(3).getValue());
    }

    @Test
    void null_text_treated_as_empty() {
        assertTrue(WordFrequency.topNFrequentWords(null, 5).isEmpty());
    }

    @Test
    void invalid_top_n_throws() {
        assertThrows(IllegalArgumentException.class, () -> WordFrequency.topNFrequentWords("a", 0));
    }
}
