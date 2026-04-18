package learning.advanced.io;

/**
 * CSV 导入行对应的用户视图（练习用，非持久化实体）。
 *
 * @param id 用户 ID
 * @param username 登录名
 * @param displayName 展示名
 */
public record CsvUser(long id, String username, String displayName) {}
