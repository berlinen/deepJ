package learning.foundation.oop.notification;

/**
 * 通知通道（面向接口编程练习）。
 *
 * <p>约定：</p>
 * <ul>
 *   <li>通道负责把消息发送到目标（邮箱/手机号等）。</li>
 *   <li>是否启用由实现类决定（例如灰度、配置开关）。</li>
 * </ul>
 */
public interface NotificationChannel {

    /**
     * 发送通知。
     *
     * @param target 目标地址（例如邮箱/手机号）
     * @param content 内容
     */
    void send(String target, String content);

    /**
     * @return 通道是否启用
     */
    boolean isEnabled();
}

