import javax.swing.*; import java.awt.*; import java.util.*;
import vn.edu.timebank.desktop.*;
/** Khung chat ở giao diện tối và cỡ chữ lớn (-Ddark=true -Dsize=120), hỏi tiếp trong cuộc cũ rồi mở thẻ ví. */
public class J extends H {
    public static void main(String[] a) throws Exception { Style.PREF.putInt("size", Integer.getInteger("size", 100)); String p = System.getProperty("name", "j");
        try { start(); login(System.getProperty("who", "an@demo.test")); menu("btnAssistant"); ask("Ví của tôi"); check("thấy số dư", has("Ví của bạn có 50 coin")); shot(p + "1"); ask("Tìm việc theo lịch rảnh từ 2 coin trở lên"); check("có thẻ lọc", has("Từ 2 coin ×", "Rảnh trọn ca ×")); ask("làm sao mở tranh chấp"); shot(p + "2"); ask("Tìm người dạy Java"); shot(p + "3"); click("btnService"); shot(p + "4"); close(); click("btnSlot"); shot(p + "5"); close();
            step("Hỏi tiếp trong cuộc cũ"); JComboBox<?> b = c("cboThread"); click("btnNew"); ui(() -> { EventQueue.invokeLater(() -> b.setSelectedIndex(1)); return 0; }); sleep(400); idle(); check("số dư đã che trong bản lưu", chat().contains("Hãy hỏi lại") && !chat().contains("Ví của bạn có 50 coin")); shot(p + "6");
            ask("Ví của tôi"); check("hỏi tiếp trong cuộc cũ thấy số dư", has("Ví của bạn có 50 coin")); row("tblCards", 0); click("btnOpen"); sleep(500); idle(); String page = ((JScrollPane) field(main, "scrPage")).getViewport().getView().getClass().getSimpleName(); check("mở trang ví: " + page, page.equals("StatementForm") || page.equals("EscrowForm")); shot(p + "7");
        } finally { Style.PREF.putInt("size", 100); Style.PREF.putBoolean("dark", false); }
        System.out.println("LOI: " + errors); System.exit(0); }
}
