package vn.edu.timebank.community.application.port.in;

import java.util.Map;
import java.util.UUID;

public interface CommunityUseCase {
    void report(UUID actor, UUID contract, String reason);
}
