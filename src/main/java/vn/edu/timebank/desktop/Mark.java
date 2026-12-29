package vn.edu.timebank.desktop;

import java.awt.*;
import java.awt.geom.Path2D;
import javax.swing.Icon;

/** Small vector icons inherit the control's foreground, including keyboard selection. */
public record Mark(String name, int size) implements Icon {
    public Mark(String name) { this(name,19); }
    public int getIconHeight(){return size;}
    public int getIconWidth(){return size;}
    @Override public void paintIcon(Component c, Graphics g, int x, int y) {
        var a=(Graphics2D)g.create();
        a.translate(x,y); a.scale(size/24d,size/24d);
        a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        a.setStroke(new BasicStroke(1.8f,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));
        a.setColor(c.getForeground());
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
            case "search" -> {a.drawOval(3,3,13,13);path(a,15,15,21,21);}
            case "menu" -> {path(a,3,6,21,6);path(a,3,12,21,12);path(a,3,18,21,18);}
            case "time" -> {a.drawOval(2,2,20,20);path(a,12,6,12,12,16,14);}
            case "coin" -> {a.drawOval(3,3,18,18);path(a,9,9,15,9);path(a,12,9,12,16);}
            case "star" -> path(a,12,2,15,9,22,10,17,15,18,22,12,18,6,22,7,15,2,10,9,9,12,2);
            default -> a.fillOval(9,9,6,6);
        }
        a.dispose();
    }
    private static void path(Graphics2D g, int... v) {
        var p=new Path2D.Double();
        p.moveTo(v[0],v[1]);
        for(int i=2;i<v.length;i+=2)p.lineTo(v[i],v[i+1]);
        g.draw(p);
    }
}
