package vn.edu.timebank.verification.application.port.out;

import java.util.UUID;
import vn.edu.timebank.verification.domain.Document.SealedFile;

public interface FileProtection {
    SealedFile seal(UUID id, UUID owner, String type, byte[] content);
    byte[] open(UUID id, UUID owner, String type, SealedFile file);
}
