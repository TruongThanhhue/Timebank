package vn.edu.timebank.verification.application.port.out;

import java.util.List;

public interface DocumentInspector {
    /** Trả về số trang. */
    int validate(String mediaType, byte[] data);
    /** Ảnh PNG của các trang từ first đến last. */
    List<byte[]> render(String mediaType, byte[] data, int first, int last);
    default byte[] render(String mediaType, byte[] data, int page) { return render(mediaType, data, page, page).getFirst(); }
}
