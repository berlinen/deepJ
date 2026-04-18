package learning.advanced.io;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * 流式解析用户 CSV（阶段二 · 模块四）。
 *
 * <p>约定：</p>
 * <ul>
 *   <li>首行为表头：{@code id,username,displayName}</li>
 *   <li>字段使用英文逗号分隔；本练习<strong>不支持</strong>字段内带引号包裹的逗号。</li>
 *   <li>非法行跳过，并通过 {@link Logger} 记录警告。</li>
 * </ul>
 */
public final class CsvParser {

    private static final Logger LOG = Logger.getLogger(CsvParser.class.getName());

    private static final String HEADER = "id,username,displayName";

    private CsvParser() {
        throw new AssertionError("No instances.");
    }

    /**
     * 从文件流式读取并解析为用户列表（不一次性读入全文件内容到单字符串）。
     *
     * @param path CSV 文件路径（非空）
     * @return 解析成功的用户列表
     * @throws IOException 读取失败
     */
    public static List<CsvUser> parseUsers(Path path) throws IOException {
        Objects.requireNonNull(path, "path must not be null");
        List<CsvUser> users = new ArrayList<>();
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if (headerLine == null) {
                return List.of();
            }
            if (!HEADER.equalsIgnoreCase(headerLine.trim())) {
                LOG.warning("unexpected csv header: " + headerLine);
            }
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if (line.isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",", -1);
                if (parts.length != 3) {
                    LOG.warning("skip line " + lineNo + ": expected 3 columns, got " + parts.length);
                    continue;
                }
                try {
                    long id = Long.parseLong(parts[0].trim());
                    String username = parts[1].trim();
                    String displayName = parts[2].trim();
                    if (username.isEmpty() || displayName.isEmpty()) {
                        LOG.warning("skip line " + lineNo + ": empty username or displayName");
                        continue;
                    }
                    users.add(new CsvUser(id, username, displayName));
                } catch (NumberFormatException ex) {
                    LOG.warning("skip line " + lineNo + ": bad id '" + parts[0] + "'");
                }
            }
        }
        return List.copyOf(users);
    }
}
