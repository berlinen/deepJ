package learning.foundation.oop.notification;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("通知通道：模板方法与契约")
class NotificationChannelTest {

    @Test
    void channel_should_report_enabled_state() {
        assertTrue(new EmailNotification(true).isEnabled());
        assertFalse(new SmsNotification(false).isEnabled());
    }

    @Test
    void enabled_channel_should_send_and_record_event() {
        EmailNotification email = new EmailNotification(true);
        email.send("a@example.com", "hello");
        assertEquals(1, email.sentEvents().size());
        assertTrue(email.sentEvents().get(0).contains("to=a@example.com"));
    }

    @Test
    void disabled_channel_should_fail_fast() {
        SmsNotification sms = new SmsNotification(false);
        IllegalStateException ex = assertThrows(IllegalStateException.class, () -> sms.send("13800000000", "hi"));
        assertTrue(ex.getMessage().contains("disabled"));
        assertTrue(sms.sentEvents().isEmpty());
    }

    @Test
    void target_and_content_should_be_validated() {
        EmailNotification email = new EmailNotification(true);

        assertThrows(NullPointerException.class, () -> email.send(null, "hi"));
        assertThrows(IllegalArgumentException.class, () -> email.send("   ", "hi"));

        assertThrows(NullPointerException.class, () -> email.send("a@example.com", null));
        assertThrows(IllegalArgumentException.class, () -> email.send("a@example.com", "  "));
    }

    @Test
    void sent_events_should_be_exposed_as_read_only_snapshot() {
        EmailNotification email = new EmailNotification(true);
        email.send("a@example.com", "first");

        List<String> snapshot = email.sentEvents();
        email.send("b@example.com", "second");

        assertEquals(1, snapshot.size());
        assertEquals(2, email.sentEvents().size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.add("x"));
    }
}
