package vn.edu.timebank.verification.adapter.out.files;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.out.DocumentInspector;

/** Kiểm tra tệp chứng chỉ và dựng ảnh PNG. PDF được đọc ở tiến trình riêng, xem PdfWorker. */
@Component
public final class CertificateInspector implements DocumentInspector {
    static final int PREVIEW_EDGE = 1440;
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int MAX_SCANS = 100;
    private static final int MAX_WAITING = 20;
    private static final String PDF = "application/pdf";
    private static final Set<String> TYPES = Set.of(PDF, "image/png", "image/jpeg");
    /** Đọc tệp tốn CPU và bộ nhớ nên chỉ hai lượt chạy cùng lúc. Số lượt chờ có hạn để không chiếm hết luồng của máy chủ. */
    private final Semaphore slots = new Semaphore(2);
    private final LocalFileScanner scanner;

    public CertificateInspector(LocalFileScanner scanner) {
        this.scanner = scanner;
    }

    /** Nạp sẵn phông chữ ở luồng riêng khi ứng dụng vừa chạy, để người đầu tiên xem PDF không phải chờ. */
    @EventListener(ApplicationReadyEvent.class)
    public void prepareFonts() {
        Thread.startVirtualThread(PdfWorker::prepareFonts);
    }

    private <T> T inSlot(Supplier<T> work) {
        if (slots.getQueueLength() >= MAX_WAITING) {
            throw DomainException.tooManyAttempts("RENDER_BUSY", "Máy chủ đang đọc nhiều tệp. Hãy thử lại sau ít giây.");
        }
        slots.acquireUninterruptibly();
        try { return work.get(); }
        finally { slots.release(); }
    }

    @Override public int validate(String type, byte[] data) {
        if (type == null || !TYPES.contains(type) || data == null || data.length < 8 || data.length > MAX_BYTES) {
            throw invalid();
        }
        scanner.check(data);
        if (PDF.equals(type)) return inSlot(() -> PdfWorker.run(data, 1, 0)).pages();
        inSlot(() -> image(type, data));
        return 1;
    }

    @Override public List<byte[]> render(String type, byte[] data, int first, int last) {
        return inSlot(() -> PDF.equals(type) ? PdfWorker.run(data, first, last).images() : List.of(png(image(type, data))));
    }

    private static BufferedImage image(String type, byte[] data) {
        boolean png = "image/png".equals(type);
        String start = HexFormat.of().formatHex(data, 0, 8);
        if (png ? !start.equals("89504e470d0a1a0a") : !start.startsWith("ffd8ff") || scans(data) > MAX_SCANS) throw invalid();
        try (var input = new MemoryCacheImageInputStream(new ByteArrayInputStream(data))) {
            var reader = ImageIO.getImageReadersByFormatName(png ? "PNG" : "JPEG").next();
            try {
                reader.setInput(input, true, true);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if (w < 1 || h < 1 || w > 10000 || h > 10000 || (long) w * h > 16_000_000) throw invalid();
                var params = reader.getDefaultReadParam();
                int subsample = Math.max(1, Math.max(w, h) / PREVIEW_EDGE);
                params.setSourceSubsampling(subsample, subsample, 0, 0);
                return reader.read(0, params);
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) { // thư viện ảnh ném đủ loại lỗi khi tệp hỏng
            throw invalid();
        }
    }

    /** Số lượt quét của JPEG, mỗi lượt mở đầu bằng 0xFFDA. Ảnh thật có 1 đến khoảng 10 lượt, càng nhiều lượt đọc càng lâu. */
    private static int scans(byte[] data) {
        int count = 0;
        for (int i = 1; i < data.length; i++) if (data[i - 1] == (byte) 0xFF && data[i] == (byte) 0xDA) count++;
        return count;
    }

    /** Thu nhỏ còn tối đa 1440 px, nền trắng, đổi thành PNG. */
    static byte[] png(BufferedImage source) {
        int w = source.getWidth(), h = source.getHeight();
        double ratio = Math.min(1.0, (double) PREVIEW_EDGE / Math.max(w, h));
        var result = new BufferedImage(Math.max(1, (int)(w * ratio)), Math.max(1, (int)(h * ratio)),
                BufferedImage.TYPE_INT_RGB);
        var g = result.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(source, 0, 0, result.getWidth(), result.getHeight(), java.awt.Color.WHITE, null);
        } finally {
            g.dispose();
        }
        var bytes = new ByteArrayOutputStream();
        try (var out = new MemoryCacheImageOutputStream(bytes)) {
            ImageIO.write(result, "png", out);
        } catch (IOException e) {
            throw invalid();
        }
        return bytes.toByteArray();
    }

    static DomainException invalid() {
        return DomainException.invalid("INVALID_FILE", "Chọn PDF, PNG hoặc JPEG hợp lệ, tối đa 5 MB và 10 trang.");
    }
}
