package vn.edu.timebank.verification.adapter.out.files;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.contentstream.operator.Operator;
import org.apache.pdfbox.cos.COSArray;
import org.apache.pdfbox.cos.COSBase;
import org.apache.pdfbox.cos.COSDictionary;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.cos.COSObject;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.font.FontMappers;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.rendering.PageDrawer;
import org.apache.pdfbox.rendering.PageDrawerParameters;
import vn.edu.timebank.shared.domain.DomainException;

import static vn.edu.timebank.verification.adapter.out.files.CertificateInspector.PREVIEW_EDGE;
import static vn.edu.timebank.verification.adapter.out.files.CertificateInspector.invalid;

/**
 * Đọc PDF trong một tiến trình Java riêng, tối đa 512 MB và có giờ. PDF vài trăm KB có thể bung ra hàng trăm MB:
 * khi đó chỉ tiến trình này hết bộ nhớ, ứng dụng vẫn chạy.
 * Ứng dụng gọi run. Tiến trình con chạy main, nhận PDF ở stdin và trả kết quả ở stdout.
 */
public final class PdfWorker {
    record Result(int pages, List<byte[]> images) {}

    private static final Duration MAX_RENDER = Duration.ofSeconds(5);
    /** Biến môi trường tiến trình con cần để tìm phông chữ. Mật khẩu database, JWT và khóa mã hóa không được đưa sang. */
    private static final Set<String> ENVIRONMENT = Set.of("SYSTEMROOT", "WINDIR", "TEMP", "TMP", "USERPROFILE", "LOCALAPPDATA", "PATH");
    /** Hành động PDF chạy mã, mở chương trình hoặc gửi dữ liệu ra ngoài. */
    private static final Set<String> RUNNABLE = Set.of("JavaScript", "Launch", "SubmitForm", "ImportData", "GoToE", "GoToR");

    private PdfWorker() {}

    // ---- Phía ứng dụng ----

    /** Kiểm tra tệp rồi dựng ảnh các trang từ first đến last. last = 0 thì chỉ kiểm tra. */
    static Result run(byte[] pdf, int first, int last) {
        Process child = null;
        try {
            child = start(first, last);
            stopAfter(child, 180);
            var out = new DataInputStream(new BufferedInputStream(child.getInputStream()));
            out.readByte(); // tiến trình con đã nạp xong phông chữ, từ đây mới tính giờ đọc tệp
            stopAfter(child, 10 + 5L * (last - first + 1));
            return read(child, out, pdf, last - first + 1);
        } catch (IOException e) {
            System.getLogger(PdfWorker.class.getName()).log(System.Logger.Level.ERROR, "Không mở được tiến trình đọc PDF", e);
            throw DomainException.unavailable("PDF_READER_FAILED", "Chưa đọc được PDF. Hãy thử lại sau hoặc tải ảnh chụp thay thế.");
        } finally {
            if (child != null) child.destroyForcibly();
        }
    }

    /** Lần đầu trên mỗi máy, PDFBox dò mọi phông chữ rồi ghi nhớ vào ổ đĩa. Trên Windows việc này có thể mất hơn 25 giây. */
    static void prepareFonts() {
        Process child = null;
        try {
            child = start(1, 1);
            stopAfter(child, 180);
            child.getInputStream().read(); // chờ tới khi nạp xong phông chữ
        } catch (IOException e) {
            System.getLogger(PdfWorker.class.getName()).log(System.Logger.Level.WARNING, "Chưa nạp sẵn được phông chữ", e);
        } finally {
            if (child != null) child.destroyForcibly();
        }
    }

    /** Quá giờ thì dừng tiến trình con. Bên đang đọc kết quả sẽ nhận IOException, không chờ mãi. */
    private static void stopAfter(Process child, long seconds) {
        child.onExit().orTimeout(seconds, TimeUnit.SECONDS).exceptionally(late -> child.destroyForcibly());
    }

    private static Result read(Process child, DataInputStream out, byte[] pdf, int count) {
        try (var in = child.getOutputStream()) {
            in.write(pdf);
            in.close();
            String code = out.readUTF(), message = out.readUTF();
            if (!code.isEmpty()) throw DomainException.invalid(code, message);
            int pages = out.readInt();
            var images = new ArrayList<byte[]>();
            while (images.size() < count) images.add(out.readNBytes(out.readInt()));
            return new Result(pages, images);
        } catch (IOException stopped) { // bị dừng vì quá giờ
            throw tooComplex();
        }
    }

    private static Process start(int first, int last) throws IOException {
        String self = PdfWorker.class.getName();
        boolean packaged = PdfWorker.class.getResource("PdfWorker.class").toString().contains("BOOT-INF"); // chạy từ timebank.jar
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Xmx512m", "-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1",
                "-Djava.awt.headless=true", "-Duser.home=" + System.getProperty("user.home"), // nơi PDFBox nhớ danh sách phông chữ
                "-cp", System.getProperty("java.class.path")));
        command.addAll(packaged ? List.of("-Dloader.main=" + self, "org.springframework.boot.loader.launch.PropertiesLauncher") : List.of(self));
        command.addAll(List.of("" + first, "" + last));
        var builder = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD);
        builder.environment().keySet().removeIf(name -> !ENVIRONMENT.contains(name.toUpperCase(Locale.ROOT)));
        return builder.start();
    }

    // ---- Phía tiến trình con ----

    public static void main(String[] args) throws IOException {
        var out = new DataOutputStream(new BufferedOutputStream(System.out));
        System.setOut(System.err); // log của thư viện không được lẫn vào kết quả
        ImageIO.setUseCache(false); // không ghi ảnh trong chứng chỉ ra đĩa
        int first = Integer.parseInt(args[0]), last = Integer.parseInt(args[1]);
        if (last > 0) FontMappers.instance().getFontBoxFont("Helvetica", null); // lần đầu trên máy phải dò mọi phông chữ, khá lâu
        out.writeByte(1);
        out.flush();
        try (PDDocument pdf = open(System.in.readAllBytes())) {
            var images = new ArrayList<byte[]>();
            for (int page = first; page <= last; page++) images.add(render(pdf, page));
            out.writeUTF("");
            out.writeUTF("");
            out.writeInt(pdf.getNumberOfPages());
            for (byte[] image : images) {
                out.writeInt(image.length);
                out.write(image);
            }
        } catch (IOException | RuntimeException | StackOverflowError | OutOfMemoryError e) {
            var error = e instanceof DomainException domain ? domain : e instanceof OutOfMemoryError ? tooComplex() : invalid();
            out.writeUTF(error.code());
            out.writeUTF(error.getMessage());
        }
        out.flush();
    }

    private static PDDocument open(byte[] data) throws IOException {
        if (data[0] != '%' || data[1] != 'P' || data[2] != 'D' || data[3] != 'F' || data[4] != '-') throw invalid();
        PDDocument pdf = Loader.loadPDF(data);
        if (pdf.isEncrypted() || pdf.getNumberOfPages() < 1 || pdf.getNumberOfPages() > 10) {
            throw DomainException.invalid("PDF_LIMIT", "Chọn PDF không khóa và có từ 1 đến 10 trang.");
        }
        var catalog = pdf.getDocumentCatalog().getCOSObject();
        var names = catalog.getCOSDictionary(COSName.NAMES);
        if (catalog.containsKey(COSName.AA) || catalog.containsKey(COSName.OPEN_ACTION)
                || (names != null && (names.containsKey(COSName.EMBEDDED_FILES)
                || names.containsKey(COSName.JAVA_SCRIPT)))) throw invalid();
        int pages = 0;
        for (var page : pdf.getPages()) {
            var box = page.getCropBox();
            if (++pages > 10 || !(box.getWidth() >= 1 && box.getWidth() <= 5000 &&
                    box.getHeight() >= 1 && box.getHeight() <= 5000)) throw invalid();
        }
        if (pages != pdf.getNumberOfPages()) throw invalid();
        if (hasActiveContent(pdf)) {
            throw DomainException.invalid("ACTIVE_CONTENT", "PDF chứa mã chạy, tệp đính kèm hoặc biểu mẫu động. Hãy in lại thành PDF thường.");
        }
        return pdf;
    }

    /** Đi hết mọi đối tượng trong tệp, vì mã chạy có thể nằm ở trang, liên kết, chú thích hoặc biểu mẫu. */
    private static boolean hasActiveContent(PDDocument pdf) {
        var seen = Collections.newSetFromMap(new IdentityHashMap<COSBase, Boolean>());
        var queue = new ArrayDeque<COSBase>();
        queue.add(pdf.getDocument().getTrailer());
        while (!queue.isEmpty()) {
            var node = queue.pop();
            if (node instanceof COSObject reference) node = reference.getObject();
            if (node == null || !seen.add(node)) continue;
            if (node instanceof COSArray list) list.forEach(item -> { if (item != null) queue.add(item); });
            if (node instanceof COSDictionary map) {
                if (map.containsKey(COSName.JS) || map.containsKey(COSName.EF) || map.containsKey(COSName.XFA) ||
                        RUNNABLE.contains(map.getNameAsString(COSName.S, ""))) return true;
                queue.addAll(map.getValues());
            }
        }
        return false;
    }

    private static byte[] render(PDDocument pdf, int page) throws IOException {
        var box = pdf.getPage(page - 1).getCropBox();
        var renderer = new TimedRenderer(pdf);
        renderer.setSubsamplingAllowed(true);
        return CertificateInspector.png(renderer.renderImage(page - 1,
                Math.min(2f, PREVIEW_EDGE / Math.max(box.getWidth(), box.getHeight()))));
    }

    /** Tệp vài KB vẫn có thể chứa hàng chục nghìn hình phủ kín trang nên mỗi lệnh vẽ đều kiểm tra giờ. */
    private static final class TimedRenderer extends PDFRenderer {
        private final long deadline = System.nanoTime() + MAX_RENDER.toNanos();
        TimedRenderer(PDDocument pdf) { super(pdf); }

        @Override protected PageDrawer createPageDrawer(PageDrawerParameters parameters) throws IOException {
            return new PageDrawer(parameters) {
                @Override protected void processOperator(Operator operator, List<COSBase> operands) throws IOException {
                    if (System.nanoTime() > deadline) throw tooComplex();
                    super.processOperator(operator, operands);
                }
            };
        }
    }

    private static DomainException tooComplex() {
        return DomainException.invalid("PDF_TOO_COMPLEX", "PDF quá phức tạp để dựng ảnh. Hãy tải ảnh chụp thay thế.");
    }
}
