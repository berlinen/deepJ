package learning.advanced.io;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("CsvParser")
class CsvParserTest {

    @Test
    void parses_valid_rows_and_skips_bad_lines(@TempDir Path dir) throws Exception {
        Path csv = dir.resolve("users.csv");
        String content =
                """
                id,username,displayName
                1,alice,Alice
                bad-line
                2,bob,Bob
                ,x,y
                """;
        Files.writeString(csv, content, StandardCharsets.UTF_8);

        List<CsvUser> users = CsvParser.parseUsers(csv);

        assertEquals(2, users.size());
        assertEquals(new CsvUser(1L, "alice", "Alice"), users.get(0));
        assertEquals(new CsvUser(2L, "bob", "Bob"), users.get(1));
    }
}
