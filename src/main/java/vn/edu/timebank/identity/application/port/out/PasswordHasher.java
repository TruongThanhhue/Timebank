package vn.edu.timebank.identity.application.port.out;

public interface PasswordHasher {
    String encode(String rawPassword);
    boolean matches(String rawPassword, String hash);
}
