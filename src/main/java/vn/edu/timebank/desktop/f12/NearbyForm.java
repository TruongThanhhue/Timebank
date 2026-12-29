package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F12 · Việc trực tiếp ở gần một vị trí. */
public class NearbyForm extends javax.swing.JPanel {
    private final Api api;

    public NearbyForm(Api api) {
        this.api = api;
        initComponents();
        Ui.options(cboPlace, "21.028,105.852", "Hà Nội, Hồ Gươm", "20.981,105.788", "Hà Nội, Hà Đông", "10.772,106.698", "TP.HCM, chợ Bến Thành", "10.870,106.803", "TP.HCM, Thủ Đức", "16.068,108.221", "Đà Nẵng, cầu Rồng");
    }

    private void load() {
        String place = txtPlace.getText().replace(" ", "");
        if (!place.matches("-?[\\d.]+,-?[\\d.]+")) { Ui.info(this, "Vị trí viết dạng 21.028,105.852 (vĩ độ,kinh độ)."); return; }
        String[] point = place.split(",");
        String query = Api.query("latitude", point[0], "longitude", point[1], "radius", Ui.number(spnRadius));
        Ui.run(this, () -> api.get("/jobs/nearby" + query), rows -> Ui.fill(tblJobs, rows, r -> {
            JsonNode j = r.get("job"), t = j.get("terms");
            return new Object[]{String.format("%.1f", r.get("km").asDouble()), Ui.text(t.get("title")), Ui.text(j.get("skillName")), t.get("price").asLong(), Ui.text(j.get("ownerName")), Ui.time(t.get("deadline"))};
        }));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblPlace = new javax.swing.JLabel();
        cboPlace = new javax.swing.JComboBox<>();
        txtPlace = new javax.swing.JTextField();
        lblRadius = new javax.swing.JLabel();
        spnRadius = new javax.swing.JSpinner();
        btnSearch = new javax.swing.JButton();
        scrJobs = new javax.swing.JScrollPane();
        tblJobs = new javax.swing.JTable();
        btnOpen = new javax.swing.JButton();
        lblHint = new javax.swing.JLabel();

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Việc ở gần");

        lblPlace.setText("Tôi đang ở");

        cboPlace.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboPlaceActionPerformed(evt);
            }
        });

        txtPlace.setToolTipText("vĩ độ,kinh độ");

        lblRadius.setText("Bán kính (km)");

        spnRadius.setModel(new javax.swing.SpinnerNumberModel(10, 1, 50, 1));

        btnSearch.setBackground(new java.awt.Color(15, 118, 110));
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setText("Tìm");
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchActionPerformed(evt);
            }
        });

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
        tblJobs.setRowHeight(26);
        tblJobs.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrJobs.setViewportView(tblJobs);

        btnOpen.setBackground(new java.awt.Color(15, 118, 110));
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setText("Xem tin và ứng tuyển");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });

        lblHint.setForeground(new java.awt.Color(100, 116, 139));
        lblHint.setText("Có thể dán tọa độ sao chép từ Google Maps vào ô bên cạnh.");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblPlace)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboPlace, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtPlace, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblRadius)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(spnRadius, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnSearch))
                    .addComponent(scrJobs, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnOpen)
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPlace)
                    .addComponent(cboPlace, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtPlace, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblRadius)
                    .addComponent(spnRadius, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSearch))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrJobs, 0, 440, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnOpen)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblHint)
                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    private void cboPlaceActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboPlaceActionPerformed
        txtPlace.setText(Ui.code(cboPlace));
        if (cboPlace.getSelectedItem() != null) load();
    }//GEN-LAST:event_cboPlaceActionPerformed

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        load();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        JsonNode row = Ui.need(tblJobs);
        if (row != null) new JobDetailForm(this, api, row.at("/job/id").asText()).setVisible(true);
    }//GEN-LAST:event_btnOpenActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnOpen;
    private javax.swing.JButton btnSearch;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboPlace;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblPlace;
    private javax.swing.JLabel lblRadius;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrJobs;
    private javax.swing.JSpinner spnRadius;
    private javax.swing.JTable tblJobs;
    private javax.swing.JTextField txtPlace;
    // End of variables declaration//GEN-END:variables
}
