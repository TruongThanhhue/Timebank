package vn.edu.timebank.desktop;

import java.awt.Component;
import java.awt.Container;
import java.awt.Window;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.desktop.f01.ForgotPasswordForm;
import vn.edu.timebank.desktop.f01.VerifyEmailForm;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/** Exercises the generated controls, with no live network and no real accounts. */
@EnabledIfSystemProperty(named="timebank.desktop.test", matches="true")
class OtpFormTest {
    private static final String EMAIL = "student@example.test";
    private static Stream<Component> tree(Component c) {
        return c instanceof Container root
                ? Stream.concat(Stream.of(c), Arrays.stream(root.getComponents()).flatMap(OtpFormTest::tree))
                : Stream.of(c);
    }
    private static JButton button(JDialog d, String name) {
        return tree(d).filter(c -> c instanceof JButton b && name.equals(b.getText()))
                .map(JButton.class::cast).findFirst().orElseThrow();
    }
    private static JTextField[] fields(JDialog d) {
        return tree(d).filter(JTextField.class::isInstance).map(JTextField.class::cast).toArray(JTextField[]::new);
    }
    private static void await(java.util.function.BooleanSupplier ok) throws Exception {
        for (int i=0; i<150; i++) {
            var done = new AtomicReference<Boolean>();
            SwingUtilities.invokeAndWait(() -> done.set(ok.getAsBoolean()));
            if (done.get()) return;
            Thread.sleep(40);
        }
        fail("Timed out waiting for Swing");
    }
    private static void assertOtpInput(JTextField otp) {
        otp.setText("123x");
        assertEquals("", otp.getText());
        otp.setText("001234");
        otp.setCaretPosition(6);
        otp.replaceSelection("7");
        assertEquals("001234", otp.getText());
    }
    @Test void enterCodesWithoutOpeningTheBrowser() throws Exception {
        var api = mock(Api.class);
        when(api.memberId()).thenReturn("test-user");
        var current = new AtomicReference<JDialog>();
        var owner = new AtomicReference<JFrame>();
        var dismiss = new Timer(60, e -> {
            var dialog = current.get();
            if (dialog != null) for (Window child : dialog.getOwnedWindows())
                if (child.isShowing() && tree(child).anyMatch(JOptionPane.class::isInstance)) child.dispose();
        });
        try {
            SwingUtilities.invokeAndWait(() -> {
                Style.setup();
                owner.set(new JFrame());
                dismiss.start();
                var dialog = new VerifyEmailForm(owner.get(), api, EMAIL, false, true);
                current.set(dialog);
                assertFalse(fields(dialog)[0].isEditable());
                assertFalse(button(dialog,"Gửi lại (60s)").isEnabled());
                assertOtpInput(fields(dialog)[1]);
                button(dialog,"Xác minh").doClick();
            });
            await(() -> !current.get().isDisplayable());
            verify(api).post("/auth/email/verify", Api.body("email",EMAIL,"otp","001234"));
            SwingUtilities.invokeAndWait(() -> {
                var dialog = new VerifyEmailForm(owner.get(), api, EMAIL, true, false);
                current.set(dialog);
                button(dialog,"Gửi lại OTP").doClick();
            });
            await(() -> tree(current.get()).anyMatch(c -> c instanceof JButton b && !b.isEnabled()));
            verify(api).post("/account/email/resend",null);
            SwingUtilities.invokeAndWait(() -> {
                assertOtpInput(fields(current.get())[1]);
                button(current.get(),"Xác nhận đổi").doClick();
            });
            await(() -> !current.get().isDisplayable());
            verify(api).post("/account/email/confirm",Api.body("otp","001234"));
            SwingUtilities.invokeAndWait(() -> {
                var dialog = new ForgotPasswordForm(owner.get(), api, EMAIL);
                current.set(dialog);
                button(dialog,"Gửi mã OTP").doClick();
            });
            await(() -> tree(current.get()).anyMatch(c -> c instanceof JButton b && !b.isEnabled()));
            verify(api).post("/auth/password/forgot",Api.body("email",EMAIL));
            SwingUtilities.invokeAndWait(() -> {
                var inputs = fields(current.get());
                assertOtpInput(inputs[1]);
                inputs[2].setText("NewPassword234");
                inputs[3].setText("NewPassword234");
                button(current.get(),"Đổi mật khẩu").doClick();
            });
            await(() -> !current.get().isDisplayable());
            verify(api).post("/auth/password/reset",Api.body("email",EMAIL,"otp","001234","password","NewPassword234"));
        } finally {
            SwingUtilities.invokeAndWait(() -> {
                dismiss.stop();
                if (current.get()!=null) current.get().dispose();
                if (owner.get()!=null) owner.get().dispose();
            });
        }
    }
}
