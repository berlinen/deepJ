package learning.advanced.collection;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("TopKFinder")
class TopKFinderTest {

    @Test
    void top_k_largest_basic() {
        List<Integer> top = TopKFinder.topKLargest(new int[] {3, 2, 1, 5, 6, 4}, 3);
        assertEquals(List.of(6, 5, 4), top);
    }

    @Test
    void k_zero_returns_empty() {
        assertTrue(TopKFinder.topKLargest(new int[] {1, 2}, 0).isEmpty());
    }

    @Test
    void null_or_empty_array_returns_empty() {
        assertTrue(TopKFinder.topKLargest(null, 3).isEmpty());
        assertTrue(TopKFinder.topKLargest(new int[] {}, 3).isEmpty());
    }

    @Test
    void k_larger_than_n_returns_all_sorted_desc() {
        List<Integer> top = TopKFinder.topKLargest(new int[] {1, 3, 2}, 10);
        assertEquals(List.of(3, 2, 1), top);
    }

    @Test
    void negative_k_throws() {
        assertThrows(IllegalArgumentException.class, () -> TopKFinder.topKLargest(new int[] {1}, -1));
    }
}
