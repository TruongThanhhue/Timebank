package vn.edu.timebank.verification.application.port.out;

import java.util.List;
import vn.edu.timebank.verification.domain.Review.Box;

public interface Redactor {
    record Hints(boolean ocrAvailable, List<Box> boxes) {}
    Hints suggest(byte[] png);
    byte[] mask(byte[] png, List<Box> boxes);
}
