package vn.edu.timebank.identity.application.port.out;

public interface VerificationMailPort {
    void sendVerification(String email, String code);
    default void sendEmailChange(String email, String code) { sendVerification(email, code); }
}
