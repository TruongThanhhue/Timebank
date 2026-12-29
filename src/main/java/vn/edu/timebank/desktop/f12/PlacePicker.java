package vn.edu.timebank.desktop.f12;

import java.io.IOException;
import java.util.concurrent.TimeoutException;
import java.util.function.Consumer;
import javax.swing.*;
import vn.edu.timebank.desktop.Ui;

/** Shared picker for nearby search and offline job publication. */
final class PlacePicker {
    final PlaceMap map;
    private final JTextField field;
    private final boolean publish;
    private final Consumer<LocationPoint> changed;
    private final JButton gps;
    private final JLabel hint;
    private BrowserLocation session;

    PlacePicker(JPanel panel,JTextField field,JButton gps,JLabel hint,JLabel canvas,
                boolean publish, Consumer<LocationPoint> changed) {
        this.field=field;
        this.gps=gps;
        this.hint=hint;
        this.publish=publish;
        this.changed=changed;
        map=new PlaceMap(canvas,p -> select(p,"Đã chọn trên bản đồ"));
        field.putClientProperty("JTextField.placeholderText","Vĩ độ, kinh độ");
        panel.addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED)!=0
                    && !panel.isShowing()) cancel();
        });
        field.getDocument().addDocumentListener(new javax.swing.event.DocumentListener(){
            private void edited(){ if(session!=null)cancel(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e){edited();}
            public void insertUpdate(javax.swing.event.DocumentEvent e){edited();}
            public void removeUpdate(javax.swing.event.DocumentEvent e){edited();}
        });
        field.addActionListener(e->{
            try {select(value(),"Tọa độ bạn nhập");}catch(IllegalArgumentException ex){Ui.info(field,ex.getMessage());}
        });
    }

    LocationPoint value() {return field.getText().isBlank()?null:LocationPoint.parse(field.getText());}
    void select(LocationPoint point, String text) {
        cancel();
        field.setText(point==null?"":publish?point.published():point.coordinates());
        gps.setText(point==null?"Vị trí của tôi":"Định vị lại");
        hint.setText(point==null?(publish?"Bấm bản đồ để chọn nơi làm việc. Vị trí sẽ được làm tròn khoảng 100 m.":"Dùng GPS, bấm bản đồ hoặc nhập tọa độ để tìm việc.") : text+(publish?" · Làm tròn khoảng 100 m":""));
        map.locate(point,0);
        if(changed!=null)changed.accept(point);
    }
    private void cancel(){
        if(session!=null) {session.close();session=null;}
        gps.setText(field.getText().isBlank()?"Vị trí của tôi":"Định vị lại");
    }
    void locate(){
        if(session!=null){
            cancel();hint.setText("Đã hủy định vị. Bấm bản đồ hoặc nhập tọa độ.");return;
        }
        try {
            BrowserLocation request=new BrowserLocation();
            session=request;
            gps.setText("Hủy định vị");
            hint.setText("Cho phép vị trí trong trình duyệt. Bạn vẫn có thể chọn trên bản đồ.");
            request.result().whenComplete((fix,error)->SwingUtilities.invokeLater(()->{
                if(session!=request)return;
                session=null;
                gps.setText(field.getText().isBlank()?"Vị trí của tôi":"Định vị lại");
                if(error!=null){
                    hint.setText(error instanceof TimeoutException?"Đã hết thời gian. Bấm định vị để thử lại hoặc chọn trên bản đồ.":error.getMessage());
                } else {
                    select(fix.point(),"GPS · Sai số khoảng "+fix.accuracy()+" m"+(fix.accuracy()>1000?" · Bấm bản đồ để chỉnh":""));
                }
            }));
            Ui.quiet(()->{request.browse();return true;},ok->{},request.result()::completeExceptionally);
        } catch(IOException e) {hint.setText("Không mở được định vị. Hãy chọn trên bản đồ hoặc nhập tọa độ.");}
    }
}
