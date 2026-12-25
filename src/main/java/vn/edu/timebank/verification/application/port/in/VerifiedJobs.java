package vn.edu.timebank.verification.application.port.in;

import java.util.UUID;

/** Internal gate for F12/F13. Call only with identities established by the caller. */
public interface VerifiedJobs {
    void apply(UUID worker, UUID job);
    UUID hold(UUID request, UUID employer, UUID job, UUID worker, String seenTerms);
}
