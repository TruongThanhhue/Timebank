package vn.edu.timebank.assistant;

import java.util.*;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.assistant.domain.*;
import static org.junit.jupiter.api.Assertions.*;

/** Ba bài toán của F10 ở dạng thuần Java: không database, không AI. */
class AssistantDomainTest {
    /** Từ điển nhỏ thay cho tb.alias, tb.help_doc và tb.skill. */
    private final Speller speller = new Speller(Map.of("hok", "khong", "hong", "khong", "lm", "lam", "onl", "online", "sao", "", "nha", ""),
            List.of("Ký quỹ là gì? Phạt hủy kèo bao nhiêu coin", "Giải ngân và hoa hồng", "Tìm việc làm logo", "người thuê trả coin cho người làm"),
            List.of("tai sao ke, sao ke", "phi, lap trinh, java"));

    private void reads(String expected, String typed) { assertEquals(expected, speller.fix(typed), typed); }

    @Test void readsWhatPeopleReallyType() {
        reads("ky quy la gi", "Ký Quỹ là gì???");
        reads("ky quy la gi", "kyquylagi");                         // dính chữ
        reads("tim viec lam logo", "timvieclmlogo");                // dính chữ và viết tắt
        reads("tim viec lam logo online", "tìm việc lm logo onl");
        reads("nguoi lam viec", "nguwowif lafm vieecj");            // Telex chưa bật bộ gõ
        reads("giai ngan", "giải nagn");                            // gõ ngược hai chữ
        reads("phat huy keo", "phatj huyr kèo");
        reads("lap trinh java", "lap tirnh jva");                   // ngược chữ và thiếu chữ
        reads("java 50 coin", "java 50c");
        reads("tra 40 coin", "trả 40tc");
        reads("tra 10 phan tram", "trả 10%");
    }

    @Test void aKnownPairDecidesWhichWordWasMeant() {
        reads("hoa hong", "hoa hồng");                              // "hong" đứng sau "hoa" không phải là "không"
        reads("khong tra coin", "hông trả coin");
        assertEquals(List.of("tai", "sao", "tai sao", "ke", "sao ke"), List.copyOf(speller.units("tai sao ke").keySet())); // "sao" là từ đệm nhưng "sao kê" là từ khóa
        assertEquals(Map.of("ky", 0.2, "quy", 0.2, "ky quy", 1.0), speller.units("sao ky quy nha"));    // âm tiết lẻ thì nhẹ
        assertEquals(Map.of("phi", 1.0, "50", 0.2, "phi 50", 1.0), speller.units("phi 50"));            // "phí" là từ khóa nên nặng
        assertEquals(1.0, speller.units("blockchain").get("blockchain"));                               // tiếng nước ngoài cũng nặng
        assertEquals(Map.of(), speller.units("sao nha"));
    }

    @Test void unknownWordsAreKeptAndJunkIsDropped() {
        reads("blockchain", "blockchain");                          // không biết thì giữ nguyên, không đoán bừa
        reads("java", "java " + "x".repeat(61));
        reads("java", "cảm ơn, java");
        reads("", "   ???  ");
        long start = System.nanoTime();
        speller.fix("qzxkjwvbpf".repeat(6).concat(" ").repeat(8));
        assertTrue(System.nanoTime() - start < 2_000_000_000L, "câu cố tình khó không được làm treo máy chủ");
    }

    @Test void configurationIsSeparatedFromDescription() {
        assertEquals(new Wish("viec java", "ONLINE", 30, 40), Wish.parse("viec java online tam 30 40 coin"));
        assertEquals(new Wish("viec", "OFFLINE", 40, 60), Wish.parse("viec gap truc tiep tu 40 den 60 coin"));
        assertEquals(new Wish("lam logo", null, null, 49), Wish.parse("lam logo duoi 50 coin"));
        assertEquals(new Wish("viec", null, 61, null), Wish.parse("viec tren 60"));
        assertEquals(new Wish("gia su", null, 40, 60), Wish.parse("gia su khoang 50 coin"));
        assertEquals(new Wish("java", null, 30, 40), Wish.parse("java 30 40 coin"));
        assertEquals(new Wish("java hay python", null, null, 39), Wish.parse("java duoi 40 hay python"));
        assertEquals(new Wish("viec tieng anh", null, null, 39), Wish.parse("viec duoi 40 tieng anh"));
        assertEquals(new Wish("viec", null, 2000, null), Wish.parse("viec tu 2000 coin"));
        for (String notPrice : List.of("ly do tu 10 ky tu", "laptop duoi 15 trieu", "hen tu 15 den 480 phut", "tre hon 48 h", "chon muc 1 den 5",
                "co kinh nghiem tu 2020", "ranh tam 3 tieng moi ngay", "ielts tren 6 5", "tren 18 tuoi", "lam khoang 20 slide"))
            assertFalse(Wish.parse(notPrice).filtered(), notPrice);
        assertEquals(new Wish("viec", null, null, 999_999_999), Wish.parse("viec duoi 99999999999999999999 coin"));
        assertEquals(" trực tuyến, từ 30 coin, tối đa 40 coin", Wish.parse("java online 30 40 coin").filters());
        assertEquals("", Wish.parse("java").filters());
    }

    @Test void aNegatedConfigurationIsTurnedAround() {
        assertEquals(new Wish("viec java", "ONLINE", null, null), Wish.parse("viec java khong can gap truc tiep"));
        assertEquals("ONLINE", Wish.parse("khong phai di gap mat").mode());
        assertEquals("OFFLINE", Wish.parse("minh khong thich lam online").mode());
        assertEquals("OFFLINE", Wish.parse("khong muon nhan viec online").mode());
        assertEquals("ONLINE", Wish.parse("co viec nao khong online nhe").mode());          // "không" ở đây là hỏi, không phải phủ định
        assertNull(Wish.parse("viec online hay offline deu duoc").mode());
        assertEquals("OFFLINE", Wish.parse("khong muon online muon gap truc tiep").mode());
        assertEquals(new Wish("viec", null, 40, null), Wish.parse("viec khong duoi 40 coin"));
        assertEquals(new Wish("viec", null, null, 40), Wish.parse("viec khong tren 40 coin"));
    }

    @Test void askingForWorkIsNotAskingAboutRules() {
        assertTrue(Wish.parse("tim viec java").wanted());
        assertTrue(Wish.parse("cai nao duoi 30 coin").filtered());
        assertFalse(Wish.parse("tim viec the nao").wanted());
        assertFalse(Wish.parse("lam gi de duoc nhan viec").wanted());
        assertFalse(Wish.parse("phat huy keo").wanted());
    }

    @Test void rankingsAreFusedByPosition() {
        assertEquals(List.of("b", "a", "c"), Rrf.fuse(List.of(List.of("a", "b"), List.of("b"), List.of("b", "c"))));
        assertEquals(List.of("a", "c", "b"), Rrf.fuse(List.of(List.of("a", "b", "c"), List.of("c", "a", "b"))));  // cùng có mặt ở hai bảng, hạng cao hơn đứng trước
        assertEquals(List.of("a"), Rrf.fuse(List.of(List.of("a"))));
        assertEquals(List.of(), Rrf.fuse(List.of()));
    }

    /** Cắt từ lạ rồi gửi phần còn lại thì AI hiểu sai câu, nên câu có từ lạ không được gửi. */
    @Test void onlyFullyReadableSentencesMayLeaveTheServer() {
        for (String typed : List.of("Ký quỹ là gì vậy", "Ủa, phạt hủy kèo Java sao ạ? 🤔", "Khuyên ơi ký quỹ là gì"))      // chữ đầu câu viết hoa không phải tên riêng
            assertTrue(speller.sendable(typed), typed);
        for (String typed : List.of("Ký quỹ là gì vậy Khuyên", "tổng thống Mỹ là ai", "phạt huyr kèo Java", "ký quỹ qamarker", "ký quỹ hunter2",
                "ký quỹ sk-or-v1-ab12cd", "ký quỹ TrangThai123", "ký quỹ http://localhost/a", "ký quỹ 0912345678", "ký quỹ a@example.test"))
            assertFalse(speller.sendable(typed), typed);
    }

    /** Hôm nay là thứ hai 28/12/2026. Kết quả: ngày|giờ bắt đầu|giờ kết thúc, giờ tính bằng phút. */
    @Test void datesAndHoursAreReadTheVietnameseWay() {
        var expected = new LinkedHashMap<String, String>();
        expected.put("tối nay", "2026-12-28|1080|1440");
        expected.put("ngày mai", "2026-12-29|null|null");
        expected.put("sáng mai", "2026-12-29|360|720");
        expected.put("ngày kia", "2026-12-30|null|null");
        expected.put("thứ 7", "2027-01-02|null|null");
        expected.put("chủ nhật", "2027-01-03|null|null");
        expected.put("ngày 30/12", "2026-12-30|null|null");
        expected.put("ngày 5/1", "2027-01-05|null|null");                       // ngày đã qua trong năm nay thì là năm sau
        for (String same : List.of("ngày 24/7/2027", "ngày 24/07/2027", "24/7/2027", "24-7-2027", "24.07.2027", "24/7/27", "ngày 24 tháng 7 năm 2027", "ngày 24/7", "ngay 24/7", "hôm 24/7"))
            expected.put(same, "2027-07-24|null|null");
        expected.put("tối 24/7", "2027-07-24|1080|1440");
        expected.put("tối thứ 7", "2027-01-02|1080|1440");
        expected.put("sáng chủ nhật", "2027-01-03|360|720");
        expected.put("trưa mai", "2026-12-29|660|840");
        expected.put("tới thứ 7", "2027-01-02|null|null");                      // "tới", "sang" không phải "tối", "sáng"
        expected.put("chuyển sang thứ 7", "2027-01-02|null|null");
        expected.put("19h tới 21h", "null|1140|1260");
        for (String always : List.of("hỗ trợ 24/7", "trực 24/7", "làm cả ngày 24/7")) expected.put(always, "null|null|null");   // suốt ngày đêm
        expected.put("từ 7h đến 9h tối", "null|1140|1260");
        expected.put("từ 8h đến 10h", "null|480|600");
        expected.put("sau 18h", "null|1080|1440");
        expected.put("khuyến mãi", "null|null|null");
        for (var e : expected.entrySet()) {
            var when = When.read(Speller.fold(e.getKey()), java.time.LocalDate.of(2026, 12, 28));
            assertEquals(e.getValue(), when.day() + "|" + when.start() + "|" + when.end(), e.getKey());
        }
        for (String vague : List.of("cuối tuần này", "tuần sau")) assertTrue(When.read(Speller.fold(vague), java.time.LocalDate.of(2026, 12, 28)).vague(), vague);
    }

    @Test void onlyPersonalLookupsAreGuessedFromSigns() {
        assertEquals(Optional.of(Tool.WALLET), Tool.guess("vi cua toi con bao nhieu coin"));
        assertEquals(Optional.of(Tool.CONTRACTS), Tool.guess("hop dong cua minh den dau roi"));
        assertEquals(Optional.of(Tool.GIFTS), Tool.guess("co qua gi doi duoc"));
        assertEquals(Optional.of(Tool.GIFTS), Tool.guess("so coin dang co doi duoc qua gi"));
        for (String name : List.of("vi", "xem vi", "cho minh xem vi")) assertEquals(Optional.of(Tool.WALLET), Tool.guess(name), name);      // chỉ có tên mục
        for (String name : List.of("hop dong", "cac hop dong dang lam", "danh sach keo")) assertEquals(Optional.of(Tool.CONTRACTS), Tool.guess(name), name);
        for (String name : List.of("xem qua", "uu dai hien co")) assertEquals(Optional.of(Tool.GIFTS), Tool.guess(name), name);
        for (String rule : List.of("ky quy la gi", "them ky nang vao ho so duoc khong", "minh dang lam viec thi ben kia bo", "phi co qua cao khong", "coin ve vi minh khi nao", "con no coin thi phai lam gi",
                "xem vi du", "doi qua", "hop dong dang lam ma huy thi sao", "huy viec minh dang lam"))
            assertEquals(Optional.empty(), Tool.guess(rule), rule);
    }
}
