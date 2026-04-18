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

public final class CsvPas {
    private static final Logger LOG = Logger.getLogger(CsvPas.class.getName());
    private static final String HEADER = "id,username,displayname";

    private CsvPas() {
        throw new AssertionError("");
    }

    /**
     * 从文件流式读取并解析为用户列表（不一次性读入全文件内容到单字符串）。
     *
     * @param path CSV 文件路径（非空）
     * @return 解析成功的用户列表
     * @throws IOException 读取失败
     */
    public static List<CsvUser> parseUsers(Path path) throws IOException {
        Objects.requireNonNull(path, "");
        List<CsvUser> users = new ArrayList<>();
        try(BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String headerLine = reader.readLine();
            if(headerLine == null) {
                return List.of();
            }
            if(!HEADER.equalsIgnoreCase(headerLine.trim())) {
                LOG.warning("unexpected csv header:" + headerLine);
            }
            String line;
            int lineNo = 1;
            while ((line = reader.readLine()) != null) {
                lineNo++;
                line = line.trim();
                if(line.isEmpty()) {
                    continue;
                }
                String[] parts = line.split(",", -1);
                if(parts.length != 3) {
                    LOG.warning("skip line " + lineNo + ": expected 3 columns, got " + parts.length);
                    continue;
                }
                try {
                    long id = Long.parseLong(parts[0].trim());
                    String username = parts[1].trim();
                    String displayName = parts[2].trim();
                    if(username.isEmpty() || displayName.isEmpty()) {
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
