import javax.swing.*; import javax.swing.event.HyperlinkEvent; import java.awt.*; import java.awt.event.*;
/** Trợ lý trên form Swing, hỏi như người dùng: gõ câu, bấm liên kết trong khung chat, mở thẻ, đổi cuộc, xóa cuộc. */
public class H extends Drive {
    static String chat() { JEditorPane t = c("txtChat"); return ui(() -> t.getDocument().getText(0, t.getDocument().getLength())).replace('\u00a0', ' '); }
    /** Phần của lượt cuối. */
    static String last() { String t = chat().strip(); int i = t.lastIndexOf("\nBạn "); return t.substring(Math.max(0, i)).strip().replace("\n", " | "); }
    static void show() { System.out.println("    " + last() + "\n    THẺ " + rows("tblCards") + (rows("tblCards") > 0 ? " " + cell("tblCards", 0, 0) + " | " + cell("tblCards", 0, 1) : "")); }
    static void ask(String q) { System.out.println("  GÕ " + q); type("txtQuestion", q); click("btnAsk"); sleep(250); idle(); show(); }
    /** Bấm chuột thật vào chữ của liên kết cuối cùng có chữ này. */
    static void press(String text) { System.out.println("  BẤM [" + text + "]"); JEditorPane t = c("txtChat"); String all = ui(() -> t.getDocument().getText(0, t.getDocument().getLength())).replace('\u00a0', ' '); int i = all.lastIndexOf(text); if (i < 0) { bad("không có liên kết " + text); return; }
        ui(() -> { var r = t.modelToView2D(i + 1).getBounds(); t.scrollRectToVisible(r); int x = r.x + 2, y = r.y + r.height / 2; long now = System.currentTimeMillis(); if (!t.getVisibleRect().contains(x, y)) bad("liên kết nằm ngoài khung: " + text);
            t.dispatchEvent(new MouseEvent(t, MouseEvent.MOUSE_MOVED, now, 0, x, y, 0, false)); String hand = t.getCursor().getName(); if (!hand.startsWith("Hand")) System.out.println("    con trỏ " + hand);
            for (int id : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED, MouseEvent.MOUSE_CLICKED}) t.dispatchEvent(new MouseEvent(t, id, now, id == MouseEvent.MOUSE_PRESSED ? InputEvent.BUTTON1_DOWN_MASK : 0, x, y, 1, false, MouseEvent.BUTTON1)); return 0; }); sleep(250); idle(); show(); }
    static boolean has(String... parts) { String l = last(); for (String p : parts) if (!l.contains(p)) return false; return true; }
    static void minute() { System.out.println("  (nghỉ 61 giây vì máy chủ giới hạn 10 câu mỗi phút)"); sleep(61000); }
    public static void main(String[] a) throws Exception { start(); login("nam@demo.test"); menu("btnAssistant"); shot("h0"); show();
        step("Hỏi số liệu của chính mình ở cuộc mới"); press("Ví của tôi"); check("thấy số dư, không bị che", has("Ví của bạn có 50 coin") && !chat().contains("Hãy hỏi lại")); check("có thẻ dẫn tới ví", rows("tblCards") == 1); shot("h1");
        ask("Hợp đồng của tôi"); check("thấy hợp đồng", !chat().contains("Hãy hỏi lại")); press("Quà nào đổi được?"); check("thấy quà", has("đủ đổi") && rows("tblCards") > 0); check("ba câu trước vẫn còn", chat().contains("Ví của bạn có 50 coin"));
        ask("tôi còn bao nhiêu xu"); check("hiểu chữ xu", has("Ví của bạn có 50 coin")); ask("việc nào trả nhiều xu nhất"); check("giá cao xếp trước", has("Giá giảm dần ×") && cell("tblCards", 0, 1).contains("100 coin")); shot("h9"); minute();
        step("Bộ lọc"); ask("Tìm việc theo lịch rảnh từ 2 coin trở lên"); check("có Ôn Java OOP cuối kỳ", cell("tblCards", 0, 0).contains("Ôn Java")); check("có thẻ lọc", has("Từ 2 coin ×", "Rảnh trọn ca ×")); shot("h2");
        ask("Chỉ từ 19h đến 20h"); check("thẻ giờ", has("19:00–20:00 ×")); ask("Ký quỹ là gì?"); press("Tìm việc theo lịch rảnh"); ask("Chỉ online"); check("lọc online", has("Trực tuyến ×")); press("Trực tuyến ×"); check("đã gỡ hình thức", !has("Trực tuyến ×") && has("Rảnh trọn ca ×"));
        minute(); press("Rảnh trọn ca ×"); check("đã gỡ lịch, còn trang sau", !has("Rảnh trọn ca ×") && has("Xem thêm")); String one = cell("tblCards", 0, 0); press("Xem thêm"); check("trang 2 khác trang 1", !one.equals(cell("tblCards", 0, 0))); press("Giá thấp"); check("xếp giá", has("Giá tăng dần ×")); press("Giá tăng dần ×"); check("bỏ xếp giá", !has("Giá tăng dần ×")); shot("h3");
        step("Người dạy"); press("Rẻ hơn"); ask("Tìm người dạy Java theo lịch của cả hai"); check("có Hà", cell("tblCards", 0, 0).contains("Hà")); press("Thử lại"); check("thử lại vẫn có Hà", cell("tblCards", 0, 0).contains("Hà")); shot("h4");
        row("tblCards", 0); click("btnOpen"); System.out.println("    mở " + top().getClass().getSimpleName()); shot("h5"); close();
        minute(); step("Mở thẻ"); ask("làm sao mở tranh chấp"); row("tblCards", 0); EventQueue.invokeLater(((JButton) c("btnOpen"))::doClick); sleep(400); shot("h6"); ok();
        ask("tổng thống Mỹ là ai"); check("ngoài phạm vi", has("chưa có dữ liệu") && rows("tblCards") == 0); shot("h7");
        step("Mở lại cuộc cũ"); JComboBox<?> b = c("cboThread"); int n = ui(b::getItemCount); System.out.println("    có " + (n - 1) + " cuộc, đang mở: " + ui(b::getSelectedItem)); click("btnNew"); check("cuộc mới trống", chat().contains("Chào bạn!") && rows("tblCards") == 0); ui(() -> { EventQueue.invokeLater(() -> b.setSelectedIndex(1)); return 0; }); sleep(400); idle(); check("đọc lại được", chat().contains("tổng thống")); check("số dư đã che trong bản lưu", !chat().contains("Ví của bạn có 50 coin")); shot("h8");
        ask("Ví của tôi"); check("hỏi tiếp trong cuộc cũ thấy số dư", has("Ví của bạn có")); row("tblCards", 0); click("btnOpen"); System.out.println("    mở trang " + ((JScrollPane) field(main, "scrPage")).getViewport().getView().getClass().getSimpleName());
        menu("btnAssistant"); ui(() -> { JComboBox<?> k = c("cboThread"); EventQueue.invokeLater(() -> k.setSelectedIndex(1)); return 0; }); sleep(400); idle(); EventQueue.invokeLater(((JButton) c("btnDelete"))::doClick); sleep(300); ok(); idle(); check("đã xóa", ui(((JComboBox<?>) c("cboThread"))::getItemCount) == n - 1);
        System.out.println("LOI: " + errors); System.exit(0); }
}
