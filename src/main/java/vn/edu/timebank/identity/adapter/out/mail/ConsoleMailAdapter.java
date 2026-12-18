package vn.edu.timebank.identity.adapter.out.mail;

import vn.edu.timebank.identity.application.port.out.MailPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** CHỈ DÙNG KHI PHÁT TRIỂN: in liên kết đặt lại ra log thay vì gửi email. Không dùng ở production. */
@Component
@ConditionalOnProperty(name = "timebank.mail.mode", havingValue = "console", matchIfMissing = true)
public class ConsoleMailAdapter implements MailPort {

    private static final Logger LOG = LoggerFactory.getLogger(ConsoleMailAdapter.class);
    private final String baseUrl;

    public ConsoleMailAdapter(@Value("${timebank.app.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    @Override
    public void sendPasswordReset(String email, String rawToken) {
        LOG.warn("[DEV MAIL] Đặt lại mật khẩu cho {}: {}/reset-password?token={}", email, baseUrl, rawToken);
    }
}
