package vn.edu.timebank.desktop.f04;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F04 · Đặt lịch: các buổi hẹn, đồng ý, từ chối, đổi giờ, hủy, xác nhận đã xong. */
public class ScheduleForm extends javax.swing.JPanel {
    private final Api api;
    private final Map<String, String> names = new java.util.concurrent.ConcurrentHashMap<>();

    public ScheduleForm(Api api) {
        this.api = api;
        initComponents();
        Ui.dateTime(spnFrom, Instant.now().truncatedTo(ChronoUnit.DAYS).minus(7, ChronoUnit.DAYS));
        Ui.onSelect(tblBookings, this::buttons);
        load();
    }

    private void load() {
        buttons(null);
        Instant from = Ui.instant(spnFrom);
        String window = Api.query("from", from, "to", from.plus(30, ChronoUnit.DAYS));
        Ui.run(this, () -> {
            JsonNode bookings = api.get("/scheduling/bookings" + window);
            for (JsonNode b : bookings) if (!names.containsKey(partner(b))) names.put(partner(b), api.get("/profiles/" + partner(b)).get("displayName").asText());
            return new JsonNode[]{bookings, api.get("/scheduling/work")};
        }, r -> {
            Ui.fill(tblBookings, r[0], b -> new Object[]{Ui.text(b.get("title")), names.get(partner(b)) + (incoming(b) ? " mời bạn" : ""), Ui.text(b.get("skillCode")),
                Ui.vi(b.get("mode")), Ui.time(b.get("startsAt")), Ui.time(b.get("endsAt")), status(b), Ui.text(b.get("note"))});
            Ui.fill(tblWork, r[1], w -> new Object[]{Ui.text(w.get("title")), Ui.time(w.get("startsAt")), Ui.time(w.get("endsAt")), w.get("held").asBoolean() ? "Đã khóa" : "Chưa khóa"});
        });
    }

    private boolean incoming(JsonNode b) { return api.isMe(b.get("recipient")); }
    private String partner(JsonNode b) { return b.get(incoming(b) ? "requester" : "recipient").asText(); }
    private String status(JsonNode b) {
        return Ui.vi(b.get("status")) + (Ui.blank(b.at("/change/startsAt")) ? "" : " sang " + Ui.time(b.at("/change/startsAt")))
                + (b.get("requesterDone").asBoolean() != b.get("recipientDone").asBoolean() ? ", một bên đã xác nhận xong" : "");
    }

    /** Chỉ bật nút dùng được với buổi hẹn đang chọn. */
    private void buttons(JsonNode b) {
        boolean future = b != null && Ui.at(b.get("startsAt")).isAfter(Instant.now()), invited = b != null && incoming(b);
        String status = b == null ? "" : b.get("status").asText();
        boolean pending = status.equals("PENDING"), confirmed = status.equals("CONFIRMED"), moving = status.equals("RESCHEDULE_PENDING");
        btnAccept.setEnabled(future && (pending && invited || moving && !api.isMe(b.at("/change/author"))));
        btnReject.setEnabled(future && (pending && invited || moving));
        btnMove.setEnabled(future && confirmed);
        btnCancel.setEnabled(future && (pending && !invited || confirmed || moving));
        btnComplete.setEnabled(confirmed && !Ui.at(b.get("endsAt")).isAfter(Instant.now()) && !b.get(invited ? "recipientDone" : "requesterDone").asBoolean());
    }

    private void decide(String decision) {
        JsonNode b = Ui.need(tblBookings);
        if (b == null) return;
        String change = b.get("status").asText().equals("RESCHEDULE_PENDING") && !decision.equals("CANCEL") ? "_CHANGE" : ""; // trả lời đề nghị đổi giờ
        Ui.act(this, () -> api.patch("/scheduling/bookings/" + b.get("id").asText(), Api.body("decision", decision + change, "version", b.get("version").asInt())), this::load);
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        btnFree = new javax.swing.JButton();
        btnNew = new javax.swing.JButton();
        lblFrom = new javax.swing.JLabel();
        spnFrom = new javax.swing.JSpinner();
        lblRange = new javax.swing.JLabel();
        btnLoad = new javax.swing.JButton();
        scrBookings = new javax.swing.JScrollPane();
        tblBookings = new javax.swing.JTable();
        btnMove = new javax.swing.JButton();
        btnCancel = new javax.swing.JButton();
        btnReject = new javax.swing.JButton();
        btnAccept = new javax.swing.JButton();
        btnComplete = new javax.swing.JButton();
        lblWork = new javax.swing.JLabel();
        scrWork = new javax.swing.JScrollPane();
        tblWork = new javax.swing.JTable();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setText("Đặt lịch");
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N

        btnFree.setText("Giờ rảnh của tôi");
        btnFree.setForeground(new java.awt.Color(7, 111, 101));
        btnFree.setBackground(new java.awt.Color(255, 255, 255));
        btnFree.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnFree.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFreeActionPerformed(evt);
            }
        });

        btnNew.setText("Đặt buổi hẹn mới");
        btnNew.setForeground(new java.awt.Color(255, 255, 255));
        btnNew.setBackground(new java.awt.Color(8, 126, 115));
        btnNew.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNew.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/plus-w.png"))); // NOI18N
        btnNew.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewActionPerformed(evt);
            }
        });

        lblFrom.setText("Từ ngày");
        lblFrom.setForeground(new java.awt.Color(23, 47, 60));
        lblFrom.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        spnFrom.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnFrom.setForeground(new java.awt.Color(23, 47, 60));

        lblRange.setText("trong 30 ngày");
        lblRange.setForeground(new java.awt.Color(23, 47, 60));
        lblRange.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        btnLoad.setText("Xem");
        btnLoad.setForeground(new java.awt.Color(7, 111, 101));
        btnLoad.setBackground(new java.awt.Color(255, 255, 255));
        btnLoad.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnLoad.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/reload-t.png"))); // NOI18N
        btnLoad.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadActionPerformed(evt);
            }
        });

        tblBookings.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Buổi hẹn", "Đối tác", "Kỹ năng", "Hình thức", "Bắt đầu", "Kết thúc", "Trạng thái", "Ghi chú"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblBookings.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblBookings.setForeground(new java.awt.Color(23, 47, 60));
        tblBookings.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblBookings.setRowHeight(36);
        tblBookings.setShowVerticalLines(false);
        tblBookings.setFillsViewportHeight(true);
        tblBookings.setGridColor(new java.awt.Color(223, 232, 235));
        tblBookings.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblBookings.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrBookings.setViewportView(tblBookings);

        btnMove.setText("Đổi giờ");
        btnMove.setForeground(new java.awt.Color(7, 111, 101));
        btnMove.setBackground(new java.awt.Color(255, 255, 255));
        btnMove.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnMove.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMoveActionPerformed(evt);
            }
        });

        btnCancel.setText("Hủy buổi hẹn");
        btnCancel.setForeground(new java.awt.Color(7, 111, 101));
        btnCancel.setBackground(new java.awt.Color(255, 255, 255));
        btnCancel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCancel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelActionPerformed(evt);
            }
        });

        btnReject.setText("Từ chối");
        btnReject.setForeground(new java.awt.Color(166, 59, 50));
        btnReject.setBackground(new java.awt.Color(255, 255, 255));
        btnReject.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnReject.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRejectActionPerformed(evt);
            }
        });

        btnAccept.setText("Đồng ý");
        btnAccept.setForeground(new java.awt.Color(255, 255, 255));
        btnAccept.setBackground(new java.awt.Color(8, 126, 115));
        btnAccept.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAccept.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAcceptActionPerformed(evt);
            }
        });

        btnComplete.setText("Xác nhận đã xong");
        btnComplete.setForeground(new java.awt.Color(7, 111, 101));
        btnComplete.setBackground(new java.awt.Color(255, 255, 255));
        btnComplete.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnComplete.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCompleteActionPerformed(evt);
            }
        });

        lblWork.setText("Giờ làm việc đã nhận");
        lblWork.setForeground(new java.awt.Color(23, 47, 60));
        lblWork.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        tblWork.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Việc", "Bắt đầu", "Kết thúc", "Ký quỹ"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblWork.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblWork.setForeground(new java.awt.Color(23, 47, 60));
        tblWork.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblWork.setRowHeight(36);
        tblWork.setShowVerticalLines(false);
        tblWork.setFillsViewportHeight(true);
        tblWork.setGridColor(new java.awt.Color(223, 232, 235));
        tblWork.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblWork.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrWork.setViewportView(tblWork);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblTitle, 0, 280, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnFree)
                        .addGap(9, 9, 9)
                        .addComponent(btnNew))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblFrom)
                        .addGap(9, 9, 9)
                        .addComponent(spnFrom, javax.swing.GroupLayout.PREFERRED_SIZE, 198, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(lblRange)
                        .addGap(9, 9, 9)
                        .addComponent(btnLoad)
                        .addGap(0, 0, Short.MAX_VALUE))
                    .addComponent(scrBookings, 0, 826, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnMove)
                        .addGap(9, 9, 9)
                        .addComponent(btnCancel)
                        .addGap(9, 9, 9)
                        .addComponent(btnReject)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnAccept)
                        .addGap(9, 9, 9)
                        .addComponent(btnComplete))
                    .addComponent(lblWork)
                    .addComponent(scrWork, 0, 826, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblTitle)
                    .addComponent(btnFree, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnNew, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(11, 11, 11)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblFrom)
                    .addComponent(spnFrom, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblRange)
                    .addComponent(btnLoad, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(11, 11, 11)
                .addComponent(scrBookings, 85, 166, Short.MAX_VALUE)
                .addGap(11, 11, 11)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnMove, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnReject, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnAccept, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnComplete, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(11, 11, 11)
                .addComponent(lblWork)
                .addGap(11, 11, 11)
                .addComponent(scrWork, 68, 125, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnLoadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoadActionPerformed
        load();
    }//GEN-LAST:event_btnLoadActionPerformed

    private void btnNewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewActionPerformed
        new BookingForm(this, api, null, null).setVisible(true);
        load();
    }//GEN-LAST:event_btnNewActionPerformed

    private void btnFreeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFreeActionPerformed
        new AvailabilityForm(this, api).setVisible(true);
        load();
    }//GEN-LAST:event_btnFreeActionPerformed

    private void btnAcceptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAcceptActionPerformed
        decide("ACCEPT");
    }//GEN-LAST:event_btnAcceptActionPerformed

    private void btnRejectActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRejectActionPerformed
        decide("REJECT");
    }//GEN-LAST:event_btnRejectActionPerformed

    private void btnMoveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMoveActionPerformed
        JsonNode b = Ui.need(tblBookings);
        if (b == null) return;
        new BookingForm(this, api, partner(b), b).setVisible(true);
        load();
    }//GEN-LAST:event_btnMoveActionPerformed

    private void btnCompleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCompleteActionPerformed
        decide("COMPLETE");
    }//GEN-LAST:event_btnCompleteActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        if (Ui.ask(this, "Hủy buổi hẹn này?")) decide("CANCEL");
    }//GEN-LAST:event_btnCancelActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAccept;
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnComplete;
    private javax.swing.JButton btnFree;
    private javax.swing.JButton btnLoad;
    private javax.swing.JButton btnMove;
    private javax.swing.JButton btnNew;
    private javax.swing.JButton btnReject;
    private javax.swing.JLabel lblFrom;
    private javax.swing.JLabel lblRange;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblWork;
    private javax.swing.JScrollPane scrBookings;
    private javax.swing.JScrollPane scrWork;
    private javax.swing.JSpinner spnFrom;
    private javax.swing.JTable tblBookings;
    private javax.swing.JTable tblWork;
    // End of variables declaration//GEN-END:variables
}
