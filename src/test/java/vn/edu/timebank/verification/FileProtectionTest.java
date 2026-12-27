package vn.edu.timebank.verification;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.Arrays;
import java.util.Base64;
import java.util.UUID;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.verification.adapter.out.files.AesFileProtection;
import vn.edu.timebank.verification.adapter.out.files.CertificateInspector;
import vn.edu.timebank.verification.adapter.out.files.LocalFileScanner;

import static org.junit.jupiter.api.Assertions.*;

class FileProtectionTest {
    private final AesFileProtection protection = new AesFileProtection(Base64.getEncoder().encodeToString(new byte[32]));
    private final UUID id = UUID.randomUUID(), owner = UUID.randomUUID();
    private final byte[] data = {1, 2, 3, 4};
    private final String type = "image/png";
    private final CertificateInspector inspector = new CertificateInspector(new LocalFileScanner(0, true, "127.0.0.1"));

    @Test void originalIsBoundToDocumentOwnerAndType() {
        var sealed = protection.seal(id, owner, type, data);
        var other = protection.seal(id, owner, type, data);
        assertFalse(Arrays.equals(sealed.nonce(), other.nonce()));
        assertFalse(Arrays.equals(sealed.ciphertext(), other.ciphertext()));
        assertArrayEquals(data, protection.open(id, owner, type, sealed));
        assertThrows(DomainException.class, () -> protection.open(id, UUID.randomUUID(), type, sealed));
        assertThrows(DomainException.class, () -> protection.open(UUID.randomUUID(), owner, type, sealed));
        assertThrows(DomainException.class, () -> protection.open(id, owner, "image/jpeg", sealed));
        sealed.ciphertext()[0] ^= 1;
        assertThrows(DomainException.class, () -> protection.open(id, owner, type, sealed));
        other.digest()[0] ^= 1;
        assertThrows(DomainException.class, () -> protection.open(id, owner, type, other));
    }

    @Test void absentKeyOrScannerDoesNotAcceptData() {
        assertThrows(IllegalStateException.class, () -> new AesFileProtection("YmFk"));
        assertThrows(DomainException.class, () -> new AesFileProtection("").seal(id, owner, type, data));
        assertThrows(IllegalStateException.class, () -> new LocalFileScanner(0, true, "0.0.0.0"));
        assertEquals("SCAN_UNAVAILABLE", assertThrows(DomainException.class,
                () -> new LocalFileScanner(0, false, "127.0.0.1").check(data)).code());
    }

    @Test void scannerRequiresAnExplicitCleanReply() throws Exception {
        byte[] sample = new byte[33001];
        Arrays.fill(sample, (byte) 7);
        for (String reply : new String[]{"stream: OK", "stream: sample FOUND", "stream: ERROR"}) {
            try (var listener = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));
                 var executor = Executors.newSingleThreadExecutor()) {
                listener.setSoTimeout(3000);
                var exchange = executor.submit(() -> {
                    try (var peer = listener.accept()) {
                        peer.setSoTimeout(3000);
                        var in = new DataInputStream(peer.getInputStream());
                        assertEquals("zINSTREAM\0", new String(in.readNBytes(10), StandardCharsets.US_ASCII));
                        var received = new ByteArrayOutputStream();
                        for (int length; (length = in.readInt()) != 0;) received.write(in.readNBytes(length));
                        peer.getOutputStream().write((reply + "\0").getBytes(StandardCharsets.US_ASCII));
                        return received.toByteArray();
                    }
                });
                var scanner = new LocalFileScanner(listener.getLocalPort(), false, "127.0.0.1");
                if (reply.endsWith("OK")) {
                    scanner.check(sample);
                } else {
                    var error = assertThrows(DomainException.class, () -> scanner.check(sample));
                    assertEquals(reply.endsWith("FOUND") ? "FILE_REJECTED" : "SCAN_UNAVAILABLE", error.code());
                }
                assertArrayEquals(sample, exchange.get(3, TimeUnit.SECONDS));
            }
        }
    }

    static byte[] pdf(int count) throws Exception {
        try (var doc = new PDDocument()) {
            for (int i = 0; i < count; i++) doc.addPage(new PDPage());
            var out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }

    @Test void rejectsInvalidImagesAndTooManyPages() throws Exception {
        assertThrows(DomainException.class, () -> inspector.validate(type, new byte[128]));
        assertThrows(DomainException.class, () -> inspector.validate(type, new byte[5242881]));
        assertThrows(DomainException.class, () -> inspector.validate("application/pdf", pdf(11)));
        assertEquals(10, inspector.validate("application/pdf", pdf(10)));
    }

    /** Ảnh thật có 1 đến khoảng 10 lượt quét. */
    @Test void rejectsJpegWithTooManyScans() throws Exception {
        var writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        var options = writer.getDefaultWriteParam();
        options.setProgressiveMode(ImageWriteParam.MODE_DEFAULT);
        var bytes = new ByteArrayOutputStream();
        try (var out = new MemoryCacheImageOutputStream(bytes)) {
            writer.setOutput(out);
            writer.write(null, new IIOImage(new BufferedImage(64, 64, BufferedImage.TYPE_INT_RGB), null, null), options);
        }
        byte[] photo = bytes.toByteArray();
        assertEquals(1, inspector.validate("image/jpeg", photo));

        int scan = photo.length - 2, end = photo.length - 2; // 2 byte cuối là dấu kết thúc ảnh
        while (photo[scan] != (byte) 0xFF || photo[scan + 1] != (byte) 0xDA) scan--;
        bytes.reset();
        bytes.write(photo, 0, end);
        for (int i = 0; i < 100; i++) bytes.write(photo, scan, end - scan); // chép lại lượt quét cuối, tệp vẫn là JPEG hợp lệ
        bytes.write(photo, end, 2);
        assertEquals("INVALID_FILE", assertThrows(DomainException.class,
                () -> inspector.validate("image/jpeg", bytes.toByteArray())).code());
    }
}
