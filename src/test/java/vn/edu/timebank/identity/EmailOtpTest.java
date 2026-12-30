package vn.edu.timebank.identity;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import vn.edu.timebank.identity.adapter.out.mail.MailAdapter;
import vn.edu.timebank.identity.application.service.AccountService;
import vn.edu.timebank.identity.domain.Member;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.support.AuthFakes;
import vn.edu.timebank.support.InMemoryMembers;
import vn.edu.timebank.support.MutableClock;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailOtpTest {
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-01T00:00:00Z"));
    private final InMemoryMembers store = new InMemoryMembers();
    private final AtomicReference<String> inbox = new AtomicReference<>();
    private final AccountService service = new AccountService(store, store, new AuthFakes.Tokens(),
            (email, otp) -> inbox.set(otp), new AuthFakes.Hasher(), clock);
    private final UUID user = UUID.randomUUID();
    private static final String EMAIL = "one@example.test";

    EmailOtpTest() { store.insert(Member.register(user, EMAIL, "hash:Secret123", clock.instant())); }

    @Test void codeIsScopedAndFiveMistakesRequireResending() {
        service.sendVerification(user);
        String code = inbox.get();
        assertTrue(code.matches("[0-9]{6}"));
        assertEquals(64, store.tokensOf(user).getFirst().tokenHash().length());
        assertThrows(DomainException.class, () -> service.verifyOtp("other@example.test", code));
        assertThrows(DomainException.class, () -> service.verify(code));
        assertThrows(DomainException.class, () -> service.confirmChange(user, code));
        String bad = code.equals("000000") ? "000001" : "000000";
        for (int n=0; n<5; n++) assertThrows(DomainException.class, () -> service.verifyOtp(EMAIL, bad));
        assertEquals("OTP_LIMIT", assertThrows(DomainException.class, () -> service.verifyOtp(EMAIL, code)).code());
        assertFalse(service.status(user).emailVerified());
        assertThrows(DomainException.class, () -> service.sendVerification(user));
        clock.advance(Duration.ofSeconds(60));
        service.sendVerification(user);
        service.verifyOtp(" ONE@example.test ", inbox.get());
        assertTrue(service.status(user).emailVerified());
        assertThrows(DomainException.class, () -> service.verifyOtp(EMAIL, inbox.get()));
    }

    @Test void changeCodeIsSeparateAndRequiresPendingEmail() {
        assertThrows(DomainException.class, () -> service.resendChange(user));
        service.changeEmail(user, "Secret123", "new@example.test");
        assertThrows(DomainException.class, () -> service.verifyOtp(EMAIL, inbox.get()));
        assertThrows(DomainException.class, () -> service.resendChange(user));
        clock.advance(Duration.ofMinutes(5));
        assertThrows(DomainException.class, () -> service.confirmChange(user, inbox.get()));
        assertEquals(EMAIL,service.status(user).email());
        service.resendChange(user);
        service.confirmChange(user,inbox.get());
        assertEquals("new@example.test",service.status(user).email());
        assertNull(service.status(user).newEmail());
    }

    @Test void strictServerAcceptsTheExactSwingRequests() throws Exception {
        var mapper = new com.fasterxml.jackson.databind.ObjectMapper()
                .enable(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_MISSING_CREATOR_PROPERTIES)
                .enable(com.fasterxml.jackson.databind.DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES);
        var auth = mock(vn.edu.timebank.identity.application.port.in.AuthUseCase.class);
        var account = mock(vn.edu.timebank.identity.application.port.in.AccountUseCase.class);
        var http = org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup(
                new vn.edu.timebank.identity.adapter.in.web.AuthController(auth),
                new vn.edu.timebank.identity.adapter.in.web.AccountController(account))
                .setMessageConverters(new org.springframework.http.converter.json.MappingJackson2HttpMessageConverter(mapper))
                .build();
        for (String route : new String[]{"auth/email/verify", "auth/password/reset", "account/email/confirm"}) {
            var data = new java.util.HashMap<String,String>();
            data.put("otp","001245");
            if (route.startsWith("auth")) data.put("email",EMAIL);
            if (route.endsWith("reset")) data.put("password","TestNew123");
            http.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post("/api/v1/" + route)
                    .principal(() -> user.toString()).contentType("application/json").content(mapper.writeValueAsBytes(data)))
                    .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.status().isNoContent());
        }
        verify(auth).resetOtp(EMAIL,"001245","TestNew123");
        verify(account).verifyOtp(EMAIL,"001245");
        verify(account).confirmChange(user,"001245");
    }

    @Test void allThreeMessagesPreserveLeadingZeroesAndOmitLinks() {
        var smtp = mock(JavaMailSender.class);
        var mail = new MailAdapter(smtp, "noreply@example.test");
        mail.sendEmailChange(EMAIL,"001245");
        mail.sendPasswordReset(EMAIL,"001245");
        mail.sendVerification(EMAIL,"001245");
        var messages = org.mockito.ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(smtp, times(3)).send(messages.capture());
        assertEquals(3, messages.getAllValues().stream().map(SimpleMailMessage::getSubject).distinct().count());
        for (var msg : messages.getAllValues()) {
            assertArrayEquals(new String[]{EMAIL}, msg.getTo());
            assertTrue(msg.getText().contains("001245"));
            assertTrue(msg.getText().contains("5 phút"));
            assertFalse(msg.getText().contains("http"));
        }
    }
}
