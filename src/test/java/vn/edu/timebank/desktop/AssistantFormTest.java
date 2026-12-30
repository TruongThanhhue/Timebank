package vn.edu.timebank.desktop;

import java.awt.Component;
import java.awt.Container;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import javax.swing.*;
import javax.swing.event.HyperlinkEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.desktop.f10.AssistantForm;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Khung chat F10 chạy với Api giả: không cần máy chủ, không cần khóa AI. */
@EnabledIfSystemProperty(named = "timebank.desktop.test", matches = "true")
class AssistantFormTest {
    private static final String WALLET = """
            {"answer":"Ví của bạn có 50 coin.","cards":[{"kind":"WALLET","id":"","title":"Kí quỹ & Ví","note":"Xem sao kê"}],
             "ai":false,"threadId":"t1","revision":1,"filters":[],"more":false,"status":"OK"}""";
    private static final String JOBS = """
            {"answer":"Tin đang tuyển phù hợp với bạn.","cards":[{"kind":"JOBS","id":"j1","title":"Ôn Java","note":"30 coin"},{"kind":"JOBS","id":"j2","title":"Dạy Java","note":"40 coin"}],
             "ai":false,"threadId":"t1","revision":2,"filters":["java","Tối đa 49 coin"],"more":true,"status":"OK"}""";
    /** Bản lưu trên máy chủ: lượt hỏi ví đã bị che. */
    private static final String SAVED = """
            {"id":"t1","revision":3,"turns":[{"display":"Tra cứu riêng tư","answer":"Hãy hỏi lại để xem dữ liệu mới nhất.","cards":[],"filters":[]},
             {"display":"Câu hỏi ở máy khác","answer":"Trả lời ở máy khác","cards":[],"filters":[]}]}""";
    private final Api api = mock(Api.class);
    private final AtomicReference<AssistantForm> form = new AtomicReference<>();

    private static Stream<Component> tree(Component c) {
        return c instanceof Container box ? Stream.concat(Stream.of(c), Arrays.stream(box.getComponents()).flatMap(AssistantFormTest::tree)) : Stream.of(c);
    }
    private <T> T part(Class<T> type) { return tree(form.get()).filter(type::isInstance).map(type::cast).findFirst().orElseThrow(); }
    private JButton button(String text) { return tree(form.get()).filter(c -> c instanceof JButton b && text.equals(b.getText())).map(JButton.class::cast).findFirst().orElseThrow(); }
    private String chat() {
        var page = part(JEditorPane.class).getDocument();
        try { return page.getText(0, page.getLength()); } catch (javax.swing.text.BadLocationException e) { throw new AssertionError(e); }
    }
    private void ui(Runnable work) throws Exception { SwingUtilities.invokeAndWait(work); }
    private void await(String text) throws Exception {
        for (int i = 0; i < 100; i++) {
            var seen = new AtomicReference<String>();
            ui(() -> seen.set(chat()));
            if (seen.get().contains(text)) return;
            Thread.sleep(40);
        }
        fail("Khung chat không hiện: " + text);
    }

    @Test void showsTheReplyItselfNotTheMaskedHistory() throws Exception {
        when(api.get("/assistant/threads")).thenReturn(Api.parse("[{\"id\":\"t1\",\"title\":\"Tra cứu riêng tư\",\"revision\":1}]"));
        when(api.get("/assistant/threads/t1")).thenReturn(Api.parse(SAVED));
        when(api.post("/assistant", Api.body("question", "tôi còn bao nhiêu xu", "threadId", null, "revision", null))).thenReturn(Api.parse(WALLET));
        when(api.post("/assistant", Api.body("question", "Tìm người dạy Java", "threadId", "t1", "revision", 1))).thenReturn(Api.parse(JOBS));
        when(api.post("/assistant", Api.body("question", "Bỏ lọc giá", "threadId", "t1", "revision", 2))).thenThrow(new Api.ApiException(409, "Hội thoại vừa có câu mới ở nơi khác."));
        var closer = new Timer(60, e -> {                       // đóng hộp thoại báo lỗi 409
            for (var w : java.awt.Window.getWindows()) if (w instanceof JDialog d && d.isShowing()) d.dispose();
        });
        try {
            ui(() -> {
                Style.setup();
                form.set(new AssistantForm(api));
                closer.start();
                part(JTextField.class).setText("tôi còn bao nhiêu xu");
                button("Hỏi").doClick();
            });
            await("Ví của bạn có 50 coin.");
            ui(() -> {
                assertEquals(1, part(JTable.class).getRowCount());
                assertEquals("", part(JTextField.class).getText());
                var chat = part(JEditorPane.class);                         // bấm câu gợi ý trong khung chat
                chat.fireHyperlinkUpdate(new HyperlinkEvent(chat, HyperlinkEvent.EventType.ACTIVATED, null, "Tìm người dạy Java"));
            });
            await("Tối đa 49 coin ×");
            verify(api, never()).get("/assistant/threads/t1");              // không đọc lại bản đã che
            ui(() -> {
                assertTrue(chat().contains("Ví của bạn có 50 coin."));
                assertTrue(chat().contains("Xem thêm"));
                assertEquals(2, part(JTable.class).getRowCount());
                var chat = part(JEditorPane.class);
                chat.fireHyperlinkUpdate(new HyperlinkEvent(chat, HyperlinkEvent.EventType.ACTIVATED, null, "Bỏ lọc giá"));
            });
            await("Trả lời ở máy khác");                                   // cuộc bị hỏi ở nơi khác thì đọc lại, câu vừa gõ còn nguyên
            ui(() -> {
                assertEquals("Bỏ lọc giá", part(JTextField.class).getText());
                assertTrue(button("Hỏi").isEnabled());
            });
        } finally {
            ui(closer::stop);
        }
    }
}
