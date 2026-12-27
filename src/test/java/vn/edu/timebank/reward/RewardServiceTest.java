package vn.edu.timebank.reward;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import vn.edu.timebank.reward.application.port.in.RewardUseCase.NewReward;
import vn.edu.timebank.reward.application.port.out.RewardRepository;
import vn.edu.timebank.reward.application.service.RewardService;
import vn.edu.timebank.reward.domain.Reward;
import vn.edu.timebank.shared.domain.DomainException;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** F05 không cần database: kiểm tra dữ liệu quản trị viên nhập và cách service gọi cổng ra. */
class RewardServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-27T05:00:00Z"), LATER = NOW.plusSeconds(86400);
    private static final UUID ID = UUID.randomUUID(), ADMIN = UUID.randomUUID();
    private final RewardRepository store = mock(RewardRepository.class);
    private final RewardService service = new RewardService(store, Clock.fixed(NOW, ZoneOffset.UTC));

    private static void refused(String code, Runnable action) {
        assertEquals(code, assertThrows(DomainException.class, action::run).code());
    }

    static Stream<Arguments> badRewards() {
        return Stream.of(
                arguments("INVALID_NAME", null, "", 10L, 5, 1, null),
                arguments("INVALID_NAME", " \u3164\u200B ", "", 10L, 5, 1, null),              // không có chữ nào nhìn thấy
                arguments("INVALID_NAME", "Voucher \u202Egnud", "", 10L, 5, 1, null),          // ký tự đảo chiều chữ
                arguments("INVALID_NAME", "ă".repeat(121), "", 10L, 5, 1, null),
                arguments("INVALID_DESCRIPTION", "Quà", "đ".repeat(501), 10L, 5, 1, null),
                arguments("INVALID_COST", "Quà", "", 0L, 5, 1, null),
                arguments("INVALID_COST", "Quà", "", -10L, 5, 1, null),                        // giá âm là cộng tiền cho người đổi
                arguments("INVALID_COST", "Quà", "", 1_000_001L, 5, 1, null),
                arguments("INVALID_STOCK", "Quà", "", 10L, 0, 1, null),
                arguments("INVALID_STOCK", "Quà", "", 10L, 1_000_001, 1, null),
                arguments("INVALID_LIMIT", "Quà", "", 10L, 5, 0, null),
                arguments("INVALID_LIMIT", "Quà", "", 10L, 5, 101, null),
                arguments("INVALID_EXPIRY", "Quà", "", 10L, 5, 1, NOW),                        // đúng lúc này là đã hết hạn
                arguments("INVALID_EXPIRY", "Quà", "", 10L, 5, 1, Instant.parse("+292278994-08-17T00:00:00Z")));
    }

    @ParameterizedTest @MethodSource("badRewards")
    void add_withOneBadField_isRefusedAndNothingIsSaved(String code, String name, String description, long cost, int stock,
                                                        int perMember, Instant expires) {
        refused(code, () -> service.add(new NewReward(name, description, cost, stock, perMember, expires)));
        verifyNoInteractions(store);
    }

    @Test void add_withTheLargestAllowedValues_isSavedTrimmed() {
        var saved = ArgumentCaptor.forClass(Reward.class);
        when(store.add(saved.capture())).thenReturn(ID);
        String emoji = "🎁".repeat(120); // 120 ký tự nhưng 240 đơn vị UTF-16
        assertEquals(ID, service.add(new NewReward(" " + emoji + " ", null, 1_000_000, 1_000_000, 100, LATER)));
        assertEquals(new Reward(emoji, "", 1_000_000, 1_000_000, 100, LATER), saved.getValue());
    }

    @Test void addStock_outsideTheLimit_isRefused() {
        for (int more : new int[] {0, -1, Integer.MIN_VALUE, 1_000_001, Integer.MAX_VALUE})
            refused("INVALID_STOCK", () -> service.addStock(ID, more));
        verifyNoInteractions(store);
        refused("STOCK_REJECTED", () -> service.addStock(ID, 1)); // cổng ra báo không cập nhật được dòng nào
    }

    @ParameterizedTest @ValueSource(strings = {"a1b2c3d4e5", " A1B2-C3D4-E5 ", "A1B2C3D4E5\n"})
    void vouchers_whenTheCodeIsTypedDifferently_findsTheSameOne(String typed) {
        service.vouchers(typed);
        verify(store).vouchers("A1B2C3D4E5");
    }

    @Test void use_voucherThatIsNoLongerWaiting_isRefused() {
        refused("VOUCHER_CLOSED", () -> service.use(ADMIN, ID));
        when(store.use(ADMIN, ID)).thenReturn(true);
        service.use(ADMIN, ID);
    }

    @ParameterizedTest @ValueSource(strings = {"", "         ", "Hết hàng", "\u3164\u3164\u3164\u3164\u3164\u3164\u3164\u3164\u3164\u3164"})
    void cancel_withoutAReadableReason_isRefused(String reason) {
        refused("INVALID_REASON", () -> service.cancel(ID, ADMIN, ID, reason));
        refused("INVALID_REASON", () -> service.cancel(ID, ADMIN, ID, null));
        refused("INVALID_REASON", () -> service.cancel(ID, ADMIN, ID, "a".repeat(501)));
        verify(store, never()).cancel(any(), any(), any(), any());
    }
}
