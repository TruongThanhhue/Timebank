package vn.edu.timebank.verification;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.adapter.out.files.PngRedactor;
import vn.edu.timebank.verification.domain.Review.Box;
import static org.junit.jupiter.api.Assertions.*;

class PngRedactorTest {
    private final PngRedactor redactor = new PngRedactor("missing-ocr-script.ps1");

    private byte[] png(BufferedImage image) throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    @Test void pixelsAreOpaqueAndOutsideAreaIsUnchanged() throws Exception {
        var image = new BufferedImage(60,40,BufferedImage.TYPE_INT_RGB);
        for (int i=0;i<60;i++) for (int j=0;j<40;j++) image.setRGB(i,j,Color.WHITE.getRGB());
        var source = png(image);
        var data = redactor.mask(source, List.of(new Box(5, 8, 20, 22)));
        var result = ImageIO.read(new ByteArrayInputStream(data));
        assertEquals(Color.BLACK.getRGB(), result.getRGB(19,21));
        assertEquals(Color.WHITE.getRGB(), result.getRGB(20,21));
        assertFalse(result.getColorModel().hasAlpha());
        assertThrows(DomainException.class, () -> redactor.mask(source, List.of(new Box(0,0,61,40))));
    }

    @Test void qrHintStillWorksWithoutWindowsOcr() throws Exception {
        var matrix = new QRCodeWriter().encode("timebank-demo", BarcodeFormat.QR_CODE, 220, 220);
        var src = new BufferedImage(220,220,BufferedImage.TYPE_INT_RGB);
        for (int i=0;i<220;i++) for (int j=0;j<220;j++) src.setRGB(i,j,matrix.get(i,j)?0:0xffffff);
        var hints = redactor.suggest(png(src));
        assertFalse(hints.ocrAvailable());
        assertTrue(hints.boxes().stream().anyMatch(b -> b.x()<40 && b.right()>180));
        assertFalse(hints.toString().contains("timebank-demo"));
    }
}
