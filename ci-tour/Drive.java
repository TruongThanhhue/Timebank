import java.awt.*; import java.awt.image.BufferedImage; import java.io.File; import java.lang.reflect.*; import java.util.*; import java.util.List; import java.util.concurrent.*;
import javax.swing.*; import vn.edu.timebank.desktop.*;
/** Điều khiển form thật: bấm nút, điền ô, chụp ảnh. */
public class Drive {
    static int errors;
    static File shots = new File(System.getProperty("shots", "/tmp/w/shots"));
    static <T> T ui(Callable<T> c) { try { if (EventQueue.isDispatchThread()) return c.call(); var f = new FutureTask<>(c); EventQueue.invokeLater(f); return f.get(20, TimeUnit.SECONDS); } catch (ExecutionException e) { throw new RuntimeException(e.getCause()); } catch (Exception e) { throw new RuntimeException(e); } }
    static Object field(Object o, String n) { for (Class<?> c = o.getClass(); c != null; c = c.getSuperclass()) try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException e) {} catch (Exception e) { throw new RuntimeException(e); } return null; }
    static List<Window> windows() { var l = new ArrayList<Window>(); for (Window w : Window.getWindows()) if (w.isShowing() && (w instanceof JFrame || w instanceof JDialog)) l.add(w); return l; }
    static MainForm main; // cửa sổ đang điều khiển
    /** Cửa sổ trên cùng của main (hộp thoại sâu nhất). */
    static Window top() { return ui(() -> { Window w = main; if (w == null) { var l = windows(); w = l.isEmpty() ? null : l.get(0); }
        boolean go = w != null; while (go) { go = false; for (Window o : w.getOwnedWindows()) if (o.isShowing() && o instanceof JDialog) { w = o; go = true; } } return w; }); }
    static JOptionPane pane(Container c) { for (Component x : c.getComponents()) { if (x instanceof JOptionPane p) return p; if (x instanceof Container k) { var p = pane(k); if (p != null) return p; } } return null; }
    static JFileChooser chooser(Container c) { for (Component x : c.getComponents()) { if (x instanceof JFileChooser p) return p; if (x instanceof Container k) { var p = chooser(k); if (p != null) return p; } } return null; }
    static Object form(String f) { Window t = top(); if (t.getClass() == JDialog.class && ui(() -> pane((JDialog) t)) != null) { bad("hộp thoại chưa mong đợi:"); msg(null); return form(f); } if (t instanceof MainForm m) { Object x = ((JScrollPane) field(m, "scrPage")).getViewport().getView(); if (field(x, f) != null) return x; } if (field(t, f) != null) return t; throw new RuntimeException("Không có " + f + " trong " + t.getClass().getSimpleName()); }
    @SuppressWarnings("unchecked") static <T> T c(String f) { return (T) field(form(f), f); }
    static void idle() { long end = System.currentTimeMillis() + Long.getLong("cho", 25000); int calm = 0; while (System.currentTimeMillis() < end && calm < 3) { sleep(60);
        boolean busy = ui(() -> { for (Window w : windows()) { var r = SwingUtilities.getRootPane(w instanceof JFrame f ? f.getContentPane() : ((JDialog) w).getContentPane()); var g = (JComponent) r.getGlassPane(); Object n = g.getClientProperty("waiting"); if (n != null && (Integer) n > 0 && pane2(w) == null) return true; } return false; }); calm = busy ? 0 : calm + 1; } if (calm < 3) System.out.println("  !! CHỜ QUÁ LÂU"); }
    static JOptionPane pane2(Window w) { for (Window o : w.getOwnedWindows()) if (o.isShowing()) return new JOptionPane(); return null; }
    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) {} }
    static void click(String f) { AbstractButton b = c(f); if (!ui(b::isShowing)) { bad("nút " + f + " đang ẩn"); return; } if (!ui(b::isEnabled)) { bad("nút " + f + " đang tắt"); return; } EventQueue.invokeLater(b::doClick); sleep(120); idle(); }
    static void bad(String s) { errors++; System.out.println("  !! " + s); }
    static void type(String f, String v) { var t = Drive.<javax.swing.text.JTextComponent>c(f); ui(() -> { t.setText(v); return 0; }); }
    static void spin(String f, Object v) { JSpinner s = c(f); ui(() -> { s.setValue(v); return 0; }); }
    static void tick(String f, boolean v) { JCheckBox b = c(f); ui(() -> { if (b.isSelected() != v) b.setSelected(v); return 0; }); }
    static void pick(String f, String code) { JComboBox<Ui.Item> b = c(f); ui(() -> { for (int i = 0; i < b.getItemCount(); i++) if (b.getItemAt(i).code().equals(code)) { int k = i; EventQueue.invokeLater(() -> b.setSelectedIndex(k)); return 0; } bad("không có lựa chọn " + code + " trong " + f); return 0; }); sleep(100); idle(); }
    static int rows(String f) { JTable t = c(f); return ui(t::getRowCount); }
    static void row(String f, int i) { JTable t = c(f); ui(() -> { if (i < t.getRowCount()) t.setRowSelectionInterval(i, i); else bad("bảng " + f + " chỉ có " + t.getRowCount() + " dòng"); return 0; }); sleep(100); idle(); }
    /** Chọn dòng có chữ này. */
    static boolean find(String f, String text) { JTable t = c(f); int k = ui(() -> { for (int i = 0; i < t.getRowCount(); i++) for (int j = 0; j < t.getColumnCount(); j++) if (String.valueOf(t.getValueAt(i, j)).contains(text)) return i; return -1; }); if (k < 0) { bad("bảng " + f + " không có " + text); return false; } row(f, k); return true; }
    static String cell(String f, int i, int j) { JTable t = c(f); return ui(() -> i < t.getRowCount() ? String.valueOf(t.getValueAt(i, j)) : "(trống)"); }
    /** Đọc hộp thông báo đang mở rồi bấm OK hoặc điền chữ. */
    static String msg(String answer) { for (int i = 0; i < 30; i++) { Window t = top(); if (t instanceof JDialog d) { var p = ui(() -> pane(d)); if (p != null) { String m = ui(() -> p.getMessage() instanceof JLabel l ? "[ảnh " + (l.getIcon() == null ? "trống" : l.getIcon().getIconWidth() + "x" + l.getIcon().getIconHeight()) + "]" : String.valueOf(p.getMessage())); int type = p.getMessageType();
        System.out.println("     hộp thoại" + (type == 0 ? " LỖI" : "") + ": " + m.replace("\n", " / ")); EventQueue.invokeLater(() -> { if (answer != null && p.getWantsInput()) { p.setInputValue(answer); p.setValue(JOptionPane.OK_OPTION); } else p.setValue(answer == null || !answer.equals("NO") ? JOptionPane.OK_OPTION : JOptionPane.CANCEL_OPTION); }); sleep(150); idle(); return (type == 0 ? "LỖI: " : "") + m; } } sleep(50); } bad("không thấy hộp thoại nào"); return ""; }
    static void ok() { String m = msg(null); if (m.startsWith("LỖI")) bad(m); }
    static void file(String path) { for (int i = 0; i < 40; i++) { Window t = top(); if (t instanceof JDialog d) { var p = ui(() -> chooser(d)); if (p != null) { EventQueue.invokeLater(() -> { p.setSelectedFile(new File(path)); p.approveSelection(); }); sleep(200); idle(); return; } } sleep(50); } bad("không thấy hộp chọn tệp"); }
    static void close() { Window t = top(); if (t != main) { EventQueue.invokeLater(t::dispose); sleep(150); idle(); } }
    /** Tìm chữ bị cắt: nhãn, nút hẹp hơn chữ của nó, tiêu đề cột bị cắt. */
    static void cut(Container c, String name) { for (Component x : c.getComponents()) { if (!x.isShowing()) continue;
        if ((x instanceof JLabel l && l.getText() != null && !l.getText().isBlank() || x instanceof AbstractButton b && b.getText() != null && !b.getText().isBlank() || x instanceof JSpinner) && x.getPreferredSize().width > x.getWidth() + 1) System.out.println("CAT " + name + " | " + (x instanceof JLabel l ? l.getText() : x instanceof AbstractButton b ? b.getText() : "spinner") + " | cần " + x.getPreferredSize().width + " có " + x.getWidth());
        if (x instanceof JTable t) { for (int i = 0; i < t.getColumnCount(); i++) { int need = t.getFontMetrics(t.getTableHeader().getFont()).stringWidth(t.getColumnName(i)) + 8, has = t.getColumnModel().getColumn(i).getWidth(); if (need > has) System.out.println("CAT " + name + " | cột " + t.getColumnName(i) + " | cần " + need + " có " + has); } }
        if (x.getX() + x.getWidth() > c.getWidth() + 2 && !(c instanceof JViewport)) System.out.println("TRAN " + name + " | " + x.getClass().getSimpleName() + " " + x.getX() + "+" + x.getWidth() + " > " + c.getWidth());
        if (x instanceof Container k && !(x instanceof JSpinner) && !(x instanceof JComboBox)) cut(k, name); } }
    static void shot(String name) { Window t = top(); idle(); ui(() -> { cut(t, name + " " + t.getClass().getSimpleName()); double k = Double.parseDouble(System.getProperty("k","1.5")); var i = new BufferedImage((int)(t.getWidth()*k), (int)(t.getHeight()*k), 1); var g = i.createGraphics(); g.scale(k,k); t.printAll(g); javax.imageio.ImageIO.write(i, "png", new File(shots, name + ".png")); return 0; }); }
    static void login(String email) { var f = ui(() -> { var l = new vn.edu.timebank.desktop.f01.LoginForm(); l.setVisible(true); return l; }); main = null;
        ui(() -> { ((JTextField) field(f, "txtEmail")).setText(email); ((JPasswordField) field(f, "txtPassword")).setText("TrangThai123"); return 0; }); EventQueue.invokeLater(((JButton) field(f, "btnLogin"))::doClick);
        for (int i = 0; i < 100 && main == null; i++) { sleep(100); for (Window w : ui(Drive::windows)) if (w instanceof MainForm m && ((Api) field(m, "api")) == field(f, "api")) main = m; } if (main == null) throw new RuntimeException("Không đăng nhập được " + email); idle(); }
    static void menu(String b) { while (top() != main) close(); JButton x = (JButton) field(main, b); EventQueue.invokeLater(x::doClick); sleep(150); idle(); if (top() != main && ui(() -> top() instanceof JDialog d && pane(d) != null)) { ok(); } }
    static void step(String s) { System.out.println("== " + s); }
    static void check(String what, boolean ok) { if (ok) System.out.println("  ok " + what); else bad("SAI: " + what); }
    static void start() throws Exception { Thread.setDefaultUncaughtExceptionHandler((t, e) -> { e.printStackTrace(); if (t.getName().equals("main")) Runtime.getRuntime().halt(1); });
        var dog = new Thread(() -> { sleep(400000); System.out.println("!! QUÁ GIỜ"); Runtime.getRuntime().halt(2); }); dog.setDaemon(true); dog.start();
        Style.PREF.putBoolean("dark",Boolean.getBoolean("dark")); Style.setup(); shots.mkdirs();
        if (System.getProperty("server") != null) Api.server = System.getProperty("server"); else Api.server = LocalServer.start(); ui(() -> { var keep = new JFrame("giữ"); keep.setSize(1, 1); keep.setVisible(true); return 0; }); }
    static void run(Object... steps) {}
}
