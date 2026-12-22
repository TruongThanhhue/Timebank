package vn.edu.timebank.verification.application.port.out;

import java.util.List;
import java.util.UUID;
import vn.edu.timebank.verification.domain.Document;
import vn.edu.timebank.verification.domain.Document.Action;
import vn.edu.timebank.verification.domain.Document.SealedFile;

public interface DocumentRepository {
    boolean hasSkill(String skill);
    void insert(UUID id, UUID owner, String title, String skill, int level, String mediaType,
                int bytes, int pages, SealedFile file);
    Document find(UUID id);
    List<Document> list(UUID ownerFilter, int offset, int limit);
    SealedFile file(UUID id);
    void audit(UUID actor, UUID document, Action action, boolean allowed);
}
