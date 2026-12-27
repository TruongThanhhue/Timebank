package vn.edu.timebank.dispute.adapter.in.web;

import java.awt.Color;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.Semaphore;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

/** Giới hạn trước khi giải mã. Chỉ lưu điểm ảnh đã mã hóa lại, bỏ tên tệp, EXIF và dữ liệu nối đuôi. */
final class ReportImage {
    private static final int MAX = 5 * 1024 * 1024, MAX_SCANS = 100;
    /** Tệp vài chục KB có thể chiếm 64 MB khi giải mã, nên cả máy chủ chỉ đọc hai ảnh cùng lúc. Số ảnh chờ do UploadLimitFilter chặn. */
    private static final Semaphore SLOTS = new Semaphore(2);
    private ReportImage() {}
    static byte[] read(MultipartFile file) {
        if (file.getSize()>MAX) throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
        SLOTS.acquireUninterruptibly();
        try { return png(file.getContentType(),file.getBytes()); }
        catch(IOException | IllegalArgumentException | IndexOutOfBoundsException ex) { throw unsupported(); }
        finally { SLOTS.release(); }
    }
    private static byte[] png(String declared,byte[] data) throws IOException {
        try (var input=new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            var readers=ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw unsupported();
            var reader=readers.next();
            try {
                String type=switch(reader.getFormatName().toUpperCase(java.util.Locale.ROOT)) {
                    case "JPEG" -> "image/jpeg";
                    case "PNG" -> "image/png";
                    default -> throw unsupported();
                };
                if (!type.equals(declared) || type.equals("image/jpeg") && scans(data)>MAX_SCANS) throw unsupported();
                reader.setInput(input,true,true);
                if ((long)reader.getWidth(0)*reader.getHeight(0)>8_000_000)
                    throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE);
                // Ảnh chụp ghi thành PNG nặng gấp nhiều lần JPEG, nên thu nhỏ dần cho tới khi vừa 5 MB.
                for (var image=reader.read(0); ; image=shrink(image)) {
                    var bytes=new ByteArrayOutputStream();
                    try (var output=new MemoryCacheImageOutputStream(bytes)) {
                        if (!ImageIO.write(image,"png",output)) throw unsupported();
                    }
                    if (bytes.size()<=MAX) return bytes.toByteArray();
                }
            } finally { reader.dispose(); }
        }
    }
    /** Số lượt quét của JPEG, mỗi lượt mở đầu bằng 0xFFDA. Ảnh thật có 1 đến khoảng 10 lượt. */
    private static int scans(byte[] data) {
        int count=0;
        for (int i=1;i<data.length;i++) if (data[i-1]==(byte)0xFF && data[i]==(byte)0xDA) count++;
        return count;
    }
    /** Còn 3/4 mỗi chiều, chỗ trong suốt thành nền trắng. */
    private static BufferedImage shrink(BufferedImage image) {
        int w=Math.max(1,image.getWidth()*3/4), h=Math.max(1,image.getHeight()*3/4);
        var small=new BufferedImage(w,h,BufferedImage.TYPE_INT_RGB);
        var pen=small.createGraphics();
        pen.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        pen.drawImage(image,0,0,w,h,Color.WHITE,null);
        pen.dispose();
        return small;
    }
    private static ResponseStatusException unsupported() {
        return new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE);
    }
}
