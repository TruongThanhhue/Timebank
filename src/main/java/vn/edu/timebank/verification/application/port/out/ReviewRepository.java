package vn.edu.timebank.verification.application.port.out;

import java.util.UUID;
import vn.edu.timebank.verification.domain.Document.SealedFile;
import vn.edu.timebank.verification.domain.Review;

public interface ReviewRepository {
    void lock(UUID document);
    Review latest(UUID document);
    void create(UUID document, UUID version, int revision);
    void storePage(UUID version, int number, SealedFile file);
    SealedFile readPage(UUID version, int number);
    void seen(UUID version, int page, UUID actor, boolean original);
    int countSeen(UUID version, UUID actor, boolean original);
    void submit(UUID version);
    void decide(UUID version, UUID reviewer, Review.Decision decision);
}
