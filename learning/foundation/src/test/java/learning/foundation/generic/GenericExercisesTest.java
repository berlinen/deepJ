package learning.foundation.generic;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("泛型：通配符与 PECS 练习")
class GenericExercisesTest {

    @Test
    void first_should_read_from_extends_list() {
        List<Integer> ints = List.of(1, 2, 3);
        Number first = GenericExercises.first(ints);
        assertEquals(1, first);
    }

    @Test
    void first_empty_should_throw() {
        assertThrows(IllegalArgumentException.class, () -> GenericExercises.first(List.of()));
    }

    @Test
    void add_one_should_write_to_super_list() {
        List<Number> numbers = new ArrayList<>();
        GenericExercises.addOne(numbers, 1); // Integer -> Number
        assertEquals(List.of(1), numbers);
    }

    @Test
    void copy_all_should_follow_pecs() {
        List<Integer> src = List.of(1, 2);
        List<Number> dst = new ArrayList<>();

        GenericExercises.copyAll(src, dst);

        assertEquals(List.of(1, 2), dst);
    }
}

