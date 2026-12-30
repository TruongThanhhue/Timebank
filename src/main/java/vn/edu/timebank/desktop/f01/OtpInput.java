package vn.edu.timebank.desktop.f01;

import javax.swing.JButton;
import javax.swing.JTextField;
import javax.swing.Timer;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import vn.edu.timebank.desktop.Ui;

/** Keep the code as text so that leading zeroes survive typing and pasting. */
final class OtpInput extends DocumentFilter {
    static void bind(JTextField field) {
        ((AbstractDocument)field.getDocument()).setDocumentFilter(new OtpInput());
        field.getAccessibleContext().setAccessibleName("Mã OTP 6 chữ số");
    }

    @Override public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
            throws BadLocationException {
        replace(fb, offset, 0, text, attrs);
    }

    @Override public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
            throws BadLocationException {
        String value = text == null ? "" : text.strip();
        if (value.matches("[0-9]*") && fb.getDocument().getLength() - length + value.length() <= 6)
            fb.replace(offset, length, value, attrs);
    }

    static boolean complete(JTextField field) {
        if (field.getText().length() == 6) return true;
        Ui.info(field, "Vui lòng nhập đủ 6 chữ số trong email.");
        field.requestFocusInWindow();
        return false;
    }

    static void cooldown(JButton send) {
        send.setEnabled(false);
        send.setText("Gửi lại (60s)");
        long start = System.nanoTime();
        var timer = new Timer(1000, event -> {
            long seconds = 60 - (System.nanoTime() - start) / 1_000_000_000L;
            if (seconds <= 0 || !send.isDisplayable()) {
                ((Timer)event.getSource()).stop();
                send.setText("Gửi lại OTP");
                send.setEnabled(true);
            } else send.setText("Gửi lại (" + seconds + "s)");
        });
        timer.start();
    }
}
