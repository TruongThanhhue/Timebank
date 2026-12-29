package vn.edu.timebank.desktop;

import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.FlatDarkLaf;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.util.prefs.Preferences;
import java.util.regex.Pattern;

/** Visual defaults shared by the NetBeans forms and the workspace. */
public final class Style {
    private Style() {}
    public static final Color TEAL = new Color(0x087E73), NAVY = new Color(0x102D38);
    public static Color PAPER, INK, MUTED, LINE, CANVAS, ACCENT, SOFT;
    public static final Preferences PREF = Preferences.userNodeForPackage(Style.class);
    private static final Pattern ICON = Pattern.compile("/desktop/icons/([a-z]+)(?:-([a-z]+))?\\.png$");
    public static void setup() {
        boolean dark = PREF.getBoolean("dark", false);
        PAPER = new Color(dark ? 0x1C2A34 : 0xFFFFFF);
        INK = new Color(dark ? 0xEAF2F5 : 0x172F3C);
        MUTED = new Color(dark ? 0xB3C5CE : 0x536876);
        LINE = new Color(dark ? 0x364752 : 0xDFE8EB);
        CANVAS = new Color(dark ? 0x13202A : 0xF3F7F8);
        SOFT = new Color(dark ? 0x19433F : 0xE1F5F1);
        ACCENT = new Color(dark ? 0x6BE0CB : 0x076F65);
        if (dark) FlatDarkLaf.setup(); else FlatLightLaf.setup();
        UIManager.put("defaultFont", font(14,false));
        UIManager.put("Panel.background", PAPER);
        UIManager.put("Viewport.background", PAPER);
        UIManager.put("ScrollPane.background", PAPER);
        UIManager.put("Label.foreground", INK);
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 10);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("Component.focusColor", ACCENT);
        UIManager.put("Component.borderColor", LINE);
        UIManager.put("Component.minimumHeight", 33);
        UIManager.put("TextComponent.arc", 10);
        UIManager.put("Button.margin", new Insets(5,12,5,12));
        UIManager.put("Button.background", PAPER);
        UIManager.put("Button.foreground", INK);
        UIManager.put("Button.hoverBackground", SOFT);
        UIManager.put("Table.rowHeight", 38);
        UIManager.put("Table.background", PAPER);
        UIManager.put("Table.alternateRowColor", CANVAS);
        UIManager.put("Table.selectionBackground", SOFT);
        UIManager.put("Table.selectionForeground", ACCENT);
        UIManager.put("TableHeader.background", CANVAS);
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("TableHeader.height", 37);
        UIManager.put("TableHeader.font", font(13,true));
        UIManager.put("Table.cellMargins", new Insets(3,9,3,9));
        UIManager.put("ScrollBar.width", 12);
        UIManager.put("PasswordField.showRevealButton", true);
    }
    public static Font font(int size, boolean bold) {
        int scale = PREF.getInt("size", 100);
        return new Font("Segoe UI", bold ? Font.BOLD : Font.PLAIN, Math.round(size*scale/100f));
    }
    public static void openOnDoubleClick(JTable t, JButton button) {
        t.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount()==2 && SwingUtilities.isLeftMouseButton(e) && t.rowAtPoint(e.getPoint())>=0)
                    button.doClick();
            }
        });
        t.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "openRecord");
        t.getActionMap().put("openRecord",new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { button.doClick(); }
        });
    }
    private static Color themed(Color color) {
        if (color==null) return null;
        return switch (color.getRGB() & 0xffffff) {
            case 0xffffff, 0xfbfdfd -> PAPER;
            case 0x172f3c -> INK;
            case 0x536876 -> MUTED;
            case 0x076f65 -> ACCENT;
            case 0xe1f5f1 -> SOFT;
            case 0xf3f7f8 -> CANVAS;
            case 0xdfe8eb -> LINE;
            case 0xa63b32 -> new Color(0xff9d90);
            default -> color;
        };
    }

    /** Tab Design cần ảnh PNG, nhưng PNG 20 px bị phóng to nên mờ ở màn hình 125%, 150%. Khi chạy thì vẽ lại bằng Mark cùng tên. */
    private static Icon sharp(Icon icon) {
        var file=ICON.matcher(icon instanceof ImageIcon image ? String.valueOf(image.getDescription()) : "");
        return file.find() && Mark.NAMES.contains(file.group(1)) ? new Mark(file.group(1),icon.getIconWidth(),"t".equals(file.group(2)) ? ACCENT : null) : icon;
    }

    /** Apply user preferences once. Geometry and light theme are defined in GUI Builder. */
    public static void polish(Container c) {
        if(c instanceof JComponent part) {
            if(Boolean.TRUE.equals(part.getClientProperty("timebank.styled")))return;
            part.putClientProperty("timebank.styled",Boolean.TRUE);
            boolean onNavy=part.getParent()!=null && NAVY.equals(part.getParent().getBackground());
            if (PREF.getBoolean("dark",false) && !onNavy) {
                if(!TEAL.equals(part.getBackground()) && !NAVY.equals(part.getBackground())) part.setForeground(themed(part.getForeground()));
                part.setBackground(themed(part.getBackground()));
            }
            var f=part.getFont();
            if(f!=null && !(f instanceof javax.swing.plaf.UIResource) && PREF.getInt("size",100)!=100)
                part.setFont(font(f.getSize(),f.isBold()));
            if(part instanceof JLabel l) l.setIcon(sharp(l.getIcon()));
            if(part instanceof JButton b) {
                b.setIcon(sharp(b.getIcon()));
                b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                if (TEAL.equals(b.getBackground()))
                    b.putClientProperty("FlatLaf.style", "hoverBackground: #09695f; pressedBackground: #095951; borderWidth: 0");
                else if (!b.isBorderPainted()) b.putClientProperty("JButton.buttonType","borderless");
            } else if(part instanceof JTable table) {
                table.getTableHeader().setReorderingAllowed(false);
                table.setGridColor(LINE);
                table.setSelectionBackground(SOFT);
                table.setSelectionForeground(ACCENT);
            }
        }
        if (c instanceof JScrollPane scroll) {
            scroll.getVerticalScrollBar().setUnitIncrement(20);
            var view=scroll.getViewport().getView();
            if(view instanceof Container nested) polish(nested);
        } else if(c instanceof JPanel || c instanceof JTabbedPane) {
            for(Component child:c.getComponents()) if(child instanceof Container nested) polish(nested);
        }
    }
}
