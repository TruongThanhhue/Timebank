package vn.edu.timebank.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Image;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.nio.file.Files;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.SpinnerDateModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import vn.edu.timebank.desktop.f01.LoginForm;

/** Các việc lặp lại ở mọi form: gọi máy chủ, đổ bảng, hỏi xác nhận, đổi ngày giờ, đổi mã sang tiếng Việt. */
public final class Ui {
    /** Một dòng trong ô chọn: hiện name, gửi code. */
    public record Item(String code, String name) {
        @Override public String toString() { return name; }
    }

    /** Ô bảng: chữ dài bị cắt thì rê chuột vào để đọc hết. */
    private static final DefaultTableCellRenderer CELL = new DefaultTableCellRenderer() {
        @Override public Component getTableCellRendererComponent(JTable table, Object value, boolean selected, boolean focused, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focused, row, column);
            if (getText().contains("★") || getText().contains("☆"))
                setFont(new java.awt.Font(java.awt.Font.DIALOG, getFont().getStyle(), getFont().getSize()));
            setToolTipText(getText().isEmpty() ? null : getText());
            return this;
        }
    };
    private static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").withZone(ZONE);
    private static final Map<String, String> NAMES = Map.ofEntries(
            Map.entry("ONLINE", "Trực tuyến"), Map.entry("OFFLINE", "Trực tiếp"), Map.entry("EITHER", "Cả hai"),
            Map.entry("OPEN", "Đang nhận đơn"), Map.entry("FULL", "Đã đủ đơn"), Map.entry("EXPIRED", "Hết hạn"), Map.entry("FILLED", "Đã chọn người"),
            Map.entry("CLOSED", "Đã đóng"), Map.entry("SUBMITTED", "Đã gửi"), Map.entry("ACCEPTED", "Được chấp nhận"), Map.entry("REJECTED", "Đã từ chối"),
            Map.entry("WITHDRAWN", "Đã rút"), Map.entry("PENDING", "Đang chờ"), Map.entry("CONFIRMED", "Đã xác nhận"), Map.entry("CANCELLED", "Đã hủy"),
            Map.entry("RESCHEDULE_PENDING", "Chờ đổi giờ"), Map.entry("COMPLETED", "Đã hoàn thành"), Map.entry("COUNTERED", "Đã có đề xuất mới"),
            Map.entry("READY", "Chờ ký quỹ"), Map.entry("HELD", "Đã khóa TimeCoin"), Map.entry("STARTED", "Đang làm"), Map.entry("FROZEN", "Đóng băng do tranh chấp"),
            Map.entry("RELEASED", "Đã giải ngân"), Map.entry("REFUNDED", "Đã hoàn tiền"), Map.entry("RESOLVED", "Đã xử lý"),
            Map.entry("UNDER_REVIEW", "Đang xem xét"), Map.entry("NEED_MORE_INFO", "Cần bổ sung"), Map.entry("REPORT", "Tố cáo"), Map.entry("DISPUTE", "Tranh chấp"),
            Map.entry("NO_SHOW", "Vắng mặt theo lịch hẹn"), Map.entry("HARASSMENT", "Quấy rối, xúc phạm"), Map.entry("FRAUD", "Gian lận"),
            Map.entry("PAYMENT_DISPUTE", "Vấn đề thanh toán"), Map.entry("MISREPRESENTATION", "Thông tin sai lệch"), Map.entry("OTHER", "Vi phạm khác"),
            Map.entry("ISSUED", "Chờ nhận quà"), Map.entry("USED", "Đã nhận quà"), Map.entry("WORKER", "Người làm"), Map.entry("EMPLOYER", "Người thuê"),
            Map.entry("WELCOME", "Quà chào mừng"), Map.entry("HOLD", "Ký quỹ"), Map.entry("PAYOUT", "Giải ngân"), Map.entry("REDEEM", "Đổi quà"),
            Map.entry("REFUND", "Hoàn tiền"), Map.entry("PENALTY", "Phạt hủy kèo"), Map.entry("FINE", "Phạt vi phạm"), Map.entry("FEE", "Phí"),
            Map.entry("REVERSAL", "Đảo giao dịch"), Map.entry("TOPUP", "Nạp xu (cũ)"),
            Map.entry("NEW", "Mới"), Map.entry("DRAFT", "Bản nháp"), Map.entry("RETURNED", "Cần chỉnh sửa"), Map.entry("APPROVED", "Đã duyệt"),
            Map.entry("UNISSUED", "Chờ cấp chứng thực"), Map.entry("ACTIVE", "Đang hoạt động"), Map.entry("SUSPENDED", "Đang đình chỉ"), Map.entry("REVOKED", "Đã thu hồi"),
            Map.entry("LOCKED", "Bị khóa"), Map.entry("ACKNOWLEDGED", "Đã xem"), Map.entry("HANDLED", "Đã xử lý"), Map.entry("DISMISSED", "Đã bỏ qua"),
            Map.entry("PAIR", "Thuê qua lại"), Map.entry("REPEAT", "Thuê một chiều từ 10 lần"), Map.entry("RING", "Vòng tròn ba người"),
            Map.entry("FUNNEL", "Nhiều người dồn xu cho một người"), Map.entry("CLONE", "Chung hộp thư"));

    private Ui() {}

    // ---------- Gọi máy chủ ----------
    /** Chạy work ở luồng phụ để form không bị đơ, xong thì gọi done ở luồng giao diện. Trong lúc chờ không bấm được gì thêm. */
    public static <T> void run(Component owner, Callable<T> work, Consumer<T> done) {
        run(owner, work, done, error -> {});
    }
    public static <T> void run(Component owner, Callable<T> work, Consumer<T> done, Consumer<Throwable> onFailure) {
        // A page being constructed may not belong to a window yet.
        var root = SwingUtilities.getRootPane(owner);
        if (root != null) block(root, true);
        quiet(work, result -> {
            if (root != null) block(root, false);
            done.accept(result);
        }, error -> {
            if (root != null) block(root, false);
            onFailure.accept(error);
            fail(owner, error);
        });
    }
    /** Một việc gửi lên máy chủ, có thể báo lỗi. */
    public interface Action { void go() throws Exception; }
    /** Gửi một lệnh không cần kết quả trả về, ví dụ act(this, () -> api.post(...), this::load). */
    public static void act(Component owner, Action work, Runnable done) {
        run(owner, () -> { work.go(); return true; }, ok -> done.run());
    }
    /** Như run nhưng không khóa màn hình, dùng cho việc tự làm mới. */
    public static <T> void quiet(Callable<T> work, Consumer<T> done, Consumer<Throwable> failed) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return work.call(); }
            @Override protected void done() {
                T result;
                try { result = get(); }
                catch (Exception e) { failed.accept(e.getCause() == null ? e : e.getCause()); return; }
                done.accept(result);
            }
        }.execute();
    }
    private static void block(javax.swing.JRootPane root, boolean on) {
        var glass = (JComponent) root.getGlassPane();
        if (glass.getMouseListeners().length == 0) glass.addMouseListener(new MouseAdapter() {}); // nuốt mọi cú bấm trong lúc chờ
        Integer waiting = (Integer) glass.getClientProperty("waiting");
        int now = Math.max(0, (waiting == null ? 0 : waiting) + (on ? 1 : -1));
        glass.putClientProperty("waiting", now);
        glass.setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
        glass.setVisible(now > 0);
    }
    private static void fail(Component owner, Throwable error) {
        if (!(error instanceof java.io.IOException)) error.printStackTrace(); // lỗi lập trình thì in ra cửa sổ Output của NetBeans
        JOptionPane.showMessageDialog(owner, error.getMessage(), "TimeBank", JOptionPane.ERROR_MESSAGE);
        var main = MainForm.of(owner);
        if (error instanceof Api.ApiException e && e.status == 401 && main != null) {
            main.dispose();
            new LoginForm().setVisible(true);
        }
    }

    // ---------- Hộp thoại và tệp ----------
    public static Window window(Component c) { return c instanceof Window w ? w : SwingUtilities.getWindowAncestor(c); }
    /** Đặt hộp thoại giữa cửa sổ gọi nó, bấm Esc để đóng. */
    public static void place(JDialog dialog, Component owner) {
        Style.polish(dialog.getContentPane());
        var bounds=java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        if (dialog.getWidth()>bounds.width || dialog.getHeight()>bounds.height) {
            dialog.setSize(Math.min(dialog.getWidth(),bounds.width),Math.min(dialog.getHeight(),bounds.height));
        }
        dialog.setLocationRelativeTo(owner);
        dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }
    public static void info(Component owner, String text) { JOptionPane.showMessageDialog(owner, text, "TimeBank", JOptionPane.INFORMATION_MESSAGE); }
    public static boolean ask(Component owner, String text) {
        return JOptionPane.showConfirmDialog(owner, text, "Xác nhận", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION;
    }
    /** Trả null khi người dùng bấm Hủy. */
    public static String input(Component owner, String question) { return JOptionPane.showInputDialog(owner, question, "TimeBank", JOptionPane.QUESTION_MESSAGE); }

    public static File chooseFile(Component owner, String kind, String... endings) {
        var chooser = new JFileChooser();
        if (endings.length > 0) chooser.setFileFilter(new FileNameExtensionFilter(kind, endings));
        return chooser.showOpenDialog(owner) == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile() : null;
    }
    public static void saveFile(Component owner, String name, byte[] data) {
        var chooser = new JFileChooser();
        chooser.setSelectedFile(new File(name));
        if (chooser.showSaveDialog(owner) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        if (file.exists() && !ask(owner, "Ghi đè tệp " + file.getName() + "?")) return;
        try {
            Files.write(file.toPath(), data);
            if (ask(owner, "Đã lưu " + file + ".\nMở tệp này luôn?") && Desktop.isDesktopSupported()) Desktop.getDesktop().open(file);
        } catch (Exception e) { fail(owner, e); }
    }

    // ---------- Bảng ----------
    /** Đổ danh sách vào bảng. Mỗi phần tử thành một dòng, tên cột đã đặt sẵn trong form. */
    public static void fill(JTable table, JsonNode rows, Function<JsonNode, Object[]> line) {
        var model = (DefaultTableModel) table.getModel();
        String chosen = selected(table) == null ? null : selected(table).toString();
        table.putClientProperty("rows", null);
        model.setRowCount(0);
        for (JsonNode row : rows) model.addRow(line.apply(row));
        table.putClientProperty("rows", rows);
        table.setDefaultRenderer(Object.class, CELL);
        fit(table);
        for (int i = 0; i < rows.size(); i++) if (rows.get(i).toString().equals(chosen)) table.setRowSelectionInterval(i, i);
    }
    /** Cột nào chữ dài thì được rộng hơn. Thiếu chỗ thì bớt ở cột dài, cột ngắn như ngày giờ giữ nguyên. */
    private static void fit(JTable table) {
        for (int c = 0; c < table.getColumnCount(); c++) {
            int width = table.getFontMetrics(table.getFont()).stringWidth(table.getColumnName(c)) + 20;
            for (int r = 0; r < table.getRowCount(); r++) width = Math.max(width, table.prepareRenderer(table.getCellRenderer(r, c), r, c).getPreferredSize().width + 12);
            var column = table.getColumnModel().getColumn(c);
            column.setMinWidth(Math.min(width, 130));
            column.setPreferredWidth(Math.min(width, 320));
        }
    }
    /** Dòng đang chọn, hoặc null. */
    public static JsonNode selected(JTable table) {
        var rows = (JsonNode) table.getClientProperty("rows");
        int i = table.getSelectedRow();
        return rows == null || i < 0 ? null : rows.get(table.convertRowIndexToModel(i));
    }
    /** Dòng đang chọn. Chưa chọn thì nhắc người dùng và trả null. */
    public static JsonNode need(JTable table) {
        JsonNode row = selected(table);
        if (row == null) info(table, "Hãy chọn một dòng trong bảng trước.");
        return row;
    }
    public static void onSelect(JTable table, Consumer<JsonNode> action) {
        table.getSelectionModel().addListSelectionListener(e -> {
            JsonNode row = selected(table);
            if (!e.getValueIsAdjusting() && row != null) action.accept(row);
        });
    }

    // ---------- Ô chọn, ngày giờ, chữ ----------
    /** options(cbo, "", "Tất cả", "ONLINE", "Trực tuyến"): từng cặp mã và chữ hiện ra. */
    public static void options(JComboBox<Item> box, String... pairs) {
        box.removeAllItems();
        for (int i = 0; i < pairs.length; i += 2) box.addItem(new Item(pairs[i], pairs[i + 1]));
    }
    public static void options(JComboBox<Item> box, JsonNode rows, String code, String name) {
        box.removeAllItems();
        for (JsonNode r : rows) box.addItem(new Item(r.get(code).asText(), text(r.get(name))));
    }
    public static String code(JComboBox<Item> box) { return box.getSelectedItem() == null ? "" : ((Item) box.getSelectedItem()).code(); }
    public static void choose(JComboBox<Item> box, String code) {
        for (int i = 0; i < box.getItemCount(); i++) if (box.getItemAt(i).code().equals(code)) box.setSelectedIndex(i);
    }

    /** Biến JSpinner thành ô chọn ngày giờ. */
    public static void dateTime(JSpinner spinner, Instant value) {
        spinner.setModel(new SpinnerDateModel(Date.from(value), null, null, java.util.Calendar.MINUTE));
        var editor = new JSpinner.DateEditor(spinner, "HH:mm dd/MM/yyyy");
        editor.getFormat().setTimeZone(java.util.TimeZone.getTimeZone(ZONE));
        editor.getTextField().setValue(spinner.getValue()); // hiện lại theo giờ Việt Nam
        spinner.setEditor(editor);
    }
    /** Giờ đang chọn, bỏ giây lẻ. */
    public static Instant instant(JSpinner spinner) { return ((Date) spinner.getValue()).toInstant().truncatedTo(java.time.temporal.ChronoUnit.MINUTES); }
    /** Giờ tròn 15 phút sắp tới, cộng thêm số phút. */
    public static Instant soon(int minutes) {
        long quarter = 900;
        return Instant.ofEpochSecond((Instant.now().getEpochSecond() / quarter + 1) * quarter + minutes * 60L);
    }
    public static int number(JSpinner spinner) { return ((Number) spinner.getValue()).intValue(); }

    /** 2028-12-29 thành 29/12/2028. */
    public static String day(JsonNode value) { return blank(value) ? "" : value.asText().replaceFirst("(\\d+)-(\\d+)-(\\d+)", "$3/$2/$1"); }
    public static String time(JsonNode value) { return blank(value) ? "" : TIME.format(java.time.OffsetDateTime.parse(value.asText()).toInstant()); }
    public static Instant at(JsonNode value) { return blank(value) ? null : java.time.OffsetDateTime.parse(value.asText()).toInstant(); }
    public static boolean blank(JsonNode value) { return value == null || value.isNull() || value.isMissingNode() || value.asText().isEmpty(); }
    /** Swing coi chữ bắt đầu bằng <html> là trang web, nên thêm dấu cách để chữ người khác nhập luôn hiện nguyên văn. */
    public static String text(JsonNode value) { return blank(value) ? "" : value.asText().replaceFirst("(?i)^<html>", " <html>"); }
    /** Đổi mã máy chủ sang tiếng Việt, ví dụ ONLINE thành Trực tuyến. */
    public static String vi(JsonNode code) { return NAMES.getOrDefault(text(code), text(code)); }
    public static String vi(String code) { return NAMES.getOrDefault(code, code); }
    public static String stars(JsonNode value) { return "★".repeat(value.asInt()) + "☆".repeat(5 - value.asInt()); }
    /** Chữ người dùng nhập đưa vào HTML thì phải đổi dấu < & để không thành thẻ. */
    public static String html(String text) { return text.replace("&", "&amp;").replace("<", "&lt;").replace("\n", "<br>"); }
    /** Điều khoản lưu dạng JSON {"Việc": "...", "Giá": 30} thành từng dòng chữ. */
    public static String terms(JsonNode terms) {
        var text = new StringBuilder();
        Api.parse(text(terms)).fields().forEachRemaining(e -> text.append(e.getKey()).append(": ").append(vi(e.getValue())).append('\n'));
        return text.toString();
    }

    /** Hiện ảnh vừa khung w × h và bỏ chữ mẫu của nhãn. Mảng rỗng thì xóa ảnh. */
    public static void image(JLabel label, byte[] data, int w, int h) {
        try {
            var picture = data.length == 0 ? null : ImageIO.read(new ByteArrayInputStream(data));
            if (picture == null) { label.setIcon(null); return; }
            double ratio = Math.min((double) w / picture.getWidth(), (double) h / picture.getHeight());
            label.setIcon(new ImageIcon(picture.getScaledInstance((int) Math.max(1, picture.getWidth() * ratio), (int) Math.max(1, picture.getHeight() * ratio), Image.SCALE_SMOOTH)));
            label.setText(null);
        } catch (Exception e) { label.setIcon(null); }
    }

    public static void showImage(Component owner, String title, byte[] data) {
        var label = new JLabel();
        image(label, data, 900, 600);
        JOptionPane.showMessageDialog(owner, label, title, JOptionPane.PLAIN_MESSAGE);
    }

    /** Đóng cửa sổ cuối cùng thì tắt luôn máy chủ và database. */
    public static void exitWhenLastClosed(Window window) {
        window.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) {
                if (List.of(Window.getWindows()).stream().noneMatch(w -> w.isVisible() && w instanceof java.awt.Frame)) System.exit(0);
            }
        });
    }
}
