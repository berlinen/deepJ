package learning.database.mysql.transaction;

import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class OptimisticStockUpdaterTest {

    private JdbcDataSource dataSource;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = new JdbcDataSource();
        dataSource.setUrl("jdbc:h2:mem:stock_" + System.nanoTime() + ";DB_CLOSE_DELAY=-1");
        try (Connection connection = dataSource.getConnection();
                Statement st = connection.createStatement()) {
            st.execute(
                    """
                    CREATE TABLE product (
                      id BIGINT PRIMARY KEY,
                      stock INT NOT NULL,
                      version BIGINT NOT NULL
                    )
                    """);
            st.execute("INSERT INTO product (id, stock, version) VALUES (1, 10, 0)");
        }
    }

    @Test
    void decrease_with_retry() throws Exception {
        OptimisticStockUpdater.decreaseWithRetry(dataSource, 1L, 3, 5);
        try (Connection connection = dataSource.getConnection();
                var ps = connection.prepareStatement("SELECT stock, version FROM product WHERE id=1")) {
            var rs = ps.executeQuery();
            rs.next();
            assertEquals(7, rs.getInt(1));
            assertEquals(1, rs.getLong(2));
        }
    }

    @Test
    void fails_when_insufficient_stock() throws Exception {
        try (Connection connection = dataSource.getConnection();
                Statement st = connection.createStatement()) {
            st.execute("UPDATE product SET stock=0 WHERE id=1");
        }
        assertThrows(SQLException.class, () -> OptimisticStockUpdater.decreaseWithRetry(dataSource, 1L, 1, 3));
    }
}
