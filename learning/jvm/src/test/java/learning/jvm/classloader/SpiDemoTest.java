package learning.jvm.classloader;

import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpiDemoTest {

    @Test
    void print_loader_context() {
        assertDoesNotThrow(SpiDemo::printLoaderContext);
    }

    @Test
    void h2_connection_is_valid() throws SQLException {
        try (Connection connection =
                DriverManager.getConnection("jdbc:h2:mem:spi_demo_unit;DB_CLOSE_DELAY=-1")) {
            assertTrue(connection.isValid(1));
        }
    }

    @Test
    void print_registered_drivers() {
        assertDoesNotThrow(SpiDemo::printRegisteredDrivers);
    }
}
