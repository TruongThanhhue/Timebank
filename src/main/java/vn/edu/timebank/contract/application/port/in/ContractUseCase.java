package vn.edu.timebank.contract.application.port.in;

import java.util.UUID;

public interface ContractUseCase {
    UUID hold(UUID key, UUID employer, UUID job, UUID worker);
    void progress(UUID key, UUID actor, UUID contract, String action, UUID evidence);
    void finish(UUID key, UUID actor, UUID contract, String action);
}
