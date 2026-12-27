package vn.edu.timebank.dispute.adapter.in.web;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** Giới hạn trước khi giải mã. Chỉ lưu điểm ảnh đã mã hóa lại, bỏ tên tệp, EXIF và dữ liệu nối đuôi. */
final class ReportImage {
    private static final int MAX = 5 * 1024 * 1024;
    private ReportImage() {}
    static byte[] read(MultipartFile file) {
        if (file.getSize()>MAX) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        try (var input=new MemoryCacheImageInputStream(file.getInputStream())) {
            var readers=ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw unsupported();
            var reader=readers.next();
            try {
                String type=switch(reader.getFormatName().toUpperCase(java.util.Locale.ROOT)) {
                    case "JPEG" -> "image/jpeg";
                    case "PNG" -> "image/png";
                    default -> throw unsupported();
                };
                if (!type.equals(file.getContentType())) throw unsupported();
                reader.setInput(input,true,true);
                if ((long)reader.getWidth(0)*reader.getHeight(0)>8_000_000)
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                var bytes=new ByteArrayOutputStream();
                try (var output=new MemoryCacheImageOutputStream(bytes)) {
                    if (!ImageIO.write(reader.read(0),"png",output)) throw unsupported();
                }
                if (bytes.size()>MAX) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                return bytes.toByteArray();
            } finally { reader.dispose(); }
        } catch(IOException | IllegalArgumentException | IndexOutOfBoundsException ex) {
            throw unsupported();
        }
    }
    private static ResponseStatusException unsupported() {
        return new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }
}
