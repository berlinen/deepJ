package learning.database.mysql.transaction;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/**
 * MVCC 与事务实验入口（TARGET 模块二 · 任务 1）。
 *
 * <p>脚本路径：{@code classpath:/learning/database/mysql/transaction/mvcc_lab.sql}，
 * 请在两个 MySQL session 中按注释时间线手动执行，并对照 ReadView / 当前读差异。</p>
 */
public final class MvccDemo {

    private MvccDemo() {
        throw new AssertionError("No instances.");
    }

    /**
     * 读取内置 {@code mvcc_lab.sql} 文本，便于复制到客户端执行。
     *
     * @return SQL 文本
     * @throws IOException 资源缺失或读取失败
     */
    public static String loadMvccLabScript() throws IOException {
        String resource = "/learning/database/mysql/transaction/mvcc_lab.sql";
        try (InputStream in = MvccDemo.class.getResourceAsStream(resource)) {
            if (in == null) {
                throw new IOException("Missing resource: " + resource);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
