package learning.advanced.io;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SimpleJson")
class SimpleJsonTest {

    @Test
    void serializes_nested_structure() {
        Map<String, Object> address = new LinkedHashMap<>();
        address.put("city", "Shanghai");

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("id", 1);
        root.put("name", "demo");
        root.put("tags", List.of("a", "b"));
        root.put("address", address);

        assertEquals(
                "{\"id\":1,\"name\":\"demo\",\"tags\":[\"a\",\"b\"],\"address\":{\"city\":\"Shanghai\"}}",
                SimpleJson.toJson(root));
    }

    @Test
    void escapes_string() {
        assertEquals("\"a\\\"b\\\\c\"", SimpleJson.toJson("a\"b\\c"));
    }

    @Test
    void unsupported_type_throws() {
        assertThrows(IllegalArgumentException.class, () -> SimpleJson.toJson(new Object()));
    }
}
