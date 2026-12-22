package vn.edu.timebank.verification.adapter.out.files;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.out.FileProtection;
import vn.edu.timebank.verification.domain.Document.SealedFile;

@Component
public final class AesFileProtection implements FileProtection {
    private final SecretKeySpec key;
    private final SecureRandom random = new SecureRandom();

    public AesFileProtection(@Value("${timebank.credentials.key}") String encodedKey) {
        if (encodedKey.isBlank()) {
            key = null; // Các module khác vẫn có thể khởi động độc lập.
            return;
        }
        byte[] bytes = Base64.getDecoder().decode(encodedKey);
        if (bytes.length != 32) throw new IllegalStateException("CREDENTIAL_KEY_BASE64 cần đúng 32 byte sau giải mã.");
        key = new SecretKeySpec(bytes, "AES");
    }

    private Cipher cipher(int mode, UUID id, UUID owner, String type, byte[] nonce) throws GeneralSecurityException {
        if (key == null) throw unavailable();
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(mode, key, new GCMParameterSpec(128, nonce));
        cipher.updateAAD(("TimeBank/credential/1/" + id + "/" + owner + "/" + type).getBytes(StandardCharsets.UTF_8));
        return cipher;
    }

    @Override public SealedFile seal(UUID id, UUID owner, String type, byte[] content) {
        byte[] nonce = new byte[12];
        random.nextBytes(nonce);
        try {
            byte[] encrypted = cipher(Cipher.ENCRYPT_MODE, id, owner, type, nonce).doFinal(content);
            return new SealedFile(nonce, encrypted, MessageDigest.getInstance("SHA-256").digest(content));
        } catch (GeneralSecurityException e) {
            throw unavailable();
        }
    }

    @Override public byte[] open(UUID id, UUID owner, String type, SealedFile file) {
        try {
            byte[] data = cipher(Cipher.DECRYPT_MODE, id, owner, type, file.nonce()).doFinal(file.ciphertext());
            if (!MessageDigest.isEqual(file.digest(), MessageDigest.getInstance("SHA-256").digest(data))) {
                throw unavailable();
            }
            return data;
        } catch (GeneralSecurityException e) {
            throw unavailable();
        }
    }

    private static DomainException unavailable() {
        return DomainException.unavailable("DOCUMENT_UNAVAILABLE", "Không thể xử lý bản gốc. Vui lòng liên hệ quản trị viên.");
    }
}
