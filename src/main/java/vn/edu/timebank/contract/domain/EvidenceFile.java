package vn.edu.timebank.contract.domain;

import java.util.Arrays;
import vn.edu.timebank.shared.domain.DomainException;

/** Tệp bằng chứng nghiệm thu việc trực tuyến (1 byte .. 1 MB, khớp ràng buộc tb.evidence_file). */
public final class EvidenceFile {
    public static final int MAX_BYTES = 1_048_576;
    private final byte[] bytes;

    private EvidenceFile(byte[] bytes) {
        if (bytes == null || bytes.length == 0) {
            throw DomainException.invalid("EMPTY_FILE", "Tệp kết quả không được để trống.");
        }
        if (bytes.length > MAX_BYTES) {
            throw DomainException.invalid("FILE_TOO_LARGE", "Tệp kết quả tối đa 1 MB.");
        }
        this.bytes = Arrays.copyOf(bytes, bytes.length);
    }

    public static EvidenceFile of(byte[] raw) {
        return new EvidenceFile(raw);
    }

    public byte[] bytes() {
        return Arrays.copyOf(bytes, bytes.length);
    }

    public int size() {
        return bytes.length;
    }
}
