package vn.edu.timebank.trust;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.trust.application.port.out.RatingRepository;
import vn.edu.timebank.trust.application.service.RatingService;
import vn.edu.timebank.trust.domain.Rating;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.*;

/** F07 không cần database: nội dung một đánh giá và cách service gọi cổng ra. */
class RatingTest {
    private static final UUID ME = UUID.randomUUID(), ID = UUID.randomUUID();
    private static final String OK = "Làm việc đúng hẹn";
    private final RatingRepository store = mock(RatingRepository.class);
    private final RatingService service = new RatingService(store);

    private static void refused(String code, Runnable action) {
        assertEquals(code, assertThrows(DomainException.class, action::run).code());
    }

    static Stream<Arguments> badRatings() {
        return Stream.of(
                arguments("INVALID_STARS", 0, List.of(), OK),
                arguments("INVALID_STARS", 6, List.of(), OK),
                arguments("INVALID_STARS", Integer.MIN_VALUE, List.of(), OK),
                arguments("INVALID_TAG", 5, List.of("đúng giờ"), OK),
                arguments("INVALID_TAG", 5, List.of("Đúng giờ", "<b>Tự thêm</b>"), OK),
                arguments("INVALID_TAG", 5, Arrays.asList("Đúng giờ", null), OK),
                arguments("INVALID_COMMENT", 5, List.of(), null),
                arguments("INVALID_COMMENT", 5, List.of(), "Tốt lắm ạ"),                       // 9 ký tự
                arguments("INVALID_COMMENT", 5, List.of(), "  Tốt lắm ạ  \n"),                 // khoảng trắng không được tính
                arguments("INVALID_COMMENT", 5, List.of(), "Tốt\n\n\u00A0\u3000\t      nhé"),         // hai chữ và một đống chỗ trống
                arguments("INVALID_COMMENT", 5, List.of(), "ă".repeat(501)),
                arguments("INVALID_COMMENT", 5, List.of(), "\u3164".repeat(20)),               // không có chữ nào nhìn thấy
                arguments("INVALID_COMMENT", 5, List.of(), "Người này tốt \u202Egnud gnohk")); // ký tự đảo chiều chữ
    }

    @ParameterizedTest @MethodSource("badRatings")
    void rate_withOneBadField_isRefusedAndNothingIsSaved(String code, int stars, List<String> tags, String comment) {
        refused(code, () -> service.rate(ME, ID, stars, tags, comment));
        verifyNoInteractions(store);
    }

    @Test void rate_withGoodFields_isSavedOnceWithTagsInOrder() {
        service.rate(ME, ID, 4, List.of("Nhiệt tình", "Đúng giờ", "Nhiệt tình"), "  Làm việc\n\nđúng   hẹn  ");
        verify(store).add(ID, ME, new Rating(4, List.of("Đúng giờ", "Nhiệt tình"), OK));
    }

    @Test void rating_atTheLimits_isAccepted() {
        assertEquals(List.of(), new Rating(1, null, "Đúng 10 từ").tags());
        assertEquals(5, new Rating(5, Rating.TAGS, "😀".repeat(499) + "a").tags().size()); // 500 ký tự, 999 char của Java
    }

    @Test void lists_turnThePageIntoAnOffset() {
        service.sent(ME, 0);
        service.received(ME, 1);
        service.about(ME, 1000);
        verify(store).sent(ME, 0);
        verify(store).received(ME, 20);
        verify(store).about(ME, 20_000);
        service.given(ME, 2);
        verify(store).given(ME, 40);
    }

    @ParameterizedTest @ValueSource(ints = {-1, 1001, Integer.MAX_VALUE, Integer.MIN_VALUE})
    void lists_withABadPage_areRefused(int page) {
        refused("INVALID_PAGE", () -> service.sent(ME, page));
        refused("INVALID_PAGE", () -> service.received(ME, page));
        refused("INVALID_PAGE", () -> service.about(ME, page));
        refused("INVALID_PAGE", () -> service.given(ME, page));
        verifyNoInteractions(store);
    }

    @Test void hide_whenNothingChanged_isNotFound() {
        when(store.hide(ME, ID, true)).thenReturn(false);
        refused("RATING_NOT_FOUND", () -> service.hide(ME, ID, true));
        when(store.hide(ME, ID, false)).thenReturn(true);
        assertDoesNotThrow(() -> service.hide(ME, ID, false));
    }
}
