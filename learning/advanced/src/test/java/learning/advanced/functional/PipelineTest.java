package learning.advanced.functional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Pipeline（Function 链）")
class PipelineTest {

    @Test
    void string_pipeline_trim_lower_remove_special() {
        String out =
                new Pipeline<String>()
                        .addStage(String::trim)
                        .addStage(String::toLowerCase)
                        .addStage(Pipeline::removeNonAlphanumeric)
                        .execute("  Hello-World!  ");

        assertEquals("helloworld", out);
    }

    @Test
    void add_stage_is_chainable() {
        Pipeline<Integer> p = new Pipeline<Integer>().addStage(n -> n + 1).addStage(n -> n * 2);
        assertEquals(2, p.stageCount());
        assertEquals(6, p.execute(2));
    }

    @Test
    void null_stage_throws() {
        assertThrows(NullPointerException.class, () -> new Pipeline<String>().addStage(null));
    }
}
