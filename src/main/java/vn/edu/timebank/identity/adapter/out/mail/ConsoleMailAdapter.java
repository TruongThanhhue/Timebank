package vn.edu.timebank.identity.adapter.out.mail;

import vn.edu.timebank.identity.application.port.out.MailPort;
import vn.edu.timebank.identity.application.port.out.VerificationMailPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** CHỈ DÙNG KHI PHÁT TRIỂN: in mã OTP ra log thay vì gửi email. Không dùng ở production. */
@Component
@ConditionalOnProperty(name = "timebank.mail.mode", havingValue = "console")
public class ConsoleMailAdapter implements MailPort, VerificationMailPort {

    private static final Logger LOG = LoggerFactory.getLogger(ConsoleMailAdapter.class);
    @Override public void sendPasswordReset(String email, String code) {
        LOG.warn("[DEV MAIL] Đặt lại mật khẩu cho {}: {}", email, code);
    }
    @Override public void sendVerification(String email, String code) {
        LOG.warn("[DEV MAIL] Xác minh email cho {}: {}", email, code);
    }
    @Override public void sendEmailChange(String email, String code) {
        LOG.warn("[DEV MAIL] Đổi email sang {}: {}", email, code);
    }
}
