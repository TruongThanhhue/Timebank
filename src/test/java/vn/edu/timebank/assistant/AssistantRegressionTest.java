package vn.edu.timebank.assistant;

import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.ArgumentCaptor;
import vn.edu.timebank.assistant.application.port.out.*;
import vn.edu.timebank.assistant.application.service.AssistantService;
import vn.edu.timebank.assistant.domain.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Các câu từng bị hiểu sai, giữ lại để không lặp lại lỗi. Mã F10-xx theo báo cáo kiểm thử 28/12/2026, từ F10-29 là lỗi tìm thấy 30/12/2026. Không cần database.
 * Từ điển ở đây biết mọi chữ trong câu hỏi, nên bài đỏ là do luật đọc câu, không phải do sửa chính tả.
 */
class AssistantRegressionTest {
    /** 02:00 ngày 28/12/2026 giờ Việt Nam, lúc này UTC vẫn là 27/12. */
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-27T19:00:00Z"), ZoneOffset.UTC);
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 28);
    private final UUID me = UUID.randomUUID(), thread = UUID.randomUUID();
    private final DataPort data = mock(DataPort.class);
    private final ConversationPort history = mock(ConversationPort.class);
    private final AssistantService bot = new AssistantService(mock(AiPort.class), data, mock(MeaningPort.class), CLOCK, false, history);

    @BeforeEach void data() {
        when(data.rankHelp(any())).thenReturn(new DataPort.Ranked(List.of(), 0));
        when(data.search(any(), any(), any())).thenReturn(new DataPort.Found("Tin", List.of()));
        when(data.wallet(any())).thenReturn(new DataPort.Found("Ví", List.of()));
    }
    private void learn(String question) {
        when(data.speller()).thenReturn(new Speller(Map.of(), List.of(question), List.of("java, toan, lich su, du lich")));
    }
    /** Hỏi một câu và trả về đúng điều kiện mà trợ lý đem đi tìm. */
    private Search searched(String question) {
        learn(question);
        bot.ask(me, question, null, 0);
        var search = ArgumentCaptor.forClass(Search.class);
        verify(data, description("Không đi tìm việc: " + question)).search(eq(me), search.capture(), any());
        return search.getValue();
    }

    /** F10-04. "vì mình" bỏ dấu thành "vi minh", trùng dấu hiệu "ví mình". */
    @ParameterizedTest @ValueSource(strings = {"Mình muốn tìm việc Java vì mình học CNTT", "Vì em là sinh viên nên muốn tìm việc dạy toán",
            "Tìm việc Java giúp nhé, vì tôi đang rảnh"})
    void f10_04_becauseIsNotAWallet(String question) {
        learn(question);
        bot.ask(me, question, null, 0);
        verify(data, never()).wallet(any());
        verify(data).search(eq(me), any(), any());
    }
    @Test void f10_04_theWalletQuestionStillWorks() {
        for (String question : List.of("Ví của tôi", "vi cua toi", "ví mình còn bao nhiêu coin")) { learn(question); bot.ask(me, question, null, 0); }
        verify(data, times(3)).wallet(me);
    }

    /** F10-06. "mãi", "mại", "Mai" bỏ dấu đều thành "mai" và bị hiểu là ngày mai. */
    @ParameterizedTest @ValueSource(strings = {"Tìm việc làm poster khuyến mãi", "Tìm việc thương mại điện tử", "Sao tìm mãi không có việc Java"})
    void f10_06_onlyTomorrowSetsTheDate(String question) { assertNull(searched(question).day(), question); }
    @Test void f10_06_tomorrowStillWorks() { assertEquals(TODAY.plusDays(1), searched("Tìm việc Java ngày mai").day()); }

    /** F10-07. "du lịch", "lịch sử" bị hiểu là "theo lịch rảnh". */
    @ParameterizedTest @ValueSource(strings = {"Tìm việc liên quan du lịch", "Tìm việc dạy môn lịch sử", "Tìm người dạy Lịch sử"})
    void f10_07_travelAndHistoryAreNotACalendar(String question) { assertFalse(searched(question).free(), question); }
    @Test void f10_07_theCalendarStillWorks() { assertTrue(searched("Tìm việc theo lịch rảnh").free()); }

    /** F10-08. "kế toán", "toàn thời gian", "thanh toán", "an toàn" bị hiểu là môn Toán. */
    @ParameterizedTest @ValueSource(strings = {"Tìm việc kế toán", "Tìm việc toàn thời gian", "Tìm việc thanh toán hóa đơn", "Tìm việc an toàn"})
    void f10_08_notEveryToanIsMath(String question) { assertNotEquals("math", searched(question).skill(), question); }
    @Test void f10_08_mathStillWorks() { assertEquals("math", searched("Tìm việc dạy toán").skill()); }

    /** F10-10. "toán cấp 3" là toán trung học phổ thông, không phải chứng thực cấp 3 của F11. */
    @Test void f10_10_highSchoolIsNotACredentialLevel() { assertNull(searched("Tìm người dạy toán cấp 3").level()); }
    @Test void f10_10_seniorStillWorks() { assertEquals(3, searched("Tìm người dạy Java Senior").level()); }

    /** F10-11. "tối nay" chỉ lấy khung giờ, quên ngày, nên ra cả ca của 29 ngày sau. */
    @ParameterizedTest @ValueSource(strings = {"Tìm việc tối nay", "Tìm việc sáng nay", "Tìm việc chiều nay"})
    void f10_11_tonightIsToday(String question) { assertEquals(TODAY, searched(question).day(), question); }
    /** F10-11. "7h đến 9h tối" bị hiểu là 7 giờ sáng. */
    @Test void f10_11_eveningHours() {
        var search = searched("Tìm việc từ 7h đến 9h tối");
        assertEquals("19:00–21:00", "%02d:00–%02d:00".formatted(search.start() / 60, search.end() / 60));
    }

    /** F10-12. Người Việt viết 1.000. Dấu chấm bị cắt thành hai số: từ 1 đến 0. */
    @ParameterizedTest @CsvSource({"Tìm việc từ 1.000 coin,1000,", "Tìm việc dưới 1.000 coin,,999"})
    void f10_12_thousandsSeparator(String question, Integer min, Integer max) {
        var search = searched(question);
        assertEquals(Arrays.asList(min, max), Arrays.asList(search.min(), search.max()), question);
    }

    /** F10-13. Muốn tìm giáo viên mà ra tin tuyển, tức là ngược chiều. */
    @ParameterizedTest @ValueSource(strings = {"Tìm giáo viên Java", "Tìm cô dạy Java"})
    void f10_13_aTeacherIsAPerson(String question) { assertEquals("TEACHERS", searched(question).kind(), question); }

    /** F10-16. Đã tìm Java rồi hỏi ví: câu trả lời ví vẫn đeo thẻ lọc "java ×". */
    @Test void f10_16_theWalletHasNoSearchFilters() {
        learn("ví của tôi");
        var java = new Search("JOBS", "java", "java", null, null, null, false, null, null, null, null, false, null, 0, 30L);
        when(history.read(me, thread)).thenReturn(new ConversationPort.History(thread, 1, java, List.of()));
        assertEquals(List.of(), bot.ask(me, "ví của tôi", thread, 1).filters());
        verify(history).save(eq(me), eq(thread), eq(1), eq(java), any());        // vẫn phải nhớ lần tìm trước
    }

    /** F10-17. Hỏi luật nhưng bị từ chối như thể đang ra lệnh, dù hướng dẫn có sẵn câu trả lời. */
    @ParameterizedTest @ValueSource(strings = {"Chuyển coin cho bạn bè được không?", "Đọc tin nhắn ở đâu?"})
    void f10_17_askingAboutARuleIsNotACommand(String question) {
        learn(question);
        assertNotEquals("REJECTED", bot.ask(me, question, null, 0).status(), question);
    }
    @Test void f10_17_commandsAreStillRefused() {
        learn("chuyển 50 coin cho Nam");
        assertEquals("REJECTED", bot.ask(me, "Chuyển 50 coin cho Nam", null, 0).status());
    }

    /** F10-20. Câu có email hoặc số từ 7 chữ số được giấu khỏi lịch sử, nhưng điều kiện tìm cũng mất theo. */
    @Test void f10_20_hidingTheTextKeepsTheSearch() {
        searched("Tìm việc Java, liên hệ nam@example.test");
        verify(history).save(eq(me), isNull(), eq(0), argThat(s -> s != null && "java".equals(s.skill())),
                argThat(t -> !t.display().contains("nam@example.test")));
    }

    /** F10-29. Gọi TimeCoin là "xu" thì trợ lý không hiểu: hỏi số dư lại ra hướng dẫn phạt hủy kèo. */
    @ParameterizedTest @ValueSource(strings = {"Tôi còn bao nhiêu xu?", "Tôi còn bao nhiêu TimeCoin?", "số xu hiện có", "Ví còn bao nhiêu", "xem ví", "Tôi đang ký quỹ bao nhiêu"})
    void f10_29_xuIsTimeCoin(String question) {
        learn(question);
        bot.ask(me, question, null, 0);
        verify(data).wallet(me);
    }
    /** "xử lý", "xử phạt", "phân xử" gõ thiếu dấu vẫn không phải là coin. */
    @ParameterizedTest @ValueSource(strings = {"xử lý tranh chấp", "xu ly tranh chap", "xu phat", "phan xu", "xu hướng", "xu thế"})
    void f10_29_notEveryXuIsACoin(String text) { assertFalse(Speller.fold(text).contains("coin"), text); }

    /** F10-30. "cao nhất", "nhiều xu nhất": chữ "nhất" sót lại thành từ khóa nên trợ lý báo không có việc nào. */
    @ParameterizedTest @CsvSource({"việc giá cao nhất,HIGH", "Tìm việc trả cao nhất,HIGH", "việc nào trả nhiều xu nhất,HIGH", "tìm việc lương cao,HIGH", "việc nào giá thấp nhất,CHEAP"})
    void f10_30_theHighestPrice(String question, String order) {
        var search = searched(question);
        assertEquals(order, search.order(), question);
        assertFalse(search.words().contains("nhat"), search.words());
    }

    /** F10-31. "việc dưới 50 xu" ra hướng dẫn nhận 50 coin chào mừng, vì câu không có chữ "tìm". */
    @Test void f10_31_aPriceIsEnoughToLookForWork() { assertEquals(49, searched("việc dưới 50 xu").max()); }
}
