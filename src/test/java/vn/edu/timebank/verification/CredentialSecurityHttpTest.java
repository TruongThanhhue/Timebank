package vn.edu.timebank.verification;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.zip.CRC32;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.support.TestApi;
import vn.edu.timebank.support.TestApi.User;

import static org.junit.jupiter.api.Assertions.*;
import static vn.edu.timebank.support.TestApi.proof;

/** F09/F11 (PR08 đến PR11): giả mạo tệp, IDOR, duyệt và chia sẻ. Mọi bản đang chia sẻ đều được đóng ở cuối test. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class CredentialSecurityHttpTest {
    private static TestApi api;
    private static User admin;

    @BeforeAll static void start() throws Exception {
        api = new TestApi();
        admin = api.login("admin1@example.test", TestApi.PASSWORD);
    }
    @AfterAll static void stop() { if (api != null) api.close(); }

    private static byte[] join(byte[]... parts) {
        var out = new ByteArrayOutputStream();
        for (byte[] part : parts) out.writeBytes(part);
        return out.toByteArray();
    }
    private static byte[] ascii(String text) { return text.getBytes(StandardCharsets.ISO_8859_1); }
    private static boolean contains(byte[] data, String text) {
        return new String(data, StandardCharsets.ISO_8859_1).contains(new String(text.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1));
    }

    private static byte[] png() throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new java.awt.image.BufferedImage(60, 40, java.awt.image.BufferedImage.TYPE_INT_RGB), "png", out);
        return out.toByteArray();
    }

    /** PNG hợp lệ có thêm một chunk tEXt mang thông tin riêng tư (tác giả, tọa độ...). */
    private static byte[] pngWithMetadata(String secret) throws Exception {
        byte[] image = png(), body = ascii("tEXtAuthor\0" + secret);
        var crc = new CRC32();
        crc.update(body);
        byte[] size = java.nio.ByteBuffer.allocate(4).putInt(body.length - 4).array();
        byte[] sum = java.nio.ByteBuffer.allocate(4).putInt((int) crc.getValue()).array();
        return join(Arrays.copyOf(image, 33), size, body, sum, Arrays.copyOfRange(image, 33, image.length));
    }

    @Test void upload_disguisedOrBrokenFile_returns400AndStoresNothing() throws Exception {
        var user = api.register("fake");
        byte[] pad = new byte[600], exe = join(ascii("MZ\u0090\0"), pad), elf = join(ascii("\u007fELF"), pad);
        byte[] pdf = FileProtectionTest.pdf(1), image = png();
        record Fake(String name, String type, byte[] data) {}
        for (var fake : List.of(
                new Fake("exe-doi-ten.pdf", "application/pdf", exe),
                new Fake("exe-doi-ten.png", "image/png", exe),
                new Fake("elf-doi-ten.jpg", "image/jpeg", elf),
                new Fake("trang-web.pdf", "application/pdf", join(ascii("<html><script>alert(1)</script></html>"), pad)),
                new Fake("chi-co-dau-pdf.pdf", "application/pdf", join(ascii("%PDF-1.7\n"), exe)),
                new Fake("chi-co-dau-png.png", "image/png", join(Arrays.copyOf(image, 8), exe)),
                new Fake("cat-cut.pdf", "application/pdf", Arrays.copyOf(pdf, pdf.length / 3)),
                new Fake("cat-cut.png", "image/png", Arrays.copyOf(image, 40)),
                new Fake("png-khai-jpeg.jpg", "image/jpeg", image),
                new Fake("pdf-khai-png.png", "image/png", pdf),
                new Fake("rong.pdf", "application/pdf", new byte[0]))) {
            api.upload(400, user, fake.data(), fake.name(), fake.type());
        }
        assertEquals(0, api.get("credentials/me", user).get("items").size());
    }

    @Test void upload_exactlyFiveMegabytesIsAcceptedAndOneMoreByteIsNot() throws Exception {
        var user = api.register("size");
        byte[] image = png(), full = Arrays.copyOf(image, 5 * 1024 * 1024);
        api.upload(201, user, full, "vua-du.png", "image/png");
        api.upload(413, user, Arrays.copyOf(image, full.length + 1), "thua-mot-byte.png", "image/png");
        assertEquals(1, api.get("credentials/me", user).get("items").size());
    }

    @Test void storedBytes_areEncryptedAndMetadataNeverReachesTheRedactedImage() throws Exception {
        String secret = "CCCD-012345678901";
        var user = api.register("seal");
        byte[] source = pngWithMetadata(secret);
        assertTrue(contains(source, secret));
        String id = api.upload(201, user, source, "a.png", "image/png").get("id").asText(), path = "credentials/" + id;
        api.expect(200, "POST", path + "/review/draft", user, Map.of("revision", 0, "pages", List.of(List.of())));
        byte[] page = api.call("GET", path + "/review/1/pages/1", user, null).body();
        assertNotNull(ImageIO.read(new ByteArrayInputStream(page)));
        assertFalse(contains(page, secret));
        byte[] stored = api.db.queryForObject("SELECT ciphertext FROM tb.credential_file WHERE document_id=?",
                byte[].class, UUID.fromString(id));
        assertFalse(contains(stored, secret));
        assertFalse(contains(stored, "IHDR"));
        byte[] masked = api.db.queryForObject("""
                SELECT p.ciphertext FROM tb.redaction_page p JOIN tb.redaction_version v ON v.id=p.version_id
                WHERE v.document_id=?""", byte[].class, UUID.fromString(id));
        assertFalse(contains(masked, "IHDR"));
    }

    @Test void everyCredentialRoute_forAnotherUser_returns404AndChangesNothing() throws Exception {
        var owner = api.register("owner");
        var stranger = api.register("stranger");
        String path = api.approved(owner, admin, FileProtectionTest.pdf(1));
        var before = api.get(path + "/review", owner);
        var draft = Map.of("revision", 1, "pages", List.of(List.of()));
        var share = Map.of("credentialId", UUID.randomUUID(), "revision", 1, "expectedSequence", 1, "expectedChange", 0);
        var routes = new LinkedHashMap<String,Object>();
        for (String get : List.of("", "/original", "/preview", "/preview?page=1", "/review", "/review/hints?page=1",
                "/review/1/pages/1", "/review/1/pages/1?original=true", "/proof", "/sharing")) routes.put("GET " + get, null);
        routes.put("POST /review/draft", draft);
        routes.put("POST /review/submit", Map.of("revision", 1, "allPagesChecked", true));
        routes.put("POST /review/decision", TestApi.decision("2099-12-31"));
        routes.put("POST /proof", proof(0, "ISSUE", ""));
        routes.put("PUT /sharing", share);
        routes.put("DELETE /sharing", null);
        for (var route : routes.entrySet()) {
            String[] part = route.getKey().split(" ", 2);
            api.expect(401, part[0], path + part[1], null, route.getValue());
            // Duyệt và ký bị chặn ngay ở vai trò ADMIN, trước khi tìm tài liệu, nên không lộ hồ sơ có tồn tại hay không.
            boolean adminOnly = List.of("POST /review/decision", "POST /proof").contains(route.getKey());
            api.expect(adminOnly ? 403 : 404, part[0], path + part[1], stranger, route.getValue());
        }
        assertEquals(before, api.get(path + "/review", owner));
    }

    @Test void approval_alone_neverGrantsTheSkill() throws Exception {
        var owner = api.register("skill");
        String path = api.approved(owner, admin, FileProtectionTest.pdf(1));
        assertEquals("APPROVED", api.get(path + "/review", owner).get("state").asText());
        assertEquals("UNISSUED", api.get(path + "/proof", owner).get("state").asText());
        assertTrue(api.get("profile/me", owner).get("skills").isEmpty());
        assertTrue(api.get("profiles/" + owner.id() + "/credentials", admin).get("items").isEmpty());
        var job = api.expect(201, "POST", "jobs", api.register("boss"), Map.of("title", "Dạy Java", "description", "Cần chứng thực",
                "skillCode", "java", "workMode", "ONLINE", "requiredLevel", 1, "price", 10, "maxApplicants", 1,
                "deadline", java.time.Instant.now().plusSeconds(3600).toString()));
        api.refuse(403, "SKILL_NOT_VERIFIED", "POST", "jobs/" + job.get("id").asText() + "/applications", owner,
                Map.of("revision", 0, "message", "Tôi có bằng"));
        assertEquals(0, api.db.queryForObject("SELECT count(*) FROM tb.member_skill WHERE member_id=?",
                Integer.class, UUID.fromString(owner.id())));
    }

    @Test void proof_withBlankReasonUnknownActionOrWrongOrder_keepsItsState() throws Exception {
        var owner = api.register("cycle");
        String path = api.approved(owner, admin, FileProtectionTest.pdf(1)) + "/proof";
        long issued = api.expect(200, "POST", path, admin, proof(0, "ISSUE", "")).get("sequence").asLong();
        for (String action : List.of("SUSPEND", "REVOKE"))
            for (String reason : List.of("", "   ", "x".repeat(301)))
                api.refuse(400, "INVALID_REASON", "POST", path, admin, proof(issued, action, reason));
        api.expect(400, "POST", path, admin, proof(issued, "DELETE", "Xóa"));
        api.expect(400, "POST", path, admin, Map.of("revision", 1, "expectedSequence", issued, "reason", "Thiếu thao tác"));
        for (String action : List.of("ISSUE", "RESUME"))
            api.refuse(409, "STALE_PROOF", "POST", path, admin, proof(issued, action, "Sai thứ tự"));
        assertEquals("ACTIVE", api.get(path, owner).get("state").asText());
        long revoked = api.expect(200, "POST", path, admin, proof(issued, "REVOKE", "Kết thúc thử")).get("sequence").asLong();
        for (String action : List.of("ISSUE", "SUSPEND", "RESUME", "REVOKE"))
            api.refuse(409, "STALE_PROOF", "POST", path, admin, proof(revoked, action, "Đã thu hồi"));
    }

    @Test void sharedImage_isRedactedOnlyAndDisappearsWhenTheOwnerClosesTheAccount() throws Exception {
        var owner = api.register("share");
        var viewer = api.register("viewer");
        String path = "credentials/" + api.upload(201, owner, FileProtectionTest.pdf(1), "a.pdf", "application/pdf").get("id").asText();
        String review = path + "/review";
        api.expect(200, "POST", review + "/draft", owner, Map.of("revision", 0, "pages",
                List.of(List.of(Map.of("x", 0, "y", 0, "right", 50, "bottom", 50)))));
        api.expect(200, "GET", review + "/1/pages/1", owner, null);
        api.expect(200, "POST", review + "/submit", owner, Map.of("revision", 1, "allPagesChecked", true));
        api.expect(200, "GET", review + "/1/pages/1", admin, null);
        api.expect(200, "GET", review + "/1/pages/1?original=true", admin, null);
        api.expect(200, "POST", review + "/decision", admin, TestApi.decision("2099-12-31"));
        var issued = api.expect(200, "POST", path + "/proof", admin, proof(0, "ISSUE", ""));
        api.expect(200, "PUT", path + "/sharing", owner, Map.of("credentialId", issued.get("credentialId").asText(),
                "revision", 1, "expectedSequence", issued.get("sequence").asLong(), "expectedChange", 0));
        String list = "profiles/" + owner.id() + "/credentials";
        String link = list + "/" + api.get(list, viewer).at("/items/0/shareId").asText() + "/pages/1";
        api.expect(401, "GET", link, null, null);
        // Thử ép máy chủ trả bản gốc: vẫn là đúng ảnh đã che.
        for (String trick : List.of("", "?original=true", "?revision=1&original=1")) {
            var image = ImageIO.read(new ByteArrayInputStream(api.call("GET", link + trick, viewer, null).body()));
            assertEquals(java.awt.Color.BLACK.getRGB(), image.getRGB(10, 10), trick);
            assertEquals(java.awt.Color.WHITE.getRGB(), image.getRGB(60, 60), trick);
        }
        api.expect(200, "POST", path + "/proof", admin, proof(issued.get("sequence").asLong(), "SUSPEND", "Xem lại"));
        api.expect(404, "GET", link, viewer, null);
        api.expect(200, "POST", path + "/proof", admin, proof(issued.get("sequence").asLong() + 1, "RESUME", "Đủ điều kiện"));
        var resumed = api.get(path + "/proof", owner);
        var setting = api.get(path + "/sharing", owner);
        api.expect(200, "PUT", path + "/sharing", owner, Map.of("credentialId", resumed.get("credentialId").asText(),
                "revision", 1, "expectedSequence", resumed.get("sequence").asLong(), "expectedChange", setting.get("change").asLong()));
        link = list + "/" + api.get(list, viewer).at("/items/0/shareId").asText() + "/pages/1";
        api.expect(200, "GET", link, viewer, null);
        api.expect(204, "POST", "account/close", owner, null);
        api.expect(404, "GET", link, viewer, null);
        assertTrue(api.get(list, viewer).get("items").isEmpty());
        api.expect(200, "POST", path + "/proof", admin, proof(resumed.get("sequence").asLong(), "REVOKE", "Kết thúc thử"));
    }
}
