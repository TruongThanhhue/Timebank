package vn.edu.timebank.identity.application.port.out;

public interface MailPort {
    void sendPasswordReset(String email, String rawToken);
}
