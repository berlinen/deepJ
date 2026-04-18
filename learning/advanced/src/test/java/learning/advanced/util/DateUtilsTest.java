package learning.advanced.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("DateUtils")
class DateUtilsTest {

    private static final ZoneId SHANGHAI = ZoneId.of("Asia/Shanghai");

    @Test
    void display_format_roundtrip() {
        LocalDateTime ldt = LocalDateTime.of(2026, 4, 18, 15, 30, 45);
        String s = DateUtils.formatForDisplay(ldt);
        assertEquals("2026-04-18 15:30:45", s);
        assertEquals(ldt, DateUtils.parseFromDisplay(s));
    }

    @Test
    void api_iso_roundtrip() {
        LocalDateTime ldt = LocalDateTime.of(2026, 4, 18, 8, 0, 0);
        ZonedDateTime zdt = DateUtils.toApiZoned(ldt, SHANGHAI);
        String iso = DateUtils.formatForApi(zdt);
        assertEquals(zdt, DateUtils.parseFromApi(iso));
    }

    @Test
    void instant_bridge() {
        LocalDateTime ldt = LocalDateTime.of(2026, 4, 18, 12, 0, 0);
        Instant instant = DateUtils.toInstant(ldt, SHANGHAI);
        assertEquals(ldt, DateUtils.fromInstant(instant, SHANGHAI));
    }

    @Test
    void zoned_to_local_preserves_wall_clock() {
        ZonedDateTime zdt = ZonedDateTime.parse("2026-04-18T10:00:00+08:00[Asia/Shanghai]");
        assertEquals(LocalDateTime.of(2026, 4, 18, 10, 0, 0), DateUtils.toLocalDateTime(zdt));
    }
}
