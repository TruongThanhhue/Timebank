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
    public MailAdapter(JavaMailSender sender,
                       @Value("${timebank.mail.from:no-reply@timebank.local}") String from) {
        this.sender = sender;
        this.from = from;
    }

    @Override public void sendPasswordReset(String email, String code) {
        sendCode(email, "Đặt lại mật khẩu", code);
    }

    @Override public void sendVerification(String email, String code) {
        sendCode(email, "Xác minh email", code);
    }

    @Override public void sendEmailChange(String email, String code) {
        sendCode(email, "Xác nhận đổi email", code);
    }

    private void sendCode(String email, String purpose, String code) {
        send(email, "TimeBank - " + purpose,
                purpose + " trên TimeBank\n\nMã OTP của bạn là " + code
                + "\n\nNhập 6 chữ số này trong TimeBank trên máy tính. Mã có hiệu lực 5 phút và chỉ dùng được một lần."
                + "\nKhông chia sẻ mã với bất kỳ ai. Nếu bạn không yêu cầu, hãy bỏ qua thư này.");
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
