package learning.foundation.oop.notification;

import java.util.Objects;

/**
 * 通知通道抽象基类（模板方法模式练习）。
 *
 * <p>模板流程：校验参数 → 判断开关 → 执行具体发送。</p>
 */
public abstract class AbstractNotification implements NotificationChannel {
    private final boolean enabled;

    /**
     * @param enabled 是否启用
     */
    protected AbstractNotification(boolean enabled) {
        this.enabled = enabled;
    }

    @Override
    public final boolean isEnabled() {
        return enabled;
    }

    /**
     * {@inheritDoc}
     *
     * <p>当通道关闭时，本实现选择“快速失败”。企业里也常见“直接丢弃并记录日志”的策略，
     * 但在练习阶段我们用异常让行为显性可测。</p>
     */
    @Override
    public final void send(String target, String content) {
        validateTarget(target);
        validateContent(content);

        if (!enabled) {
            throw new IllegalStateException(channelName() + " channel is disabled");
        }

        doSend(target, content);
    }

    /**
     * 子类实现实际发送逻辑。
     *
     * @param target 目标地址
     * @param content 内容
     */
    protected abstract void doSend(String target, String content);

    /**
     * @return 通道名（用于异常与日志）
     */
    protected abstract String channelName();

    /**
     * 校验 target。
     *
     * @param target 目标地址
     */
    protected void validateTarget(String target) {
        Objects.requireNonNull(target, "target must not be null");
        if (target.isBlank()) throw new IllegalArgumentException("target must not be blank");
    }

    /**
     * 校验 content。
     *
     * @param content 通知内容
     */
    protected void validateContent(String content) {
        Objects.requireNonNull(content, "content must not be null");
        if (content.isBlank()) throw new IllegalArgumentException("content must not be blank");
    }
}

