package vn.edu.timebank.verification.adapter.out.files;

import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HexFormat;
import java.util.Set;
import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.cos.COSName;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.springframework.stereotype.Component;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.application.port.out.DocumentInspector;

@Component
public final class CertificateInspector implements DocumentInspector {
    private static final int MAX_BYTES = 5 * 1024 * 1024;
    private static final int PREVIEW_EDGE = 1440;
    private static final Set<String> TYPES = Set.of("application/pdf", "image/png", "image/jpeg");
    private final LocalFileScanner scanner;

    public CertificateInspector(LocalFileScanner scanner) {
        this.scanner = scanner;
    }

    @Override public int validate(String type, byte[] data) {
        if (type == null || !TYPES.contains(type) || data == null || data.length < 8 || data.length > MAX_BYTES) {
            throw invalid();
        }
        scanner.check(data);
        try {
            if ("application/pdf".equals(type)) {
                try (var pdf = pdf(data)) {
                    return pdf.getNumberOfPages();
                }
            }
            image(type, data);
            return 1;
        } catch (IOException | RuntimeException e) {
            if (e instanceof DomainException domain) throw domain;
            throw invalid();
        }
    }

    private PDDocument pdf(byte[] data) throws IOException {
        if (data[0] != '%' || data[1] != 'P' || data[2] != 'D' || data[3] != 'F' || data[4] != '-') throw invalid();
        PDDocument pdf = Loader.loadPDF(data);
        try {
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
            return pdf;
        } catch (RuntimeException ex) {
            pdf.close();
            throw ex;
        }
    }

    private BufferedImage image(String type, byte[] data) throws IOException {
        boolean png = "image/png".equals(type);
        String start = HexFormat.of().formatHex(data, 0, 8);
        if (png ? !start.equals("89504e470d0a1a0a") : !start.startsWith("ffd8ff")) throw invalid();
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
        }
    }

    @Override public byte[] render(String type, byte[] data, int page) {
        try {
            BufferedImage source;
            if ("application/pdf".equals(type)) {
                try (PDDocument pdf = pdf(data)) {
                    var box = pdf.getPage(page - 1).getCropBox();
                    var renderer = new PDFRenderer(pdf);
                    renderer.setSubsamplingAllowed(true);
                    source = renderer.renderImage(page - 1, Math.min(2f, PREVIEW_EDGE / Math.max(box.getWidth(), box.getHeight())));
                }
            } else {
                source = image(type, data);
            }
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
            }
            return bytes.toByteArray();
        } catch (IOException | RuntimeException e) {
            throw invalid();
        }
    }

    private static DomainException invalid() {
        return DomainException.invalid("INVALID_FILE", "Chọn PDF, PNG hoặc JPEG hợp lệ, tối đa 5 MB và 10 trang.");
    }
}
