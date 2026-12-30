package vn.edu.timebank.identity.application.port.out;

public interface SecureTokens {
    /** Sinh token ngẫu nhiên không đoán được. */
    String newToken();
    /** Băm token để lưu database. */
    String hash(String token);

    String newOtp();
    String otpProof(String payload);
    boolean matchesOtp(String payload, String proof);
}
