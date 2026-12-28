package vn.edu.timebank.assistant.domain;

import java.util.Optional;
import java.util.regex.Pattern;

/** Danh sách trắng: trợ lý chỉ dùng được các công cụ này, và tất cả đều chỉ ĐỌC dữ liệu. AI chỉ chọn trong HELP, JOBS, NONE. */
public enum Tool {
    /** meaning đứng trước topic để AI nói ra câu hỏi hỏi gì rồi mới chọn số, chọn đúng hơn là ra số ngay. */
    HELP("Tra luật và cách dùng TimeBank. Dùng khi có một hướng dẫn trong danh sách trả lời được câu hỏi.", """
            {"type":"object","properties":{"meaning":{"type":"string","description":"Người hỏi muốn biết điều gì, tối đa 15 từ"},
             "topic":{"type":"integer","description":"Số thứ tự của hướng dẫn trả lời đúng câu hỏi nhất"}},
             "required":["meaning","topic"]}""", null),
    JOBS("Tìm việc làm đang mở. Dùng khi người hỏi muốn nhận việc, kể mình làm được gì, hoặc chỉ nêu một kỹ năng, một môn học.", null, null),
    NONE("Dùng khi câu hỏi không liên quan tới TimeBank hoặc không hướng dẫn nào trả lời được.", null, null),
    WALLET("Số liệu ví của chính người hỏi: số dư, mức được nợ, coin đang ký quỹ, tổng đã kiếm. Hỏi luật hay khái niệm thì dùng help.", null,
            "so du|vi (cua )?(toi|minh|tui|em)(?! (hoc|la|khong|can|muon|ranh|biet|thich|chua|moi|se|bi))|(con|co) (bao nhieu|may|nhieu) coin|dang no|coin .{0,20}khoa .{0,15}(bao nhieu|may)|khoa (bao nhieu|may) coin|coin cua (toi|minh|tui|em)"),
    CONTRACTS("Danh sách hợp đồng (kèo) của chính người hỏi và trạng thái. Hỏi phải làm gì khi gặp sự cố thì dùng help.", null,
            "(hop dong|keo|ky quy) (nao )?(cua )?(toi|minh|tui|em)|(toi|minh|tui|em) dang (lam|thue|co) (nhung |cac )?(viec|keo) (nao|gi)|den dau roi|nao .{0,10}cho duyet"),
    GIFTS("Quà và vé sự kiện đang đổi được bằng TimeCoin.", null,
            "qua (gi|nao)|co qua (gi|nao|khong)|kho qua|doi duoc qua|danh sach (qua|uu dai)|(voucher|uu dai|ve su kien) (gi|nao)");

    /** Hỏi cách làm hoặc luật, dù có nhắc tới ví hay hợp đồng: "coin về ví mình khi nào". */
    private static final Pattern RULE = Pattern.compile("\\b(khi nao|bao gio|lam sao|the nao de|cach|(phai|nen) lam (gi|sao)|co the)\\b");
    public final String description;
    public final String schema;                                 // tham số AI được truyền, dạng JSON Schema
    private final Pattern signs;                                // dấu hiệu nhận ra công cụ khi không có AI

    Tool(String description, String schema, String signs) {
        this.description = description;
        this.schema = schema == null ? "{\"type\":\"object\",\"properties\":{}}" : schema;
        this.signs = signs == null ? null : Pattern.compile("\\b(" + signs + ")\\b");
    }

    /** Không có AI: nhìn dấu hiệu trong câu đã sửa chính tả. Trống nghĩa là hỏi luật hoặc tìm việc. */
    public static Optional<Tool> guess(String fixed) {
        if (RULE.matcher(fixed).find()) return Optional.empty();
        for (Tool tool : values()) if (tool.signs != null && tool.signs.matcher(fixed).find()) return Optional.of(tool);
        return Optional.empty();
    }
}
