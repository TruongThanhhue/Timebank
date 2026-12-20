package vn.edu.timebank.identity.infrastructure;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.identity.application.port.in.MemberQuery;
import vn.edu.timebank.identity.application.port.in.ProfileUseCase;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.ProfileRepository;
import vn.edu.timebank.identity.application.service.ProfileService;

@Service
@Transactional(transactionManager = "businessTx", readOnly = true)
public class TransactionalProfile implements ProfileUseCase, MemberQuery {
    private final ProfileService core;

    public TransactionalProfile(MemberRepository members, ProfileRepository profiles, Clock clock) {
        core = new ProfileService(members, profiles, clock);
    }

    @Override public MyProfile me(UUID id) { return core.me(id); }
    @Override public PublicProfile get(UUID id) { return core.get(id); }
    @Override public List<CatalogItem> catalog() { return core.catalog(); }
    @Override public boolean isActive(UUID id) { return core.isActive(id); }
    @Override public Optional<MemberSummary> summary(UUID id) { return core.summary(id); }

    @Override
    @Transactional("businessTx")
    public MyProfile update(UUID id, String name, String bio, String mode) {
        return core.update(id, name, bio, mode);
    }

    @Override
    @Transactional("businessTx")
    public MyProfile preferences(UUID id, String skill, boolean showEmployer) {
        return core.preferences(id, skill, showEmployer);
    }

    @Override
    @Transactional("businessTx")
    public MyProfile declareSkill(UUID id, String code, int level) {
        return core.declareSkill(id, code, level);
    }

    @Override
    @Transactional("businessTx")
    public MyProfile removeSkill(UUID id, String code) {
        return core.removeSkill(id, code);
    }
}
