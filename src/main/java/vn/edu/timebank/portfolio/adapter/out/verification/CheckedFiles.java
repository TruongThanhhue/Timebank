package vn.edu.timebank.portfolio.adapter.out.verification;

import org.springframework.stereotype.Component;
import vn.edu.timebank.portfolio.application.port.out.FileCheck;
import vn.edu.timebank.verification.application.port.in.CredentialUseCase;

/** Dùng lại phần quét virus và đọc tệp của chứng chỉ (F11). */
@Component
public class CheckedFiles implements FileCheck {
    private final CredentialUseCase credentials;

    public CheckedFiles(CredentialUseCase credentials) { this.credentials = credentials; }

    @Override public byte[] firstPage(String type, byte[] bytes) {
        return credentials.previewUpload(new CredentialUseCase.Upload(null, null, false, type, bytes));
    }
}
