package vn.edu.timebank.identity.application.service;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.identity.application.port.in.MemberQuery;
import vn.edu.timebank.identity.application.port.in.ProfileUseCase;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.ProfileRepository;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.identity.domain.MemberSkill;
import vn.edu.timebank.identity.domain.Profile;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.SkillCode;

public final class ProfileService implements ProfileUseCase, MemberQuery {
    public static final int MAX_SKILLS = 30;
    private final MemberRepository members;
    private final ProfileRepository profiles;
    private final Clock clock;

    public ProfileService(MemberRepository members, ProfileRepository profiles, Clock clock) {
        this.members = members;
        this.profiles = profiles;
        this.clock = clock;
    }

    @Override
    public MyProfile me(UUID actorId) {
        return mine(profiles.find(actorId).orElseThrow(ProfileService::missing));
    }

    @Override
    public PublicProfile get(UUID memberId) {
        Profile p = profiles.find(memberId).orElseThrow(ProfileService::missing);
        return new PublicProfile(memberId, p.displayName(), p.bio(), p.preferredMode().name(), skills(memberId));
    }

    @Override
    public MyProfile update(UUID actorId, String displayName, String bio, String preferredMode) {
        Profile p = lock(actorId).update(displayName, bio, preferredMode, clock.instant());
        profiles.update(p);
        return mine(p);
    }

    @Override
    public MyProfile preferences(UUID actorId, String preferredSkill, boolean showEmployer) {
        SkillCode code = preferredSkill == null ? null : knownSkill(preferredSkill);
        Profile p = lock(actorId).preferences(code, showEmployer, clock.instant());
        profiles.update(p);
        return mine(p);
    }

    @Override
    public MyProfile declareSkill(UUID actorId, String skillCode, int level) {
        MemberSkill declared = new MemberSkill(actorId, knownSkill(skillCode), level);
        // Khóa cùng dòng hồ sơ trước khi đếm và ghi, kể cả với hai mã kỹ năng khác nhau.
        lock(actorId);
        var current = profiles.skills(actorId).stream().filter(s -> s.declared() != null).toList();
        if (current.size() >= MAX_SKILLS && current.stream()
                .noneMatch(s -> s.skill().code().equals(declared.code()))) {
            throw DomainException.conflict("TOO_MANY_SKILLS", "Mỗi hồ sơ khai báo tối đa 30 kỹ năng");
        }
        profiles.upsert(declared);
        profiles.touch(actorId, clock.instant());
        return me(actorId);
    }

    @Override
    public MyProfile removeSkill(UUID actorId, String skillCode) {
        lock(actorId);
        if (!profiles.remove(actorId, parse(skillCode))) {
            throw DomainException.notFound("SKILL_NOT_DECLARED", "Bạn chưa khai báo kỹ năng này");
        }
        profiles.touch(actorId, clock.instant());
        return me(actorId);
    }

    @Override
    public List<CatalogItem> catalog() {
        return profiles.catalog().stream()
                .map(s -> new CatalogItem(s.code().value(), s.name(), s.category())).toList();
    }

    @Override
    public boolean isActive(UUID memberId) {
        return members.findById(memberId).map(Member::isActive).orElse(false);
    }

    @Override
    public Optional<MemberSummary> summary(UUID memberId) {
        return profiles.find(memberId)
                .map(p -> new MemberSummary(p.memberId(), p.displayName(), p.preferredMode()));
    }

    private Profile lock(UUID memberId) {
        return profiles.lock(memberId).orElseThrow(ProfileService::missing);
    }

    private static DomainException missing() {
        return DomainException.notFound("PROFILE_NOT_FOUND", "Không tìm thấy hồ sơ");
    }

    private SkillCode knownSkill(String raw) {
        SkillCode code = parse(raw);
        if (!profiles.exists(code)) {
            throw DomainException.notFound("SKILL_NOT_FOUND", "Kỹ năng không có trong danh mục");
        }
        return code;
    }

    private static SkillCode parse(String raw) {
        try {
            return SkillCode.fromInput(raw);
        } catch (IllegalArgumentException e) {
            throw DomainException.invalid("INVALID_SKILL", "Mã kỹ năng không hợp lệ");
        }
    }

    private MyProfile mine(Profile p) {
        Member member = members.findById(p.memberId()).filter(Member::isActive)
                .orElseThrow(ProfileService::missing);
        return new MyProfile(p.memberId(), p.displayName(), p.bio(), p.preferredMode().name(),
                p.preferredSkill() == null ? null : p.preferredSkill().value(), p.showEmployer(),
                member.isLocked(clock.instant()) ? "TEMPORARILY_LOCKED" : "ACTIVE",
                p.updatedAt(), skills(p.memberId()), member.role().name());
    }

    private List<SkillView> skills(UUID id) {
        return profiles.skills(id).stream()
                .map(s -> new SkillView(s.skill().code().value(), s.skill().name(), s.skill().category(),
                        s.declared(), s.verified())).toList();
    }
}
