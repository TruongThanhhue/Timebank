package vn.edu.timebank.job.application.port.out;

import java.util.UUID;
public interface JobMembers {
    boolean active(UUID member);
    boolean knownSkill(String code);
}
