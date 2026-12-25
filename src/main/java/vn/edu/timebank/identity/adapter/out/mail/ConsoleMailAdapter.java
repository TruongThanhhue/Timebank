package vn.edu.timebank.identity.adapter.out.mail;

import vn.edu.timebank.identity.application.port.out.MailPort;
import vn.edu.timebank.identity.application.port.out.VerificationMailPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** CHỈ DÙNG KHI PHÁT TRIỂN: in liên kết đặt lại ra log thay vì gửi email. Không dùng ở production. */
@Component
@ConditionalOnProperty(name = "timebank.mail.mode", havingValue = "console")
public class ConsoleMailAdapter implements MailPort, VerificationMailPort {

    private static final Logger LOG = LoggerFactory.getLogger(ConsoleMailAdapter.class);
    private final String baseUrl;

    public ConsoleMailAdapter(@Value("${timebank.app.base-url}") String baseUrl) {
        this.baseUrl = baseUrl;
    }

    @Override
    public void sendPasswordReset(String email, String rawToken) {
        LOG.warn("[DEV MAIL] Đặt lại mật khẩu cho {}: {}/index.html#reset={}", email, baseUrl, rawToken);
    }

    @Override
    public void sendVerification(String email, String rawToken) {
        LOG.warn("[DEV MAIL] Xác minh email cho {}: {}/index.html#verify={}", email, baseUrl, rawToken);
    }
}
