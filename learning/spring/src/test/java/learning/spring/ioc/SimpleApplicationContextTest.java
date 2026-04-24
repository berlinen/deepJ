package learning.spring.ioc;

import learning.spring.ioc.bpp.LogBeanPostProcessor;
import learning.spring.ioc.cyclic.CircularA;
import learning.spring.ioc.cyclic.CircularB;
import learning.spring.ioc.core.SimpleApplicationContext;
import learning.spring.ioc.fixtures.GreetingService;
import learning.spring.ioc.fixtures.UserService;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimpleApplicationContextTest {

    @Test
    void scans_components_and_injects_autowired_fields() {
        SimpleApplicationContext ctx = new SimpleApplicationContext("learning.spring.ioc.fixtures");
        UserService userService = ctx.getBean(UserService.class);
        assertEquals("user-1", userService.getUsername(1L));
        assertEquals(userService, ctx.getBean("userService"));
    }

    @Test
    void wraps_loggable_beans_with_jdk_proxy_and_logs_calls() {
        SimpleApplicationContext ctx = new SimpleApplicationContext("learning.spring.ioc.fixtures");
        ctx.addPostProcessor(new LogBeanPostProcessor());

        GreetingService greetingService = ctx.getBean(GreetingService.class);

        PrintStream old = System.out;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buf, true, StandardCharsets.UTF_8));
        try {
            assertEquals("hi bob", greetingService.greet("bob"));
        } finally {
            System.setOut(old);
        }

        String out = buf.toString(StandardCharsets.UTF_8);
        assertTrue(out.contains("method=greet"));
        assertTrue(out.contains("result=hi bob"));
    }

    @Test
    void resolves_field_circular_dependency_by_early_singleton_exposure() {
        SimpleApplicationContext ctx = new SimpleApplicationContext("learning.spring.ioc.cyclic");
        CircularA a = ctx.getBean(CircularA.class);
        CircularB b = ctx.getBean(CircularB.class);
        assertNotNull(a.getCircularB());
        assertNotNull(b.getCircularA());
        assertEquals("from B -> A", a.viaB());
        assertEquals("A", b.getCircularA().name());
    }
}

