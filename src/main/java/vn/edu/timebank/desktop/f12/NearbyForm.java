package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import java.awt.*;
import javax.swing.*;
import com.fasterxml.jackson.databind.node.ArrayNode;
import static vn.edu.timebank.desktop.Style.*;

/** F12 · Việc trực tiếp ở gần một vị trí. */
public class NearbyForm extends javax.swing.JPanel {
    private final Api api;

    private final Timer debounce=new Timer(260,e -> load());
    private final PlacePicker picker;
    private JsonNode found=Api.parse("[]");
    private int run;

    public NearbyForm(Api api) {
        this.api=api;
        initComponents();
        skill.setPrototypeDisplayValue(new Ui.Item("","Tất cả kỹ năng"));
        skill.addItem(new Ui.Item("","Tất cả kỹ năng"));
        Ui.options(coin,"0","Mọi mức Coin","10","Từ 10 Coin","30","Từ 30 Coin","50","Từ 50 Coin","100","Từ 100 Coin");
        spnRadius.setValue(PREF.getInt("radius",8));
        btnSearch.setText("Tìm kiếm");
        picker=new PlacePicker(pnlLocation,txtPlace,btnGps,lblHint,lblMap,false,p -> {
            if (p!=null) load(); else clear();
        });
        btnOpen.setEnabled(false);
        Ui.onSelect(tblJobs,j -> {btnOpen.setEnabled(true);picker.map.highlight(tblJobs.getSelectedRow());});
        openOnDoubleClick(tblJobs,btnOpen);
        debounce.setRepeats(false);
        spnRadius.addChangeListener(e -> {if(!txtPlace.getText().isBlank())debounce.restart();});
        skill.addActionListener(e -> filter());coin.addActionListener(e -> filter());
        Ui.run(this,()->api.get("/skills"),rows->{
            for(JsonNode s:rows)skill.addItem(new Ui.Item(s.path("code").asText(),Ui.text(s.get("name"))));
        });
    }

    private void clear(){
        run++; debounce.stop();found=Api.parse("[]");filter();
        status.setText("Chọn vị trí để xem việc ở gần.");
    }

    private void load() {
        LocationPoint point;
        try { spnRadius.commitEdit(); point=picker.value(); }
        catch(Exception ex) { Ui.info(this,"Kiểm tra tọa độ và bán kính từ 1 đến 50 km.");return; }
        if(point==null){picker.select(null,"");Ui.info(this,"Hãy chọn vị trí trước khi tìm việc.");return;}
        debounce.stop();
        int ticket=++run, km=Ui.number(spnRadius);
        picker.map.locate(point,km);
        found=Api.parse("[]");filter();
        status.setText("Đang tìm trong bán kính "+km+" km…");
        String query=Api.query("latitude",point.lat(),"longitude",point.lng(),"radius",km);
        Ui.quiet(()->api.get("/jobs/nearby"+query),rows->{
            if(ticket!=run)return;
            found=rows;filter();
        },error->{if(ticket==run) status.setText(error.getMessage());});
    }

    private void filter() {
        String wanted=Ui.code(skill);
        long minimum=Long.parseLong(Ui.code(coin));
        var rows=(ArrayNode)Api.parse("[]");
        var markers=new java.util.ArrayList<LocationPoint>();
        for(JsonNode r:found){
            JsonNode t=r.at("/job/terms");
            if((!wanted.isEmpty()&&!wanted.equals(t.path("skillCode").asText()))||t.path("price").asLong()<minimum)continue;
            rows.add(r);markers.add(new LocationPoint(t.path("latitude").asDouble(),t.path("longitude").asDouble()));
        }
        picker.map.jobs(markers,i->{tblJobs.setRowSelectionInterval(i,i);tblJobs.scrollRectToVisible(tblJobs.getCellRect(i,0,true));});
        Ui.fill(tblJobs,rows,r->{
            JsonNode j=r.get("job"),t=j.get("terms");
            return new Object[]{String.format("%.1f",r.get("km").asDouble()),Ui.text(t.get("title")),Ui.text(j.get("skillName")),t.get("price").asLong(),Ui.text(j.get("ownerName")),Ui.time(t.get("deadline"))};
        });
        btnOpen.setEnabled(tblJobs.getSelectedRow()>=0);
        status.setText(txtPlace.getText().isBlank()?"Chọn vị trí để xem việc ở gần.":rows.isEmpty()?
            (found.isEmpty()?"Không có việc trực tiếp trong bán kính đã chọn.":"Không có việc khớp bộ lọc."):rows.size()+" việc ở gần · Nhấp đúp vào một dòng để xem tin.");
    }
    @Override public void removeNotify(){run++;debounce.stop();super.removeNotify();}

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        reset = new javax.swing.JButton();
        skill = new javax.swing.JComboBox<>();
        coin = new javax.swing.JComboBox<>();
        lblRadius = new javax.swing.JLabel();
        spnRadius = new javax.swing.JSpinner();
        btnSearch = new javax.swing.JButton();
        pnlLocation = new javax.swing.JPanel();
        btnGps = new javax.swing.JButton();
        txtPlace = new javax.swing.JTextField();
        btnClear = new javax.swing.JButton();
        lblMap = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        btnZoomOut = new javax.swing.JButton();
        btnZoomIn = new javax.swing.JButton();
        scrJobs = new javax.swing.JScrollPane();
        tblJobs = new javax.swing.JTable();
        status = new javax.swing.JLabel();
        btnOpen = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setText("Việc ở gần");
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N

        reset.setText("Xóa bộ lọc");
        reset.setForeground(new java.awt.Color(7, 111, 101));
        reset.setBackground(new java.awt.Color(255, 255, 255));
        reset.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        reset.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                resetActionPerformed(evt);
            }
        });

        skill.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        coin.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        lblRadius.setText("Bán kính (km)");
        lblRadius.setForeground(new java.awt.Color(23, 47, 60));
        lblRadius.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        spnRadius.setModel(new javax.swing.SpinnerNumberModel(10, 1, 50, 1));
        spnRadius.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnRadius.setForeground(new java.awt.Color(23, 47, 60));

        btnSearch.setText("Tìm kiếm");
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setBackground(new java.awt.Color(8, 126, 115));
        btnSearch.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSearch.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/search-w.png"))); // NOI18N
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchActionPerformed(evt);
            }
        });

        pnlLocation.setBackground(new java.awt.Color(255, 255, 255));

        btnGps.setText("Vị trí của tôi");
        btnGps.setForeground(new java.awt.Color(7, 111, 101));
        btnGps.setBackground(new java.awt.Color(255, 255, 255));
        btnGps.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnGps.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/gps-t.png"))); // NOI18N
        btnGps.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnGpsActionPerformed(evt);
            }
        });

        txtPlace.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtPlace.setForeground(new java.awt.Color(23, 47, 60));
        txtPlace.setToolTipText("Dán tọa độ, ví dụ 21.028, 105.852 rồi nhấn Enter");

        btnClear.setText("Bỏ chọn");
        btnClear.setForeground(new java.awt.Color(7, 111, 101));
        btnClear.setBackground(new java.awt.Color(255, 255, 255));
        btnClear.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClear.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnClearActionPerformed(evt);
            }
        });

        lblMap.setText("Bản đồ vị trí");
        lblMap.setForeground(new java.awt.Color(7, 111, 101));
        lblMap.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblMap.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/pin-t.png"))); // NOI18N
        lblMap.setOpaque(true);
        lblMap.setBackground(new java.awt.Color(231, 240, 239));
        lblMap.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblMap.setToolTipText("Bấm chọn vị trí, kéo để di chuyển, lăn chuột để thu phóng");

        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setText("Dùng GPS, bấm bản đồ hoặc nhập tọa độ để tìm việc.");

        btnZoomOut.setText("−");
        btnZoomOut.setForeground(new java.awt.Color(7, 111, 101));
        btnZoomOut.setBackground(new java.awt.Color(255, 255, 255));
        btnZoomOut.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnZoomOut.setToolTipText("Thu nhỏ");
        btnZoomOut.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnZoomOutActionPerformed(evt);
            }
        });

        btnZoomIn.setText("+");
        btnZoomIn.setForeground(new java.awt.Color(7, 111, 101));
        btnZoomIn.setBackground(new java.awt.Color(255, 255, 255));
        btnZoomIn.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnZoomIn.setToolTipText("Phóng to");
        btnZoomIn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnZoomInActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlLocationLayout = new javax.swing.GroupLayout(pnlLocation);
        pnlLocation.setLayout(pnlLocationLayout);
        pnlLocationLayout.setHorizontalGroup(
            pnlLocationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlLocationLayout.createSequentialGroup()
                .addComponent(btnGps)
                .addGap(6, 6, 6)
                .addComponent(txtPlace, 80, 170, Short.MAX_VALUE)
                .addGap(6, 6, 6)
                .addComponent(btnClear))
            .addComponent(lblMap, 260, 465, Short.MAX_VALUE)
            .addGroup(pnlLocationLayout.createSequentialGroup()
                .addComponent(lblHint, 0, 355, Short.MAX_VALUE)
                .addGap(5, 5, 5)
                .addComponent(btnZoomOut, javax.swing.GroupLayout.PREFERRED_SIZE, 57, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(5, 5, 5)
                .addComponent(btnZoomIn, javax.swing.GroupLayout.PREFERRED_SIZE, 57, javax.swing.GroupLayout.PREFERRED_SIZE))
        );
        pnlLocationLayout.setVerticalGroup(
            pnlLocationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlLocationLayout.createSequentialGroup()
                .addGroup(pnlLocationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnGps, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtPlace, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClear, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6, 6, 6)
                .addComponent(lblMap, 115, 200, Short.MAX_VALUE)
                .addGap(6, 6, 6)
                .addGroup(pnlLocationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblHint)
                    .addComponent(btnZoomOut, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnZoomIn, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)))
        );

        tblJobs.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Cách (km)", "Việc", "Kỹ năng", "TimeCoin", "Người đăng", "Hạn nộp"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblJobs.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblJobs.setForeground(new java.awt.Color(23, 47, 60));
        tblJobs.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblJobs.setRowHeight(36);
        tblJobs.setShowVerticalLines(false);
        tblJobs.setFillsViewportHeight(true);
        tblJobs.setGridColor(new java.awt.Color(223, 232, 235));
        tblJobs.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblJobs.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrJobs.setViewportView(tblJobs);

        status.setText("Chọn vị trí để xem việc ở gần.");
        status.setForeground(new java.awt.Color(83, 104, 118));
        status.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        btnOpen.setText("Xem tin và ứng tuyển");
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setBackground(new java.awt.Color(8, 126, 115));
        btnOpen.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOpen.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/open-w.png"))); // NOI18N
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblTitle)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(reset))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(skill, 100, 214, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(coin, 90, 185, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(lblRadius)
                        .addGap(9, 9, 9)
                        .addComponent(spnRadius, javax.swing.GroupLayout.PREFERRED_SIZE, 85, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 155, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(pnlLocation, 0, 848, Short.MAX_VALUE)
                    .addComponent(scrJobs, 0, 848, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(status, 0, 495, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnOpen)))
                .addGap(14, 14, 14))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblTitle)
                    .addComponent(reset, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(8, 8, 8)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(skill, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(coin, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblRadius)
                    .addComponent(spnRadius, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(8, 8, 8)
                .addComponent(pnlLocation, 191, 253, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addComponent(scrJobs, 76, 110, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(status)
                    .addComponent(btnOpen, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(14, 14, 14))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        load();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        JsonNode row = Ui.need(tblJobs);
        if (row != null) new JobDetailForm(this, api, row.at("/job/id").asText()).setVisible(true);
    }//GEN-LAST:event_btnOpenActionPerformed

    private void resetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_resetActionPerformed
        skill.setSelectedIndex(0);
        coin.setSelectedIndex(0);
        spnRadius.setValue(PREF.getInt("radius",8));
    }//GEN-LAST:event_resetActionPerformed

    private void btnGpsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGpsActionPerformed
        picker.locate();
    }//GEN-LAST:event_btnGpsActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        picker.select(null,"");
    }//GEN-LAST:event_btnClearActionPerformed

    private void btnZoomInActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnZoomInActionPerformed
        picker.map.zoom(1);
    }//GEN-LAST:event_btnZoomInActionPerformed

    private void btnZoomOutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnZoomOutActionPerformed
        picker.map.zoom(-1);
    }//GEN-LAST:event_btnZoomOutActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnGps;
    private javax.swing.JButton btnOpen;
    private javax.swing.JButton btnSearch;
    private javax.swing.JButton btnZoomIn;
    private javax.swing.JButton btnZoomOut;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> coin;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblMap;
    private javax.swing.JLabel lblRadius;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlLocation;
    private javax.swing.JButton reset;
    private javax.swing.JScrollPane scrJobs;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> skill;
    private javax.swing.JSpinner spnRadius;
    private javax.swing.JLabel status;
    private javax.swing.JTable tblJobs;
    private javax.swing.JTextField txtPlace;
    // End of variables declaration//GEN-END:variables
}
