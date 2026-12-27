package vn.edu.timebank.dispute.adapter.out.jdbc;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.timebank.shared.domain.DomainException;

@Component
final class ReportFiles {
    private final SecureRandom random=new SecureRandom();
    private final SecretKeySpec key;
    ReportFiles(@Value("${timebank.credentials.key}") String encoded) {
        key=encoded.isBlank()?null:new SecretKeySpec(Base64.getDecoder().decode(encoded),"AES");
    }
    byte[] nonce() {
        var result=new byte[12];
        random.nextBytes(result);
        return result;
    }
    byte[] process(int mode, UUID report, int revision, byte[] nonce, byte[] content) {
        try {
            if (key==null) throw new GeneralSecurityException();
            Cipher cipher=Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode,key,new GCMParameterSpec(128,nonce));
            cipher.updateAAD(("TimeBank/report/1/"+report+"/"+revision).getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(content);
        } catch (GeneralSecurityException ex) {
            throw DomainException.unavailable("IMAGE_UNAVAILABLE","Không thể xử lý ảnh minh chứng.");
        }
    }
}
