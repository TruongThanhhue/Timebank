package vn.edu.timebank.dispute.application.port.out;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Bằng chứng của hợp đồng đang tranh chấp (UML 06). Chỉ đọc, chỉ dành cho ADMIN không liên quan đến vụ việc. */
public interface EvidencePort {
    /** Điều khoản đã ký quỹ, các mốc giờ, dung lượng và mã băm của tệp kết quả. */
    Map<String,Object> contract(UUID admin, UUID report);
    /** Toàn bộ chat của hợp đồng, tin cũ trước. */
    List<Map<String,Object>> messages(UUID admin, UUID report, int offset);
    byte[] file(UUID admin, UUID report);
}
