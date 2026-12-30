package vn.edu.timebank.identity.adapter.out.security;

import vn.edu.timebank.identity.application.port.out.SecureTokens;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import java.security.GeneralSecurityException;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

@Component
public class SecureTokenAdapter implements SecureTokens {

    private final SecureRandom random = new SecureRandom();
    private final SecretKeySpec otpKey;

    public SecureTokenAdapter() {
        byte[] secret = new byte[32];
        random.nextBytes(secret);
        otpKey = new SecretKeySpec(secret, "HmacSHA256");
    }

    @Override public String newOtp() {
        return String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
    }

    @Override public String otpProof(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(otpKey);
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException(e);
        }
    }

    @Override public boolean matchesOtp(String payload, String proof) {
        return MessageDigest.isEqual(otpProof(payload).getBytes(StandardCharsets.US_ASCII),
                proof.getBytes(StandardCharsets.US_ASCII));
    }

    @Override
    public String newToken() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    @Override
    public String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 không khả dụng", e);
        }
    }
}
