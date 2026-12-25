package vn.edu.timebank.identity.application.port.out;

public interface VerificationMailPort {
    void sendVerification(String email, String rawToken);
}
