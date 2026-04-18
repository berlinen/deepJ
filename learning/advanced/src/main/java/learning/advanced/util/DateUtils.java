package learning.advanced.util;

import java.time.Instant;
// 数据库时间格式为 DATETIME，不含时区信息，语义为“业务本地时间”或按库约定
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Objects;

/**
 * 时间转换工具（阶段二 · 模块五），配合 RBAC 等系统的常见约定：
 *
 * <ul>
 *   <li><strong>持久化</strong>：数据库 {@code DATETIME} ↔ Java {@link LocalDateTime}（不含时区信息，语义为“业务本地时间”或按库约定）。</li>
 *   <li><strong>前端展示</strong>：格式化为 {@code yyyy-MM-dd HH:mm:ss}。</li>
 *   <li><strong>API 传输</strong>：ISO-8601（{@link ZonedDateTime}，含偏移/时区）。</li>
 * </ul>
 */
public final class DateUtils {

    /** 前端/日志常用展示格式（线程安全）。 */
    public static final DateTimeFormatter DISPLAY_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    /** API 传输：带时区的 ISO-8601（如 {@code 2026-04-18T12:30:00+08:00[Asia/Shanghai]}）。 */
    public static final DateTimeFormatter API_ZONED_FORMATTER = DateTimeFormatter.ISO_ZONED_DATE_TIME;

    private DateUtils() {
        throw new AssertionError("No instances.");
    }

    /**
     * 将 {@link LocalDateTime} 格式化为展示字符串。
     *
     * @param ldt 本地日期时间（非空）
     * @return {@code yyyy-MM-dd HH:mm:ss}
     */
    public static String formatForDisplay(LocalDateTime ldt) {
        Objects.requireNonNull(ldt, "ldt must not be null");
        return DISPLAY_FORMATTER.format(ldt);
    }

    /**
     * 解析展示格式字符串为 {@link LocalDateTime}。
     *
     * @param text 文本（非空）
     * @return 本地日期时间
     */
    public static LocalDateTime parseFromDisplay(String text) {
        Objects.requireNonNull(text, "text must not be null");
        return LocalDateTime.parse(text, DISPLAY_FORMATTER);
    }

    /**
     * 将“库里的本地时间”附着到指定时区，得到 API 用的 {@link ZonedDateTime}。
     *
     * @param ldt 本地日期时间（非空）
     * @param zoneId 时区（非空）
     * @return 带时区的日期时间
     */
    public static ZonedDateTime toApiZoned(LocalDateTime ldt, ZoneId zoneId) {
        Objects.requireNonNull(ldt, "ldt must not be null");
        Objects.requireNonNull(zoneId, "zoneId must not be null");
        return ldt.atZone(zoneId);
    }

    /**
     * 将 API 的 {@link ZonedDateTime} 转为“业务本地时间”（丢弃偏移信息，保留墙钟时间）。
     *
     * @param zdt 带时区时间（非空）
     * @return {@link LocalDateTime}
     */
    public static LocalDateTime toLocalDateTime(ZonedDateTime zdt) {
        Objects.requireNonNull(zdt, "zdt must not be null");
        return zdt.toLocalDateTime();
    }

    /**
     * 将 {@link ZonedDateTime} 格式化为 ISO-8601 字符串（用于 JSON 等）。
     *
     * @param zdt 带时区时间（非空）
     * @return ISO-8601 文本
     */
    public static String formatForApi(ZonedDateTime zdt) {
        Objects.requireNonNull(zdt, "zdt must not be null");
        return API_ZONED_FORMATTER.format(zdt);
    }

    /**
     * 解析 ISO-8601 API 字符串为 {@link ZonedDateTime}。
     *
     * @param text ISO-8601 文本（非空）
     * @return 带时区时间
     */
    public static ZonedDateTime parseFromApi(String text) {
        Objects.requireNonNull(text, "text must not be null");
        return ZonedDateTime.parse(text, API_ZONED_FORMATTER);
    }

    /**
     * {@link LocalDateTime} + 时区 → {@link Instant}（绝对时间戳）。
     *
     * @param ldt 本地日期时间（非空）
     * @param zoneId 时区（非空）
     * @return 时间戳
     */
    public static Instant toInstant(LocalDateTime ldt, ZoneId zoneId) {
        return toApiZoned(ldt, zoneId).toInstant();
    }

    /**
     * {@link Instant} → 指定时区的 {@link LocalDateTime}。
     *
     * @param instant 时间戳（非空）
     * @param zoneId 时区（非空）
     * @return 本地日期时间
     */
    public static LocalDateTime fromInstant(Instant instant, ZoneId zoneId) {
        Objects.requireNonNull(instant, "instant must not be null");
        Objects.requireNonNull(zoneId, "zoneId must not be null");
        return LocalDateTime.ofInstant(instant, zoneId);
    }
}
