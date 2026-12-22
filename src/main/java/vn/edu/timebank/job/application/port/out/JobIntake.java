package vn.edu.timebank.job.application.port.out;

import java.util.UUID;
public interface JobIntake {
    /** Recheck revision, capacity and quota in the same transaction as the V1/F11 application. */
    UUID submit(UUID worker, UUID job, int revision, String message, boolean specialist);
}
