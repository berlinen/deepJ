package learning.foundation.generic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("PageResult 分页结果契约")
class PageResultTest {

    @Test
    void of_should_set_fields_and_make_records_immutable() {
        List<String> records = List.of("a", "b");

        PageResult<String> pageResult = PageResult.of(records, 10, 1, 2);

        assertEquals(records, pageResult.getRecords());
        assertEquals(10, pageResult.getTotal());
        assertEquals(1, pageResult.getPage());
        assertEquals(2, pageResult.getSize());

        assertThrows(UnsupportedOperationException.class, () -> pageResult.getRecords().add("c"));
    }

    @Test
    void of_records_null_should_throw() {
        assertThrows(NullPointerException.class, () -> PageResult.of(null, 0, 1, 1));
    }

    @Test
    void of_total_negative_should_throw() {
        assertThrows(IllegalArgumentException.class, () -> PageResult.of(List.of(), -1, 1, 1));
    }

    @Test
    void of_page_too_small_should_throw() {
        assertThrows(IllegalArgumentException.class, () -> PageResult.of(List.of(), 0, 0, 1));
    }

    @Test
    void of_size_too_small_should_throw() {
        assertThrows(IllegalArgumentException.class, () -> PageResult.of(List.of(), 0, 1, 0));
    }
}

