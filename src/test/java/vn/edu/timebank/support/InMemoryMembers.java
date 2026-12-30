package vn.edu.timebank.support;

import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.ResetTokenRepository;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.PasswordResetToken;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;

/** Lưu BẢN SAO như database thật, để test bắt được lỗi quên gọi update(). */
public final class InMemoryMembers implements MemberRepository, ResetTokenRepository {
    private final Map<UUID, Member> members = new HashMap<>();
    private final Map<UUID, PasswordResetToken> tokens = new HashMap<>();

    private static Member copy(Member m) {
        return Member.restore(m.id(), m.email(), m.passwordHash(), m.isActive(),
                m.createdAt(), m.role());
    }
    private static PasswordResetToken copy(PasswordResetToken t) {
        return PasswordResetToken.restore(t.kind(), t.id(), t.memberId(), t.tokenHash(), t.expiresAt(), t.usedAt(), t.createdAt());
    }

    @Override public Optional<Member> findById(UUID id) { return Optional.ofNullable(members.get(id)).map(InMemoryMembers::copy); }
    @Override public Optional<Member> findByEmail(String e) {
        return members.values().stream().filter(m -> m.email().equals(e)).findFirst().map(InMemoryMembers::copy);
    }
    @Override public Optional<Member> lockByEmail(String e) { return findByEmail(e); }
    @Override public Optional<Member> lockById(UUID id) { return findById(id); }
    @Override public void insert(Member m) {
        if (findByEmail(m.email()).isPresent()) throw DomainException.conflict("EMAIL_TAKEN", "dup");
        members.put(m.id(), copy(m));
    }
    @Override public boolean insertAdmin(UUID actorId, UUID id, String email, String hash) {
        if (findById(actorId).filter(m -> m.isActive() && m.role() == vn.edu.timebank.identity.domain.Role.ADMIN).isEmpty()) {
            return false;
        }
        insert(Member.restore(id, email, hash, true, Instant.now(), vn.edu.timebank.identity.domain.Role.ADMIN));
        return true;
    }
    @Override public void update(Member m) { members.put(m.id(), copy(m)); }
    private final java.util.Set<UUID> verified = new java.util.HashSet<>(), closed = new java.util.HashSet<>();
    @Override public boolean emailVerified(UUID id) { return verified.contains(id); }
    @Override public boolean isClosed(UUID id) { return closed.contains(id); }
    @Override public void confirmEmail(UUID id) {
        verified.add(id);
        if (closed.remove(id)) setActive(id, true);
    }
    @Override public void close(UUID id) {
        closed.add(id);
        setActive(id, false);
    }
    private void setActive(UUID id, boolean active) {
        Member m = members.get(id);
        members.put(id, Member.restore(m.id(), m.email(), m.passwordHash(), active,
                m.createdAt(), m.role()));
    }
    private final Map<UUID, String> newEmails = new HashMap<>();
    private final Map<UUID, Boolean> online = new HashMap<>();
    @Override public String newEmail(UUID id) { return newEmails.get(id); }
    @Override public void saveNewEmail(UUID id, String email) { newEmails.put(id, email); }
    @Override public void changeEmail(UUID id) {
        String email = newEmails.remove(id);
        if (findByEmail(email).isPresent()) throw DomainException.conflict("EMAIL_TAKEN", "dup");
        Member m = members.get(id);
        members.put(id, Member.restore(id, email, m.passwordHash(), m.isActive(), m.createdAt(), m.role()));
        confirmEmail(id);
    }
    @Override public void presence(UUID id, boolean on) { online.put(id, on); }
    @Override public boolean unlock(UUID admin, UUID id) {
        if (members.get(id).isActive() || closed.contains(id)) return false;
        setActive(id, true);
        return true;
    }
    @Override public List<Account> findPage(int limit, int offset) {
        return members.values().stream()
                .sorted(java.util.Comparator.comparing(Member::createdAt).thenComparing(Member::id).reversed())
                .skip(offset).limit(limit).map(m -> new Account(copy(m), closed.contains(m.id()), online.getOrDefault(m.id(), false), null)).toList();
    }

    /** Giả lập ops/promote-admin.sql: vai trò chỉ đổi từ bên ngoài ứng dụng. */
    public void setRoleLikeAdminScript(UUID id, vn.edu.timebank.identity.domain.Role role) {
        Member m = members.get(id);
        members.put(id, Member.restore(m.id(), m.email(), m.passwordHash(), m.isActive(),
                m.createdAt(), role));
    }

    @Override public void insert(PasswordResetToken t) { tokens.put(t.id(), copy(t)); }
    @Override public Optional<PasswordResetToken> lockActive(UUID memberId, PasswordResetToken.Kind kind) {
        return tokens.values().stream().filter(t -> t.memberId().equals(memberId) && t.kind()==kind && t.usedAt()==null)
                .max(java.util.Comparator.comparing(PasswordResetToken::createdAt)).map(InMemoryMembers::copy);
    }
    @Override public Optional<UUID> findOwner(String h) {
        return lockByHash(h).map(PasswordResetToken::memberId);
    }
    @Override public Optional<PasswordResetToken> lockByHash(String h) {
        return tokens.values().stream().filter(t -> t.tokenHash().equals(h)).findFirst().map(InMemoryMembers::copy);
    }
    @Override public void update(PasswordResetToken t) { tokens.put(t.id(), copy(t)); }
    @Override public void invalidateAllFor(UUID memberId, Instant now) {
        for (var kind : PasswordResetToken.Kind.values()) invalidate(memberId, kind, now);
    }
    @Override public void invalidate(UUID memberId, PasswordResetToken.Kind kind, Instant now) {
        for (PasswordResetToken t : new ArrayList<>(tokens.values())) {
            if (t.memberId().equals(memberId) && t.kind() == kind && t.usedAt() == null) {
                tokens.put(t.id(), PasswordResetToken.restore(t.kind(), t.id(), t.memberId(), t.tokenHash(),
                        t.expiresAt(), now, t.createdAt()));
            }
        }
    }
    @Override public Optional<Instant> lastIssuedAt(UUID memberId, PasswordResetToken.Kind kind) {
        return tokens.values().stream().filter(t -> t.memberId().equals(memberId) && t.kind() == kind)
                .map(PasswordResetToken::createdAt).max(Instant::compareTo);
    }

    public int tokenCount() { return tokens.size(); }
    public List<PasswordResetToken> tokensOf(UUID memberId) {
        return tokens.values().stream().filter(t -> t.memberId().equals(memberId)).toList();
    }
}
