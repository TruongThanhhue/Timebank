package vn.edu.timebank.portfolio.application.service;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import vn.edu.timebank.portfolio.application.port.in.PortfolioUseCase;
import vn.edu.timebank.portfolio.application.port.out.FileCheck;
import vn.edu.timebank.portfolio.application.port.out.PortfolioStore;
import static vn.edu.timebank.shared.domain.DomainException.*;

/** Mỗi hàm chỉ có một lệnh SQL nên không cần mở giao dịch, đọc tệp lâu cũng không giữ kết nối database. */
public final class PortfolioService implements PortfolioUseCase {
    private static final int MAX = 3 * 1024 * 1024;
    private final PortfolioStore store;
    private final FileCheck files;

    public PortfolioService(PortfolioStore store, FileCheck files) { this.store = store; this.files = files; }

    @Override public void upload(UUID me, String kind, byte[] bytes) {
        boolean cv = known(kind).equals("cv");
        byte[] image = files.firstPage(cv ? "application/pdf" : type(bytes), bytes);
        byte[] kept = cv ? bytes : image; // ảnh lưu bản vẽ lại, không còn vị trí chụp và dữ liệu lạ trong tệp gốc
        if (kept.length > MAX) throw invalid("FILE_TOO_LARGE", "Tệp quá nặng, tối đa 3 MB.");
        store.save(me, kind, kept);
    }
    @Override public void remove(UUID me, String kind) { store.delete(me, known(kind)); }

    @Override public byte[] file(UUID viewer, UUID member, String kind) {
        if (known(kind).equals("cv") && !viewer.equals(member))
            throw notFound("CV_PRIVATE", "CV chỉ gửi cho đối tác trong tin nhắn.");
        return store.find(member, kind);
    }
    @Override public List<Map<String, Object>> work(UUID member, boolean done, int page) {
        if (page < 0 || page > 1000) throw invalid("INVALID_PAGE", "Trang không hợp lệ.");
        return store.work(member, done, page * 20);
    }

    private static String known(String kind) {
        if (!List.of("avatar", "cover", "cv").contains(kind)) throw notFound("UNKNOWN_FILE", "Không có loại tệp này.");
        return kind;
    }
    /** Nhìn byte đầu, không tin kiểu tệp mà trình duyệt khai báo. */
    private static String type(byte[] bytes) {
        return bytes.length > 0 && bytes[0] == (byte) 0x89 ? "image/png" : "image/jpeg";
    }
}
