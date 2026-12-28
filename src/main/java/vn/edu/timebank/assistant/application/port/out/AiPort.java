package vn.edu.timebank.assistant.application.port.out;

import java.util.*;

/** Mô hình ngôn ngữ biết gọi công cụ (function calling). Nó chỉ chọn đường đi, câu trả lời luôn lấy từ dữ liệu TimeBank. */
public interface AiPort {
    record Call(String tool, Map<String, Object> args) {}

    /** rules là lời dặn cố định. question đi riêng, không bao giờ ghép vào rules. Trống: AI trả lời bằng chữ, không chọn công cụ nào. */
    Optional<Call> choose(String rules, String question);

    /** Chưa cài khóa, hết giờ, quá tải, trả về sai định dạng: trợ lý chạy tiếp không cần AI. */
    class Down extends RuntimeException {
        public Down(String why) { super(why, null, false, false); }
    }
}
