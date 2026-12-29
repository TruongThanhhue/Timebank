package vn.edu.timebank.desktop;

import java.awt.*;
import java.awt.geom.Path2D;
import javax.swing.Icon;
import javax.swing.UIManager;

/** Biểu tượng vẽ bằng nét vector trên lưới 24 × 24 nên rõ ở mọi tỉ lệ màn hình. color là null thì lấy màu chữ của nút. */
public record Mark(String name, int size, Color color) implements Icon {
    /** Tên có hình vẽ sẵn ở paintIcon. PNG tên khác thì vẫn hiện nguyên PNG. */
    static final java.util.Set<String> NAMES = java.util.Set.of("home", "jobs", "chat", "calendar", "wallet", "gift",
            "user", "settings", "shield", "bell", "spark", "pin", "gps", "plus", "down", "right", "left",
            "edit", "file", "open", "reload", "send", "search", "menu", "time", "coin", "star", "clock", "dot");
    public Mark(String name) { this(name,20,null); }
    public int getIconHeight(){return size;}
    public int getIconWidth(){return size;}
    @Override public void paintIcon(Component c, Graphics g, int x, int y) {
        var a=(Graphics2D)g.create();
        a.translate(x,y); a.scale(size/24d,size/24d);
        a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        a.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,RenderingHints.VALUE_STROKE_PURE);
        a.setStroke(new BasicStroke(2.1f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        a.setColor(!c.isEnabled() ? UIManager.getColor("Button.disabledText") : color!=null ? color : c.getForeground());
        switch (name) {
            case "home" -> {path(a,2,11,12,3,22,11); path(a,5,9,5,21,10,21,10,14,14,14,14,21,19,21,19,9);}
            case "jobs" -> {a.drawRoundRect(2,7,20,14,4,4); path(a,8,7,8,4,16,4,16,7);path(a,2,12,22,12);path(a,12,11,12,14);}
            case "chat" -> {path(a,4,4,20,4,21,5,21,16,20,17,10,17,4,21,4,17,3,16,3,5,4,4);path(a,7,9,17,9);path(a,7,13,13,13);}
            case "calendar" -> {a.drawRoundRect(3,5,18,16,4,4); path(a,3,10,21,10);path(a,8,3,8,7);path(a,16,3,16,7);path(a,8,15,11,18,16,13);}
            case "wallet" -> {a.drawRoundRect(3,6,18,14,4,4);path(a,4,6,16,3,16,6);path(a,21,11,15,11,15,15,21,15);}
            case "gift" -> {a.drawRect(3,8,18,4); a.drawRect(5,12,14,9); path(a,12,8,12,21);a.drawOval(6,2,6,6);a.drawOval(12,2,6,6);}
            case "user" -> {a.drawOval(8,3,8,8);a.drawArc(4,14,16,14,0,180);}
            case "settings" -> {for(int i=0;i<3;i++){int j=5+i*7,k=i==1?15:8;path(a,3,j,k-2,j);path(a,k+2,j,21,j);a.drawOval(k-2,j-2,4,4);}}
            case "shield" -> {path(a,12,2,21,6,20,15,17,19,12,22,7,19,4,15,3,6,12,2);path(a,8,12,11,15,16,9);}
            case "bell" -> {path(a,12,3,12,2);a.drawArc(5,4,14,14,0,180);path(a,5,11,5,14,3,18,21,18,19,14,19,11);a.drawArc(10,19,4,3,180,180);}
            case "spark" -> {path(a,10,4,12,11,19,13,12,15,10,22,8,15,1,13,8,11,10,4);path(a,19,2,19,8);path(a,16,5,22,5);}
            case "pin" -> {a.drawArc(4,2,16,16,-30,240);path(a,5,14,12,22,19,14);a.drawOval(9,7,6,6);}
            case "gps" -> {a.drawOval(4,4,16,16); a.fillOval(9,9,6,6);path(a,12,1,12,5);path(a,12,19,12,23);path(a,1,12,5,12);path(a,19,12,23,12);}
            case "plus" -> {path(a,12,4,12,20);path(a,4,12,20,12);}
            case "down" -> path(a,6,9,12,15,18,9);
            case "right" -> path(a,9,6,15,12,9,18);
            case "left" -> path(a,15,6,9,12,15,18);
            case "edit" -> {path(a,3,21,4,16,16,4,20,8,8,20,3,21);path(a,13,7,17,11);}
            case "file" -> {path(a,14,2,5,2,5,22,19,22,19,7,14,2,14,7,19,7);path(a,9,12,15,12);path(a,9,16,15,16);}
            case "open" -> {path(a,11,5,4,5,4,20,19,20,19,13);path(a,11,13,21,3);path(a,15,3,21,3,21,9);}
            case "reload" -> {a.drawArc(4,4,16,16,45,300);path(a,18,2,18,7,13,7);}
            case "send" -> {path(a,21,3,2,10,10,14,14,22,21,3);path(a,21,3,10,14);}
            case "search" -> {a.drawOval(3,3,13,13);path(a,15,15,21,21);}
            case "menu" -> {path(a,3,6,21,6);path(a,3,12,21,12);path(a,3,18,21,18);}
            case "time" -> {a.drawOval(2,2,20,20);path(a,12,6,12,12,16,14);}
            case "coin" -> {a.drawOval(3,3,18,18);path(a,9,9,15,9);path(a,12,9,12,16);}
            case "star" -> path(a,12,2,15,9,22,10,17,15,18,22,12,18,6,22,7,15,2,10,9,9,12,2);
            case "clock" -> clock(a);
            default -> a.fillOval(9,9,6,6);
        }
        a.dispose();
    }
    /** Đồng hồ ở trang chủ và màn hình đăng nhập, vẽ trên lưới 240 × 240. */
    private static void clock(Graphics2D a) {
        a.scale(0.1,0.1);
        a.setStroke(new BasicStroke(1));
        a.setColor(new Color(0x24505E));
        for(int r : new int[]{95,108,118}) a.drawOval(120-r,120-r,2*r,2*r);
        dot(a,47,45,5,0x86EBD6); dot(a,20,149,7,0x86EBD6); dot(a,205,43,8,0xFFC966);
        dot(a,120,120,83,0x6DD5BC); dot(a,120,120,77,0xF4FFFC);
        for(int i=0;i<60;i++) hand(a,i*6,i%5==0?57:64,i%5==0?68:67,i%5==0?3:1,i%5==0?0x102D38:0x8FC4B6);
        hand(a,301,0,40,9,0x102D38); hand(a,50,0,53,9,0x102D38); hand(a,178,0,55,3,0x087E73);
        dot(a,120,120,6,0x087E73); dot(a,191,190,28,0xFFC966);
        a.setColor(new Color(0x93590F));
        a.fillRect(180,179,24,5); a.fillRect(190,179,5,26);
    }
    private static void dot(Graphics2D g, int x, int y, int r, int color) {
        g.setColor(new Color(color));
        g.fillOval(x-r,y-r,2*r,2*r);
    }
    /** Vạch hoặc kim đồng hồ: góc tính từ số 12, từ bán kính r1 tới r2. */
    private static void hand(Graphics2D g, int degree, int r1, int r2, float width, int color) {
        double x=Math.sin(Math.toRadians(degree)), y=-Math.cos(Math.toRadians(degree));
        g.setColor(new Color(color));
        g.setStroke(new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        g.draw(new java.awt.geom.Line2D.Double(120+r1*x,120+r1*y,120+r2*x,120+r2*y));
    }
    private static void path(Graphics2D g, int... v) {
        var p=new Path2D.Double();
        p.moveTo(v[0],v[1]);
        for(int i=2;i<v.length;i+=2)p.lineTo(v[i],v[i+1]);
        g.draw(p);
    }
}
