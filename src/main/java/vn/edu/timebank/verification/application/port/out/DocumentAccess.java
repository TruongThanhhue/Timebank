package vn.edu.timebank.verification.application.port.out;

import java.util.UUID;

public interface DocumentAccess {
    boolean canRead(UUID actor, UUID owner);
    boolean isAdmin(UUID actor);
}
