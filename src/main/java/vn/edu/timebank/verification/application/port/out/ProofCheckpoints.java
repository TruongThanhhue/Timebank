package vn.edu.timebank.verification.application.port.out;

import java.util.List;
import vn.edu.timebank.verification.domain.Proof.Signed;

public interface ProofCheckpoints {
    void compare(List<Signed> history);
    void record(Signed event);
}
