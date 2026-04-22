package learning.database.mysql.transaction;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * 乐观锁扣减库存（TARGET 模块二 · 任务 3）。
 *
 * <p>单条 SQL 保证原子性；返回影响行数为 0 表示版本冲突或库存不足，由调用方重试。</p>
 */
public final class OptimisticStockUpdater {

    private OptimisticStockUpdater() {
        throw new AssertionError("No instances.");
    }

    /**
     * 条件更新：库存充足且版本匹配时扣减。
     * 用乐观锁（version 版本号）实现库存扣减，保证并发下不超卖、不重复扣减。
     *
     * @param connection JDBC 连接（建议自动提交或外层事务）
     * @param productId 商品主键
     * @param quantity 扣减数量（正数）
     * @param expectedVersion 期望版本号
     * @return 受影响行数（0 或 1）
     */
    public static int tryDecreaseStock(
            Connection connection, long productId, int quantity, long expectedVersion) throws SQLException {
        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }
        String sql =
                """
                UPDATE product
                SET stock = stock - ?,
                    version = version + 1
                WHERE id = ?
                  AND version = ?
                  AND stock >= ?
                """;
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, quantity);
            ps.setLong(2, productId);
            ps.setLong(3, expectedVersion);
            ps.setInt(4, quantity);
            return ps.executeUpdate();
        }
    }

    /**
     * 查询当前版本与库存（不加锁，仅用于演示重试；生产可配合 SELECT ... FOR UPDATE 或单条 CAS SQL）。
     * 查询当前版本号（无锁）
     * 乐观锁必须先查版本，再带去更新
     */
    public static long readVersion(Connection connection, long productId) throws SQLException {
        String sql = "SELECT version FROM product WHERE id = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, productId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new IllegalStateException("product not found: " + productId);
                }
                return rs.getLong(1);
            }
        }
    }

    /**
     * 简单重试：读版本 → 尝试更新，失败则有限次重试。
     * 失败最多重试 N 次
     * 每次都：查版本 → 尝试更新
     * 重试完都失败 → 抛异常
     *
     * @param dataSource 数据源
     * @param productId 商品 id
     * @param quantity 扣减数量
     * @param maxAttempts 最大尝试次数（含首次）
     */
    public static void decreaseWithRetry(DataSource dataSource, long productId, int quantity, int maxAttempts)
            throws SQLException {
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1");
        }
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try (Connection connection = dataSource.getConnection()) {
                connection.setAutoCommit(true);
                long version = readVersion(connection, productId);
                int updated = tryDecreaseStock(connection, productId, quantity, version);
                if (updated == 1) {
                    return;
                }
            }
        }
        throw new SQLException("Optimistic update failed after " + maxAttempts + " attempts");
    }

    /**
     * 悲观锁扣减库存：
     * 1. 开启事务
     * 2. SELECT ... FOR UPDATE 加行锁
     * 3. 判断库存并更新
     * 4. 提交/回滚
     */
    public static void decreaseStock(
        DataSource dataSource, long productId, int quantity) throws SQLException {

        if (quantity <= 0) {
            throw new IllegalArgumentException("quantity must be positive");
        }

        Connection conn = null;
        try {
            conn = dataSource.getConnection();
            // 关闭自动提交，开启事务
            conn.setAutoCommit(false);

            // 1. 加锁查询：锁住该行直到事务结束
            String selectSql = """
                    SELECT stock FROM product
                    WHERE id = ?
                    FOR UPDATE
                    """;

            int currentStock;
            try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
                ps.setLong(1, productId);
                ResultSet rs = ps.executeQuery();
                if (!rs.next()) {
                    throw new IllegalStateException("商品不存在：" + productId);
                }
                currentStock = rs.getInt("stock");
            }

            // 2. 判断库存
            if (currentStock < quantity) {
                conn.rollback();
                throw new IllegalStateException("库存不足，当前库存：" + currentStock);
            }

            // 3. 扣减库存
            String updateSql = """
                    UPDATE product
                    SET stock = stock - ?
                    WHERE id = ?
                    """;

            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setInt(1, quantity);
                ps.setLong(2, productId);
                ps.executeUpdate();
            }

            // 4. 提交事务，释放锁
            conn.commit();
        } catch (SQLException e) {
            if (conn != null) conn.rollback();
            throw e;
        } finally {
            if (conn != null) conn.close();
        }
    }
}
