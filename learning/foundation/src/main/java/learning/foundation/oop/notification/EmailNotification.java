package learning.foundation.oop.notification;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 邮件通知通道（练习实现）。
 *
 * <p>说明：此处不对接真实 SMTP，仅记录“已发送事件”用于单元测试。</p>
 */
public final class EmailNotification extends AbstractNotification {
    private final List<String> sent = new ArrayList<>();

    /**
     * @param enabled 是否启用
     */
    public EmailNotification(boolean enabled) {
        super(enabled);
    }

    @Override
    protected void doSend(String target, String content) {
        sent.add("to=" + target + ";content=" + content);
    }

    @Override
    protected String channelName() {
        return "email";
    }

    /**
     * @return 已发送记录（只读视图）
     */
    public List<String> sentEvents() {
        return Collections.unmodifiableList(sent);
    }
}

