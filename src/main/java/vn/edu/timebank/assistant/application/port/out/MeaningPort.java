package vn.edu.timebank.assistant.application.port.out;

/** Đổi câu chữ thành vector: hai câu gần nghĩa thì hai vector gần nhau, dù không trùng chữ nào. */
public interface MeaningPort {
    /** Null khi chưa cấu hình hoặc máy chủ embedding không trả lời. Khi đó tìm kiếm bỏ qua nhánh ngữ nghĩa. */
    float[] vector(String text);
    String model();
}
