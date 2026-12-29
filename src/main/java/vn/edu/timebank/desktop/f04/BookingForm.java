package vn.edu.timebank.desktop.f04;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F04 · Gửi lời mời, hoặc đề nghị đổi giờ cho buổi hẹn đã xác nhận. */
public class BookingForm extends javax.swing.JDialog {
    private final Api api;
    private final JsonNode booking;

    /** peer: mã đối tác chọn sẵn hoặc null. booking: buổi hẹn cần đổi giờ, null là đặt buổi mới. */
    public BookingForm(Component owner, Api api, String peer, JsonNode booking) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.booking = booking;
        initComponents();
        Ui.options(cboMode, "ONLINE", "Trực tuyến", "OFFLINE", "Trực tiếp");
        Ui.dateTime(spnStart, Ui.soon(60));
        Ui.onSelect(tblSlots, s -> spnStart.setValue(java.util.Date.from(Ui.at(s.get("startsAt")))));
        if (booking != null) {
            lblTitle.setText("Đổi giờ");
            btnSave.setText("Gửi đề nghị đổi giờ");
            txtTitle.setText(Ui.text(booking.get("title")));
            txtNote.setText(Ui.text(booking.get("note")));
            Ui.choose(cboMode, booking.get("mode").asText());
            spnMinutes.setValue((int) ChronoUnit.MINUTES.between(Ui.at(booking.get("startsAt")), Ui.at(booking.get("endsAt"))));
            for (var c : new java.awt.Component[]{cboPeer, txtTitle, cboSkill, cboMode, txtNote}) c.setEnabled(false);
        }
        Ui.place(this, owner);
        Ui.run(this, () -> {
            var peers = new java.util.LinkedHashMap<String, String>();
            if (peer != null) peers.put(peer, api.get("/profiles/" + peer).get("displayName").asText());
            for (JsonNode room : api.get("/negotiations")) peers.putIfAbsent(room.get("partnerId").asText(), room.get("partnerName").asText());
            return peers;
        }, peers -> {
            peers.forEach((id, name) -> cboPeer.addItem(new Ui.Item(id, name)));
            if (peers.isEmpty()) Ui.info(this, "Bạn chưa trao đổi với ai. Hãy mở hồ sơ một thành viên rồi bấm Đặt lịch.");
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblPeer = new javax.swing.JLabel();
        cboPeer = new javax.swing.JComboBox<>();
        lblName = new javax.swing.JLabel();
        txtTitle = new javax.swing.JTextField();
        lblSkill = new javax.swing.JLabel();
        cboSkill = new javax.swing.JComboBox<>();
        lblMode = new javax.swing.JLabel();
        cboMode = new javax.swing.JComboBox<>();
        lblNote = new javax.swing.JLabel();
        txtNote = new javax.swing.JTextField();
        lblMinutes = new javax.swing.JLabel();
        spnMinutes = new javax.swing.JSpinner();
        lblStart = new javax.swing.JLabel();
        spnStart = new javax.swing.JSpinner();
        btnSuggest = new javax.swing.JButton();
        scrSlots = new javax.swing.JScrollPane();
        tblSlots = new javax.swing.JTable();
        lblHint = new javax.swing.JLabel();
        btnClose = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Đặt buổi hẹn");

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Đặt buổi hẹn");

        lblPeer.setText("Đối tác");

        cboPeer.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboPeerActionPerformed(evt);
            }
        });

        lblName.setText("Tiêu đề");

        lblSkill.setText("Kỹ năng");

        lblMode.setText("Hình thức");

        lblNote.setText("Ghi chú");

        lblMinutes.setText("Thời lượng (phút)");

        spnMinutes.setModel(new javax.swing.SpinnerNumberModel(60, 15, 480, 15));

        lblStart.setText("Bắt đầu lúc");

        btnSuggest.setText("Gợi ý giờ hai bên cùng rảnh");
        btnSuggest.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSuggestActionPerformed(evt);
            }
        });

        tblSlots.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Bắt đầu", "Kết thúc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblSlots.setRowHeight(26);
        tblSlots.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrSlots.setViewportView(tblSlots);

        lblHint.setForeground(new java.awt.Color(100, 116, 139));
        lblHint.setText("Bấm một dòng gợi ý để lấy giờ đó. Giờ bắt đầu theo mốc 15 phút.");

        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSave.setBackground(new java.awt.Color(15, 118, 110));
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Gửi lời mời");
        btnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblPeer)
                            .addComponent(lblName)
                            .addComponent(lblSkill)
                            .addComponent(lblMode)
                            .addComponent(lblNote)
                            .addComponent(lblMinutes)
                            .addComponent(lblStart))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cboPeer, 0, 380, Short.MAX_VALUE)
                            .addComponent(txtTitle, 0, 380, Short.MAX_VALUE)
                            .addComponent(cboSkill, 0, 380, Short.MAX_VALUE)
                            .addComponent(cboMode, 0, 380, Short.MAX_VALUE)
                            .addComponent(txtNote, 0, 380, Short.MAX_VALUE)
                            .addComponent(spnMinutes, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(spnStart, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnSuggest))))
                    .addComponent(scrSlots, 0, 520, Short.MAX_VALUE)
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnClose)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnSave)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPeer)
                    .addComponent(cboPeer, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblName)
                    .addComponent(txtTitle, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblSkill)
                    .addComponent(cboSkill, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMode)
                    .addComponent(cboMode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblNote)
                    .addComponent(txtNote, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMinutes)
                    .addComponent(spnMinutes, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblStart)
                    .addComponent(spnStart, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSuggest))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrSlots, 0, 150, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblHint)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnClose)
                    .addComponent(btnSave))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cboPeerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboPeerActionPerformed
        String peer = Ui.code(cboPeer);
        if (!peer.isEmpty()) Ui.run(this, () -> api.get("/profiles/" + peer), p -> {
            Ui.options(cboSkill, p.get("skills"), "skillCode", "name");
            if (booking != null) Ui.choose(cboSkill, booking.get("skillCode").asText());
        });
    }//GEN-LAST:event_cboPeerActionPerformed

    private void btnSuggestActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSuggestActionPerformed
        Instant start = Ui.instant(spnStart);
        String query = Api.query("peerId", Ui.code(cboPeer), "from", start, "to", start.plus(7, ChronoUnit.DAYS), "durationMinutes", Ui.number(spnMinutes),
                "limit", 10, "preferredAt", start, "replaceId", booking == null ? null : booking.get("id").asText());
        Ui.run(this, () -> api.get("/scheduling/suggestions" + query), slots -> {
            Ui.fill(tblSlots, slots, s -> new Object[]{Ui.time(s.get("startsAt")), Ui.time(s.get("endsAt"))});
            if (slots.isEmpty()) Ui.info(this, "Bảy ngày tới hai bên chưa có giờ rảnh chung đủ dài. Cả hai cần khai giờ rảnh trước.");
        });
    }//GEN-LAST:event_btnSuggestActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        Instant start = Ui.instant(spnStart), end = start.plus(Ui.number(spnMinutes), ChronoUnit.MINUTES);
        var body = booking == null
                ? Api.body("peerId", Ui.code(cboPeer), "title", txtTitle.getText(), "skillCode", Ui.code(cboSkill), "mode", Ui.code(cboMode), "note", txtNote.getText(), "startsAt", start.toString(), "endsAt", end.toString())
                : Api.body("startsAt", start.toString(), "endsAt", end.toString(), "version", booking.get("version").asInt());
        String path = "/scheduling/bookings" + (booking == null ? "" : "/" + booking.get("id").asText() + "/reschedule");
        Ui.act(this, () -> api.post(path, body), this::dispose);
    }//GEN-LAST:event_btnSaveActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSave;
    private javax.swing.JButton btnSuggest;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboMode;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboPeer;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboSkill;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblMinutes;
    private javax.swing.JLabel lblMode;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblNote;
    private javax.swing.JLabel lblPeer;
    private javax.swing.JLabel lblSkill;
    private javax.swing.JLabel lblStart;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrSlots;
    private javax.swing.JSpinner spnMinutes;
    private javax.swing.JSpinner spnStart;
    private javax.swing.JTable tblSlots;
    private javax.swing.JTextField txtNote;
    private javax.swing.JTextField txtTitle;
    // End of variables declaration//GEN-END:variables
}
