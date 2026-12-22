package vn.edu.timebank.verification.adapter.out.files;

import com.google.zxing.*;
import com.google.zxing.common.HybridBinarizer;
import com.google.zxing.multi.GenericMultipleBarcodeReader;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.out.Redactor;
import vn.edu.timebank.verification.domain.Review.Box;

@Component
public final class PngRedactor implements Redactor {
    private final Path script;
    private final Semaphore workers = new Semaphore(2);

    public PngRedactor(@Value("${timebank.credentials.ocr-script:tools/credential-ocr.ps1}") String script) {
        this.script = Path.of(script).toAbsolutePath();
    }

    private BufferedImage read(byte[] png) {
        try (var in = new MemoryCacheImageInputStream(new ByteArrayInputStream(png))) {
            var reader = ImageIO.getImageReadersByFormatName("png").next();
            try {
                reader.setInput(in, true, true);
                return reader.read(0);
            } finally { reader.dispose(); }
        } catch (IOException ex) {
            throw DomainException.unavailable("PREVIEW_FAILED", "Không đọc được ảnh xem trước.");
        }
    }

    @Override public byte[] mask(byte[] png, List<Box> boxes) {
        var src = read(png);
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage output = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        var g = output.createGraphics();
        try {
            g.drawImage(src, 0, 0, Color.WHITE, null);
            g.setColor(Color.BLACK);
            for (Box b : boxes) {
                b.check(w, h);
                g.fillRect(b.x(), b.y(), b.right() - b.x(), b.bottom() - b.y());
            }
        } finally { g.dispose(); }
        var buffer = new ByteArrayOutputStream();
        try (var out = new MemoryCacheImageOutputStream(buffer)) {
            ImageIO.write(output, "png", out);
        } catch (IOException ex) {
            throw DomainException.unavailable("MASK_FAILED", "Không thể tạo ảnh đã che.");
        }
        return buffer.toByteArray();
    }

    @Override public Hints suggest(byte[] png) {
        if (!workers.tryAcquire()) throw DomainException.tooManyAttempts("OCR_BUSY", "Hãy thử nhận dạng lại sau.");
        try {
            var image = read(png);
            List<Box> boxes = new ArrayList<>();
            scanCodes(image, boxes);
            boolean available = scanText(png, image, boxes);
            return new Hints(available, List.copyOf(boxes));
        } finally { workers.release(); }
    }

    private void add(List<Box> boxes, BufferedImage image, int x, int y, int right, int bottom) {
        int a = Math.max(0, x), b = Math.max(0, y);
        int c = Math.min(image.getWidth(), right), d = Math.min(image.getHeight(), bottom);
        if (a < c && b < d && boxes.size() < 128) boxes.add(new Box(a,b,c,d));
    }

    private void scanCodes(BufferedImage image, List<Box> boxes) {
        int w = image.getWidth(), h = image.getHeight();
        var source = new RGBLuminanceSource(w, h, image.getRGB(0, 0, w, h, null, 0, w));
        var bitmap = new BinaryBitmap(new HybridBinarizer(source));
        var reader = new GenericMultipleBarcodeReader(new MultiFormatReader());
        try {
            for (var code : reader.decodeMultiple(bitmap, Map.of(DecodeHintType.TRY_HARDER, true))) {
                int x = w, y = h, r = 0, b = 0;
                for (var pt : code.getResultPoints()) {
                    if (pt == null) continue;
                    x = Math.min(x, (int) pt.getX());
                    y = Math.min(y, (int) pt.getY());
                    r = Math.max(r, (int) Math.ceil(pt.getX()));
                    b = Math.max(b, (int) Math.ceil(pt.getY()));
                }
                int margin = Math.max(12, Math.max(r-x, b-y) / 3);
                add(boxes, image, x-margin, y-margin, r+margin, b+margin);
            }
        } catch (NotFoundException ignored) { /* A blank page is valid. */ }
    }

    // Pass only a raster to the local OCR process. No temp file, logs or decoded text.
    private boolean scanText(byte[] png, BufferedImage image, List<Box> boxes) {
        if (!Files.isRegularFile(script) || !System.getProperty("os.name").startsWith("Windows")) return false;
        Process proc = null;
        try {
            Path shell = Path.of(System.getenv("SystemRoot"), "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
            var process = new ProcessBuilder(shell.toString(), "-NoProfile", "-NonInteractive", "-File", script.toString());
            // The OCR helper has no database, JWT or file-key responsibilities.
            var env = process.environment();
            env.keySet().removeIf(key -> !List.of("SYSTEMROOT", "WINDIR", "TEMP", "TMP", "USERPROFILE",
                    "APPDATA", "LOCALAPPDATA", "PROGRAMDATA", "PROGRAMFILES", "PSMODULEPATH", "PATH")
                    .contains(key.toUpperCase(java.util.Locale.ROOT)));
            proc = process.redirectError(ProcessBuilder.Redirect.DISCARD).start();
            var child = proc;
            Thread.startVirtualThread(() -> {
                try (var in = child.getOutputStream()) { in.write(png); }
                catch (IOException ignored) { /* Process failure or timeout. */ }
            });
            if (!proc.waitFor(12, TimeUnit.SECONDS) || proc.exitValue() != 0) return false;
            try (var output = proc.inputReader()) {
                for (String line; (line = output.readLine()) != null;) {
                    if (!line.matches("[0-9]{1,4}( [0-9]{1,4}){3}")) return false;
                    var numbers = line.split(" ");
                    add(boxes, image, Integer.parseInt(numbers[0])-5, Integer.parseInt(numbers[1])-5,
                            Integer.parseInt(numbers[2])+5, Integer.parseInt(numbers[3])+5);
                }
            }
            return true;
        } catch (IOException ex) {
            return false;
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return false;
        } finally {
            if (proc != null && proc.isAlive()) proc.destroyForcibly();
        }
    }
}
