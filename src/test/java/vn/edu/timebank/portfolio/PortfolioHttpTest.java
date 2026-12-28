package vn.edu.timebank.portfolio;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import javax.imageio.ImageIO;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.support.TestApi;
import vn.edu.timebank.support.TestApi.User;

import static org.junit.jupiter.api.Assertions.*;

/** V50: ảnh hồ sơ, CV, việc đã làm, gửi hồ sơ trong chat, trạng thái tin. Thử qua HTTP với PostgreSQL thật. */
@EnabledIfSystemProperty(named = "timebank.test.identity", matches = "true")
class PortfolioHttpTest {
    private static final String ME = "profile/me/media/";
    private static TestApi api;

    @BeforeAll static void start() { api = new TestApi(); }
    @AfterAll static void stop() { if (api != null) api.close(); }

    private static byte[] image(String type, int width, int height) throws Exception {
        var out = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB), type, out);
        return out.toByteArray();
    }
    private static byte[] cv() throws Exception {
        try (var pdf = new PDDocument(); var out = new ByteArrayOutputStream()) {
            pdf.addPage(new PDPage());
            pdf.save(out);
            return out.toByteArray();
        }
    }
    /** Chèn một đoạn COM vào JPEG, như máy ảnh ghi vị trí chụp. */
    private static byte[] withNote(byte[] jpeg, String note) {
        byte[] text = note.getBytes(StandardCharsets.US_ASCII);
        var out = new ByteArrayOutputStream();
        out.write(jpeg, 0, 2);
        out.writeBytes(new byte[]{(byte) 0xFF, (byte) 0xFE, 0, (byte) (text.length + 2)});
        out.writeBytes(text);
        out.write(jpeg, 2, jpeg.length - 2);
        return out.toByteArray();
    }
    private static String media(User who, String kind) { return "members/" + who.id() + "/media/" + kind; }
    private static String job(User owner, int slots) throws Exception {
        var post = new HashMap<String,Object>(Map.of("title", "Việc V50", "description", "Mô tả", "skillCode", "java", "workMode", "ONLINE",
                "requiredLevel", 0, "price", 20, "maxApplicants", slots, "deadline", Instant.now().plusSeconds(86400).toString()));
        post.put("latitude", null);
        post.put("longitude", null);
        return api.expect(201, "POST", "jobs", owner, post).get("id").asText();
    }
    private static String apply(User worker, String job) throws Exception {
        return api.expect(201, "POST", "jobs/" + job + "/applications", worker, Map.of("revision", 0, "message", "Tôi nhận")).get("id").asText();
    }
    private static List<String> mine(User owner, String state) throws Exception {
        return api.get("jobs?mine=true&state=" + state, owner).get("items").findValuesAsText("id");
    }

    @Test void avatar_isRedrawnReplacedAndRemoved() throws Exception {
        var me = api.register("v50"); var other = api.register("v50");
        assertEquals(204, api.call("GET", media(me, "avatar"), other, null).statusCode(), "chưa có ảnh");
        byte[] photo = withNote(image("jpg", 300, 200), "GPS 21.0367");
        assertTrue(new String(photo, StandardCharsets.ISO_8859_1).contains("GPS 21.0367"));
        api.put(204, ME + "avatar", me, photo);
        var shown = api.call("GET", media(me, "avatar"), other, null);
        assertEquals(200, shown.statusCode());
        assertEquals("image/png", shown.headers().firstValue("Content-Type").orElseThrow());
        assertFalse(new String(shown.body(), StandardCharsets.ISO_8859_1).contains("GPS"), "ảnh được vẽ lại nên mất vị trí chụp");
        assertEquals(300, ImageIO.read(new ByteArrayInputStream(shown.body())).getWidth());
        api.put(204, ME + "avatar", me, image("png", 64, 64));
        assertEquals(64, ImageIO.read(new ByteArrayInputStream(api.call("GET", media(me, "avatar"), me, null).body())).getWidth());
        assertEquals(204, api.call("GET", media(me, "cover"), other, null).statusCode(), "ảnh bìa là tệp khác");
        api.expect(204, "DELETE", ME + "avatar", me, null);
        api.expect(204, "DELETE", ME + "avatar", me, null);
        assertEquals(204, api.call("GET", media(me, "avatar"), other, null).statusCode());
    }

    @Test void badFiles_areRefusedAndKeepTheOldOne() throws Exception {
        var me = api.register("v50");
        api.put(204, ME + "cover", me, image("png", 40, 10));
        api.put(400, ME + "cover", me, "<svg onload=alert(1)>".getBytes(StandardCharsets.UTF_8));
        api.put(400, ME + "cover", me, new byte[0]);
        api.put(400, ME + "cover", me, cv());
        api.put(400, ME + "cv", me, image("png", 40, 10));
        api.put(413, ME + "cover", me, new byte[3 * 1024 * 1024 + 1]);
        api.put(404, ME + "banner", me, image("png", 40, 10));
        api.put(401, ME + "cover", null, image("png", 40, 10));
        api.expect(415, "PUT", ME + "cover", me, Map.of("a", 1));
        api.expect(401, "GET", media(me, "cover"), null, null);
        assertEquals(40, ImageIO.read(new ByteArrayInputStream(api.call("GET", media(me, "cover"), me, null).body())).getWidth());
    }

    /** Nhiễu ngẫu nhiên nén JPEG còn nhẹ, vẽ lại thành PNG thì nặng hơn 3 MB. */
    @Test void redrawnImageOverTheLimit_isRefused() throws Exception {
        var noise = new BufferedImage(1500, 1500, BufferedImage.TYPE_INT_RGB);
        var random = new Random(1);
        for (int x = 0; x < 1500; x++) for (int y = 0; y < 1500; y++) noise.setRGB(x, y, random.nextInt());
        var out = new ByteArrayOutputStream();
        ImageIO.write(noise, "jpg", out);
        assertTrue(out.size() < 3 * 1024 * 1024, "" + out.size());
        var me = api.register("v50");
        assertEquals("FILE_TOO_LARGE", api.put(400, ME + "avatar", me, out.toByteArray()).get("code").asText());
    }

    @Test void cv_isOnlySharedInTheRoomWhereItWasSent() throws Exception {
        var boss = api.welcomed("v50"); var worker = api.register("v50"); var rival = api.register("v50");
        String job = job(boss, 3), room = "negotiations/" + apply(worker, job), file = room + "/cv/" + worker.id();
        api.refuse(409, "EMPTY_PROFILE", "POST", room + "/profile", worker, null);
        byte[] cv = cv();
        api.put(204, ME + "cv", worker, cv);
        api.expect(200, "POST", "profile/me/skills", worker, Map.of("skillCode", "java", "level", 4));
        assertArrayEquals(cv, api.call("GET", media(worker, "cv"), worker, null).body());
        api.refuse(404, "CV_PRIVATE", "GET", media(worker, "cv"), boss, null);
        api.refuse(404, "CV_NOT_FOUND", "GET", file, boss, null); // có CV nhưng chưa gửi vào phòng này

        api.expect(204, "POST", room + "/profile", worker, null);
        var sent = api.get(room + "/messages", boss).get(0);
        assertEquals("Kỹ năng: Java (V8) 4/5\nĐã làm xong 0 việc trên TimeBank", sent.get("text").asText());
        assertTrue(sent.get("profile").asBoolean() && sent.get("cv").asBoolean());
        var download = api.call("GET", file, boss, null);
        assertArrayEquals(cv, download.body());
        assertTrue(download.headers().firstValue("Content-Disposition").orElseThrow().startsWith("attachment"));
        api.expect(403, "GET", file, rival, null);
        api.expect(403, "POST", room + "/profile", rival, null);
        api.expect(401, "GET", file, null, null);
        String second = "negotiations/" + apply(rival, job);
        api.expect(404, "GET", second + "/cv/" + worker.id(), boss, null); // phòng khác

        api.expect(204, "DELETE", ME + "cv", worker, null);
        assertFalse(api.get(room + "/messages", boss).get(0).get("cv").asBoolean());
        api.expect(404, "GET", file, boss, null);
        api.expect(200, "POST", "job-applications/" + room.substring(13) + "/withdraw", worker, null);
        api.refuse(409, "ROOM_CLOSED", "POST", room + "/profile", worker, null);
    }

    /** Mười lần bấm cùng lúc vẫn nằm trong giới hạn 20 tin mỗi phút và không lỗi 500. */
    @Test void profileMessages_countTowardsTheChatLimit() throws Exception {
        var boss = api.welcomed("v50"); var worker = api.register("v50");
        String room = "negotiations/" + apply(worker, job(boss, 1));
        api.expect(200, "POST", "profile/me/skills", worker, Map.of("skillCode", "java", "level", 4));
        Callable<Integer> click = () -> api.call("POST", room + "/profile", worker, null).statusCode();
        try (var pool = Executors.newFixedThreadPool(8)) {
            var codes = new java.util.ArrayList<Integer>();
            for (var done : pool.invokeAll(java.util.Collections.nCopies(24, click))) codes.add(done.get());
            assertEquals(20, codes.stream().filter(c -> c == 204).count(), codes.toString());
            assertEquals(4, codes.stream().filter(c -> c == 429).count(), codes.toString());
        }
    }

    @Test void workAndGivenRatings_showOnTheProfile() throws Exception {
        var boss = api.register("v50"); var worker = api.register("v50"); var viewer = api.register("v50");
        String contract = api.db.queryForObject("SELECT tb.test_finished(?::uuid,?::uuid,0)", String.class, boss.id(), worker.id());
        api.db.queryForObject("SELECT tb.test_finished(?::uuid,?::uuid,NULL)", String.class, boss.id(), viewer.id()); // chưa nghiệm thu
        String work = "members/" + worker.id() + "/work?done=", posted = "members/" + boss.id() + "/work?done=";
        assertEquals(1, api.get(work + true, viewer).size());
        assertEquals(0, api.get("members/" + viewer.id() + "/work?done=true", viewer).size(), "chỉ việc đã được trả coin");
        assertEquals(0, api.get(work + false, viewer).size());
        assertEquals(0, api.get(posted + false, viewer).size());
        String posting = job(boss, 1);
        assertEquals(posting, api.get(posted + false, viewer).at("/0/id").asText());
        assertEquals(0, api.get(posted + true, viewer).size());
        JsonNode row = api.get(work + true, viewer).get(0);
        assertEquals("Java (V8)", row.get("skill").asText());
        assertFalse(row.toString().contains(boss.id()));
        api.expect(400, "GET", work + "true&page=-1", viewer, null);
        api.expect(400, "GET", "members/" + worker.id() + "/work", viewer, null);
        api.expect(401, "GET", work + true, null, null);

        String given = "members/" + boss.id() + "/ratings/given";
        api.expect(204, "POST", "contracts/" + contract + "/rating", boss,
                Map.of("stars", 4, "tags", List.of("Đúng giờ"), "comment", "Làm việc đúng hẹn"));
        assertEquals(0, api.get(given, viewer).size(), "đánh giá còn giấu thì hồ sơ người viết cũng không lộ");
        api.expect(204, "POST", "contracts/" + contract + "/rating", worker,
                Map.of("stars", 5, "tags", List.of(), "comment", "Trả coin rất nhanh"));
        var shown = api.get(given, viewer);
        assertEquals(1, shown.size());
        assertEquals(4, shown.at("/0/stars").asInt());
        assertFalse(shown.toString().contains(worker.id()) || shown.toString().contains("title"));
        api.expect(401, "GET", given, null, null);

        api.put(204, ME + "avatar", worker, image("png", 20, 20));
        api.expect(204, "POST", "account/close", worker, null);
        assertEquals(204, api.call("GET", media(worker, "avatar"), viewer, null).statusCode(), "hủy tài khoản thì ảnh không còn xem được");
        assertEquals(0, api.get(work + true, viewer).size());
        assertEquals(0, api.get("members/" + worker.id() + "/ratings/given", viewer).size());
    }

    /** Đủ đơn, đã chọn người và chủ tự đóng đều nằm trong "Đã đóng". Có người rút thì tin đủ đơn lại nhận đơn. */
    @Test void closedFilter_groupsEveryReasonToStop() throws Exception {
        var boss = api.welcomed("v50"); var worker = api.register("v50");
        String full = job(boss, 1), open = job(boss, 1), chosen = job(boss, 1);
        String application = apply(worker, full), picked = apply(worker, chosen);
        api.expect(200, "POST", "job-applications/" + picked + "/accept?revision=0", boss, null);
        assertEquals(List.of(open), mine(boss, "OPEN"));
        assertEquals(java.util.Set.of(full, chosen), java.util.Set.copyOf(mine(boss, "CLOSED")));
        assertEquals("FULL", api.get("jobs/" + full, boss).get("state").asText());
        api.expect(200, "POST", "job-applications/" + application + "/withdraw", worker, null);
        assertEquals(java.util.Set.of(open, full), java.util.Set.copyOf(mine(boss, "OPEN")));
        for (String old : List.of("FULL", "FILLED", "closed")) api.expect(400, "GET", "jobs?state=" + old, boss, null);
    }

    @Test void skills_areGroupedAndUnique() throws Exception {
        var list = api.get("skills", null);
        assertTrue(list.size() >= 68, "" + list.size());
        var codes = list.findValuesAsText("code");
        assertEquals(codes.size(), java.util.Set.copyOf(codes).size());
        for (var skill : list) assertFalse(skill.get("category").asText().isBlank(), skill.toString());
        assertTrue(codes.containsAll(List.of("java", "cooking", "piano", "accounting")));
    }
}
