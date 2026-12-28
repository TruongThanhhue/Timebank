package vn.edu.timebank.identity.infrastructure;

import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.identity.application.port.in.AccessPolicy;
import vn.edu.timebank.identity.application.port.in.AccessQuery;
import vn.edu.timebank.identity.application.port.in.AdminAccountUseCase;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.service.AccessService;
import vn.edu.timebank.identity.application.service.AdminAccountService;

/** Chỉ đọc: một truy vấn theo khóa chính cho mỗi lần kiểm tra. */
@Service
@Transactional(transactionManager = "businessTx", readOnly = true)
public class TransactionalAccess implements AccessQuery, AccessPolicy, AdminAccountUseCase {

    private final AccessService access;
    private final AdminAccountService admin;

    public TransactionalAccess(MemberRepository members) {
        this.access = new AccessService(members);
        this.admin = new AdminAccountService(members);
    }

    @Override public CurrentUser currentUser(UUID memberId) { return access.currentUser(memberId); }
    @Override public boolean canViewOriginal(UUID actorId, UUID ownerId) { return access.canViewOriginal(actorId, ownerId); }
    @Override public boolean canApprove(UUID actorId, UUID ownerId) { return access.canApprove(actorId, ownerId); }
    @Override public boolean canEditProfile(UUID actorId, UUID targetId) { return access.canEditProfile(actorId, targetId); }
    @Override public List<AccountSummary> list(UUID actorId, int page, int size) { return admin.list(actorId, page, size); }

    @Override @Transactional(transactionManager = "businessTx")
    public void unlock(UUID actorId, UUID memberId) { admin.unlock(actorId, memberId); }
}
