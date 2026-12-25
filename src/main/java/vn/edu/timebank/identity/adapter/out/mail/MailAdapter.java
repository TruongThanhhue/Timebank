package vn.edu.timebank.identity.adapter.out.mail;

import vn.edu.timebank.identity.application.port.out.MailPort;
import vn.edu.timebank.identity.application.port.out.VerificationMailPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Gửi email thật qua SMTP. Bật bằng MAIL_MODE=smtp và cấu hình SPRING_MAIL_HOST... */
@Component
@ConditionalOnProperty(name = "timebank.mail.mode", havingValue = "smtp")
public class MailAdapter implements MailPort, VerificationMailPort {

    private final JavaMailSender sender;
    private final String from;
    private final String baseUrl;

    public MailAdapter(JavaMailSender sender,
                       @Value("${timebank.mail.from:no-reply@timebank.local}") String from,
                       @Value("${timebank.app.base-url}") String baseUrl) {
        this.sender = sender;
        this.from = from;
        this.baseUrl = baseUrl;
    }

    @Override
    public void sendPasswordReset(String email, String rawToken) {
        send(email, "TimeBank - Đặt lại mật khẩu", "Bạn vừa yêu cầu đặt lại mật khẩu TimeBank.\n\n"
                + "Mở liên kết sau trong 30 phút để đặt mật khẩu mới:\n"
                + baseUrl + "/index.html#reset=" + rawToken + "\n\n"
                + "Nếu không phải bạn yêu cầu, hãy bỏ qua email này.");
    }

    @Override
    public void sendVerification(String email, String rawToken) {
        send(email, "TimeBank - Xác minh email", "Mở liên kết sau trong 30 phút để xác minh email TimeBank:\n"
                + baseUrl + "/index.html#verify=" + rawToken + "\n\n"
                + "Nếu không phải bạn yêu cầu, hãy bỏ qua email này.");
    }

    private void send(String email, String subject, String text) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject(subject);
        message.setText(text);
        sender.send(message);
    }
}
