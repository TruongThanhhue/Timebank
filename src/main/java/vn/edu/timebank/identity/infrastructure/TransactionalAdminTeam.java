package vn.edu.timebank.identity.infrastructure;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.identity.application.port.out.AdminTeamRepository;
import vn.edu.timebank.identity.application.port.out.MemberRepository;
import vn.edu.timebank.identity.application.port.out.ProfileRepository;
import vn.edu.timebank.identity.application.service.AdminTeamService;

@Service
@Transactional(transactionManager = "businessTx")
public class TransactionalAdminTeam extends AdminTeamService {
    public TransactionalAdminTeam(MemberRepository accounts, ProfileRepository profiles, AdminTeamRepository team, Clock clock) {
        super(accounts, profiles, team, clock);
    }

    @Override public void edit(UUID actor, UUID id, String name, String bio) { super.edit(actor,id,name,bio); }
    @Override public void remove(UUID actor, UUID id) { super.remove(actor,id); }
    @Override public void send(UUID actor, UUID peer, String text) { super.send(actor,peer,text); }
}
