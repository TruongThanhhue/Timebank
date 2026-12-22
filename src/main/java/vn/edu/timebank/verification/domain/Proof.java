package vn.edu.timebank.verification.domain;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;

public final class Proof {
    private Proof() {}
    public static final String GENESIS = "0".repeat(64);
    public enum State { UNISSUED, ACTIVE, SUSPENDED, REVOKED, EXPIRED }
    public enum Action { ISSUE, SUSPEND, RESUME, REVOKE }

    public record Source(UUID version, UUID document, int revision, UUID owner, String skill, int level,
                         String original, String pages, UUID reviewer, String issuer, Instant expires) {}

    // All variable free text uses Base64 of UTF-8. The remaining fields have fixed alphabets.
    private static String encode(String value) {
        return Base64.getEncoder().encodeToString(value.getBytes(StandardCharsets.UTF_8));
    }

    public record Entry(long seq, String previous, UUID id, Source source, Action action,
                        UUID actor, String reason, long millis, String keyId) {
        public byte[] payload() {
            return String.join("|", "TimeBank/F11/v1", Long.toString(seq), previous, id.toString(),
                    source.version().toString(), source.document().toString(), Integer.toString(source.revision()),
                    source.owner().toString(), source.skill(), Integer.toString(source.level()), source.original(),
                    source.pages(), source.reviewer().toString(), encode(source.issuer()),
                    Long.toString(source.expires().getEpochSecond()), action.name(), actor.toString(),
                    encode(reason), Long.toString(millis), keyId).getBytes(StandardCharsets.UTF_8);
        }
    }

    public record Signed(Entry entry, String signature, String hash) {
        public State state(Instant now) {
            if (entry.action()==Action.REVOKE) return State.REVOKED;
            if (!now.isBefore(entry.source().expires())) return State.EXPIRED;
            return entry.action()==Action.SUSPEND ? State.SUSPENDED : State.ACTIVE;
        }
    }

    public static boolean allowed(Signed last, Action next) {
        if (last==null) return next==Action.ISSUE;
        return switch (last.entry().action()) {
            case ISSUE, RESUME -> next==Action.SUSPEND || next==Action.REVOKE;
            case SUSPEND -> next==Action.RESUME || next==Action.REVOKE;
            case REVOKE -> false;
        };
    }

    public static String reason(Action action, String value) {
        String text = value==null ? "" : value.strip();
        if (text.indexOf(0)>=0 || text.length()>300 || (action!=Action.ISSUE && text.isBlank()))
            throw DomainException.invalid("INVALID_REASON","Ghi lý do từ 1 đến 300 ký tự.");
        return text;
    }

    public static DomainException invalidLedger() {
        return DomainException.unavailable("PROOF_INTEGRITY","Không xác minh được chữ ký hoặc mốc đối chiếu.");
    }
}
