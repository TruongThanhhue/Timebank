package vn.edu.timebank.portfolio.application.port.out;

/** Quét và đọc thử tệp. Tệp hỏng hoặc sai loại thì ném INVALID_FILE. */
public interface FileCheck {
    /** Trang đầu của tệp, vẽ lại thành PNG nên không còn EXIF hay dữ liệu lạ. */
    byte[] firstPage(String type, byte[] bytes);
}
