package vn.edu.timebank.identity.application.port.out;

import java.time.Instant;
import java.util.UUID;

public interface SessionIssuer {

    record IssuedSession(String accessToken, Instant expiresAt) {}

    IssuedSession issue(UUID memberId, Instant now);
}
