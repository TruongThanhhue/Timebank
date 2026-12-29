package vn.edu.timebank.desktop.f12;

import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.net.URI;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.imageio.ImageIO;
import javax.swing.*;

/** Slippy map with the same tile source as the web client. Only tile indices leave this component. */
final class PlaceMap implements Icon {
    private final JLabel canvas;
    private static final String TILES="https://server.arcgisonline.com/ArcGIS/rest/services/World_Street_Map/MapServer/tile/";
    private static final ExecutorService POOL=Executors.newFixedThreadPool(4,Thread.ofPlatform().daemon().name("map-",0).factory());
    private static final double LIMIT=85.05112878;
    private final Map<String,BufferedImage> tiles=new LinkedHashMap<>(120,.75f,true){
        protected boolean removeEldestEntry(Map.Entry<String,BufferedImage> e){return size()>100;}
    };
    private final Set<String> pending=new HashSet<>();
    private final Consumer<LocationPoint> choose;
    private LocationPoint center=new LocationPoint(21.0285,105.8342), selected;
    private List<LocationPoint> jobs=List.of();
    private IntConsumer selectJob;
    private int zoom=12, radius, highlighted=-1;
    private Point drag;
    private boolean moved, failed;

    PlaceMap(JLabel canvas,Consumer<LocationPoint> choose) {
        this.canvas=canvas;
        this.choose=choose;
        canvas.setText("");
        canvas.setIcon(this);
        canvas.setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
        var mouse=new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e){drag=e.getPoint();moved=false;}
            @Override public void mouseDragged(MouseEvent e){
                if(drag==null||drag.distance(e.getPoint())<3)return;
                moved=true;
                center=unproject(x(center)+drag.x-e.getX(),y(center)+drag.y-e.getY(),zoom);
                drag=e.getPoint(); repaint();
            }
            @Override public void mouseReleased(MouseEvent e) {
                drag=null;
                if(moved||!SwingUtilities.isLeftMouseButton(e))return;
                for(int i=0;i<jobs.size();i++)if(screen(jobs.get(i)).distance(e.getPoint())<=11){
                    selectJob.accept(i);return;
                }
                if(tiles.get(tileAt(e.getX(),e.getY()))==null) return;
                choose.accept(unproject(x(center)+e.getX()-getWidth()/2d,y(center)+e.getY()-getHeight()/2d,zoom));
            }
            @Override public void mouseWheelMoved(MouseWheelEvent e){zoom(-e.getWheelRotation());}
        };
        canvas.addMouseListener(mouse);
        canvas.addMouseMotionListener(mouse);
        canvas.addMouseWheelListener(mouse);
    }

    private void repaint(){canvas.repaint();}
    private int getWidth(){return canvas.getWidth();}
    private int getHeight(){return canvas.getHeight();}
    @Override public int getIconWidth(){return 1;}
    @Override public int getIconHeight(){return 1;}

    void locate(LocationPoint p,int km) {
        selected=p; radius=km;
        if(p!=null){center=p;zoom=km==0?15:Math.clamp((int)Math.round(14-Math.log(km)/Math.log(2)),8,15);}
        repaint();
    }
    void jobs(List<LocationPoint> list,IntConsumer onSelect) {jobs=list;selectJob=onSelect;highlighted=-1;repaint();}
    void highlight(int i) {
        if(i>=0 && i<jobs.size()){highlighted=i;center=jobs.get(i);zoom=15;repaint();}
    }
    void zoom(int by){zoom=Math.clamp(zoom+by,3,18);repaint();}
    private double worldSize(){return 256d*(1<<zoom);}
    private double x(LocationPoint p){return (p.lng()+180)/360*worldSize();}
    private double y(LocationPoint p){
        double lat=Math.toRadians(Math.clamp(p.lat(),-LIMIT,LIMIT));
        return worldSize()*(1-Math.log(Math.tan(Math.PI/4+lat/2))/Math.PI)/2;
    }
    static LocationPoint unproject(double x,double y,int z){
        double n=256d*(1<<z);
        double a=Math.toDegrees(Math.atan(Math.sinh(Math.PI*(1-2*Math.clamp(y/n,0,1)))));
        return new LocationPoint(a,(x/n-Math.floor(x/n))*360-180);
    }
    private Point screen(LocationPoint p){
        return new Point((int)Math.round(Math.IEEEremainder(x(p)-x(center),worldSize())+getWidth()/2d),
                (int)Math.round(y(p)-y(center)+getHeight()/2d));
    }
    private String tileAt(int px,int py){
        int col=(int)Math.floor((x(center)+px-getWidth()/2d)/256);
        int row=(int)Math.floor((y(center)+py-getHeight()/2d)/256);
        return zoom+"/"+row+"/"+Math.floorMod(col,1<<zoom);
    }
    private void fetch(String key) {
        if(pending.size()>=16||!pending.add(key))return;
        POOL.submit(()->{
            BufferedImage tile=null;
            try {
                var con=URI.create(TILES+key).toURL().openConnection();
                con.setConnectTimeout(4000);con.setReadTimeout(6000);
                try(var in=con.getInputStream()){tile=ImageIO.read(in);}
            }catch(Exception ignored){ /* The GPS and typed-coordinate controls remain available. */ }
            BufferedImage result=tile;
            SwingUtilities.invokeLater(()->{
                pending.remove(key); tiles.put(key,result); failed=result==null;
                repaint();
                if(result==null) {
                    var retry=new javax.swing.Timer(30000,e->{tiles.remove(key);if(canvas.isShowing())repaint();});
                    retry.setRepeats(false);retry.start();
                }
            });
        });
    }
    @Override public void paintIcon(Component source, Graphics g, int atX, int atY) {
        var a=(Graphics2D)g.create();
        int left=(int)Math.round(getWidth()/2d-x(center)),top=(int)Math.round(getHeight()/2d-y(center));
        boolean loaded=false;
        for(int py=Math.floorMod(top,256)-256;py<getHeight();py+=256)for(int px=Math.floorMod(left,256)-256;px<getWidth();px+=256){
            if(py<top||py>=top+worldSize())continue;
            String key=tileAt(px+128,py+128);
            var tile=tiles.get(key);
            if(tile!=null){a.drawImage(tile,px,py,256,256,null);loaded=true;}
            else {if(!tiles.containsKey(key))fetch(key);a.setColor(new Color(0xdce8e7));a.drawRect(px,py,256,256);}
        }
        a.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        if(selected!=null){
            var p=screen(selected);
            int r=(int)Math.min(1000000, radius*worldSize()/(40075*Math.cos(Math.toRadians(Math.clamp(selected.lat(),-LIMIT,LIMIT)))));
            a.setColor(new Color(8,150,140,32)); a.fillOval(p.x-r,p.y-r,2*r,2*r);
            a.setColor(new Color(0x138c80));a.drawOval(p.x-r,p.y-r,2*r,2*r);
            pin(a,p,new Color(0x153554),9);
        }
        for(int i=0;i<jobs.size();i++) pin(a,screen(jobs.get(i)),i==highlighted?new Color(0xd56922):new Color(0x008a79),9);
        if(!loaded)caption(a,failed?"Không tải được bản đồ. Dùng GPS hoặc nhập tọa độ.":"Đang tải bản đồ…",12,25);
        caption(a,"Tiles © Esri",8,getHeight()-9);
        a.dispose();
    }
    private void caption(Graphics2D g,String title,int x,int y){
        g.setColor(new Color(255,255,255,225));g.fillRoundRect(x-4,y-14,g.getFontMetrics().stringWidth(title)+10,20,5,5);
        g.setColor(new Color(0x233D4B));g.drawString(title,x,y);
    }
    private void pin(Graphics2D a, Point p, Color color,int r){
        a.setColor(Color.WHITE);a.fillOval(p.x-r-2,p.y-r-2,2*r+4,2*r+4);
        a.setColor(color);a.fillOval(p.x-r,p.y-r,2*r,2*r);
        a.setColor(Color.WHITE);a.fillOval(p.x-3,p.y-3,6,6);
    }
}
