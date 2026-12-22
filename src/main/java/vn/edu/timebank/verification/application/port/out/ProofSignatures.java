package vn.edu.timebank.verification.application.port.out;

import vn.edu.timebank.verification.domain.Proof.*;

public interface ProofSignatures {
    String currentKey();
    Signed sign(Entry entry);
    boolean verify(Signed event);
}
