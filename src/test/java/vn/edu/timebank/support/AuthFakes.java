package vn.edu.timebank.support;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import vn.edu.timebank.identity.application.port.out.MailPort;
import vn.edu.timebank.identity.application.port.out.PasswordHasher;
import vn.edu.timebank.identity.application.port.out.ProfileInitializer;
import vn.edu.timebank.identity.adapter.out.security.SecureTokenAdapter;
import vn.edu.timebank.identity.application.port.out.SessionIssuer;

/** Các cổng ra đơn giản cho test xác thực. */
public final class AuthFakes {
    private AuthFakes() {}

    public static final class Hasher implements PasswordHasher {
        @Override public String encode(String raw) { return "hash:" + raw; }
        @Override public boolean matches(String raw, String hash) { return hash.equals("hash:" + raw); }
    }

    public static final class Tokens extends SecureTokenAdapter {
        private int counter = 0;
        @Override public String newToken() { return "token-" + (++counter); }
        @Override public String hash(String token) { return "sha(" + token + ")"; }
    }

    public static final class Mail implements MailPort {
        public record Sent(String email, String token) {}
        public final List<Sent> sent = new ArrayList<>();
        public boolean failing = false;
        @Override public void sendPasswordReset(String email, String rawToken) {
            if (failing) throw new IllegalStateException("smtp down");
            sent.add(new Sent(email, rawToken));
        }
    }

    public static final class Sessions implements SessionIssuer {
        @Override public IssuedSession issue(UUID memberId, Instant now) {
            return new IssuedSession("jwt-" + memberId, now.plus(Duration.ofHours(1)));
        }
    }

    public static final class Profiles implements ProfileInitializer {
        public record Created(UUID memberId, String displayName) {}
        public final List<Created> created = new ArrayList<>();
        public boolean failing = false;
        @Override public void createDefault(UUID memberId, String displayName, Instant now) {
            if (failing) throw new IllegalStateException("db down");
            created.add(new Created(memberId, displayName));
        }
    }
}
