package vn.edu.timebank.identity.adapter.out.mail;

import vn.edu.timebank.identity.application.port.out.MailPort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

/** Gửi email thật qua SMTP. Bật bằng MAIL_MODE=smtp và cấu hình SPRING_MAIL_HOST... */
@Component
@ConditionalOnProperty(name = "timebank.mail.mode", havingValue = "smtp")
public class MailAdapter implements MailPort {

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
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(from);
        message.setTo(email);
        message.setSubject("TimeBank - Đặt lại mật khẩu");
        message.setText("Bạn vừa yêu cầu đặt lại mật khẩu TimeBank.\n\n"
                + "Mở liên kết sau trong 30 phút để đặt mật khẩu mới:\n"
                + baseUrl + "/reset-password?token=" + rawToken + "\n\n"
                + "Nếu không phải bạn yêu cầu, hãy bỏ qua email này.");
        sender.send(message);
    }
}
