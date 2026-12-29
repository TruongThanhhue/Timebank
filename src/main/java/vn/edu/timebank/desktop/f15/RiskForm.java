package vn.edu.timebank.desktop.f15;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.StringJoiner;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F15 · Quản trị viên theo dõi dấu hiệu buôn điểm và nhiều tài khoản. */
public class RiskForm extends javax.swing.JPanel {
    private final Api api;

    public RiskForm(Api api) {
        this.api = api;
        initComponents();
        Ui.onSelect(tblAlerts, a -> txtDetail.setText(detail(a)));
        load();
    }

    private void load() {
        txtDetail.setText("Chọn một cảnh báo để xem các hợp đồng liên quan.");
        Ui.run(this, () -> new JsonNode[]{api.get("/admin/alerts"), api.get("/admin/suspects"), api.get("/admin/clones")}, r -> {
            Ui.fill(tblAlerts, r[0], a -> new Object[]{Ui.vi(a.get("kind")), Ui.vi(a.get("state")), names(a.get("members")), a.get("total").asInt(), a.get("volume").asLong(), Ui.time(a.get("foundAt")), Ui.text(a.get("reviewer"))});
            Ui.fill(tblSuspects, r[1], s -> new Object[]{Ui.text(s.get("member_a")), Ui.text(s.get("member_b")), s.get("contracts").asInt(), s.get("aHired").asInt(), s.get("bHired").asInt(), s.get("volume").asLong(), Ui.time(s.get("latest"))});
            Ui.fill(tblClones, r[2], c -> new Object[]{Ui.text(c.get("mailbox")), names(c.get("members"))});
        });
    }
    private static String names(JsonNode members) {
        var text = new StringJoiner(", ");
        for (JsonNode m : members) text.add(m.has("name") ? m.get("name").asText() : m.asText());
        return text.toString();
    }
    private static String detail(JsonNode a) {
        var text = new StringBuilder(Ui.blank(a.get("mailbox")) ? "" : "Hộp thư: " + Ui.text(a.get("mailbox")) + "\n");
        for (JsonNode m : a.get("members")) text.append(Ui.text(m.get("name"))).append(": ").append(m.get("coins").asText()).append(" TimeCoin").append(m.get("active").asBoolean() ? "" : ", đã khóa").append('\n');
        for (JsonNode c : a.get("contracts")) text.append(Ui.time(c.get("at"))).append(" · ").append(Ui.text(c.get("from"))).append(" thuê ").append(Ui.text(c.get("to"))).append(" · ").append(Ui.text(c.get("title"))).append(" · ").append(c.get("amount").asText()).append('\n');
        for (JsonNode p : a.get("penalties")) text.append("Đã phạt ").append(Ui.text(p.get("name"))).append(": ").append(p.get("coins").asText()).append(" TimeCoin, ").append(p.get("stars").asText()).append(" sao").append(p.get("locked").asBoolean() ? ", khóa" : "").append(". ").append(Ui.text(p.get("reason"))).append('\n');
        return text + (Ui.blank(a.get("reason")) ? "" : "Lý do: " + Ui.text(a.get("reason")));
    }
    private void mark(String state, String reason) {
        JsonNode a = Ui.need(tblAlerts);
        if (a != null) Ui.act(this, () -> api.put("/admin/alerts/" + a.get("id").asText(), Api.body("state", state, "reason", reason)), this::load);
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        tabRisk = new javax.swing.JTabbedPane();
        pnlAlerts = new javax.swing.JPanel();
        scrAlerts = new javax.swing.JScrollPane();
        tblAlerts = new javax.swing.JTable();
        scrDetail = new javax.swing.JScrollPane();
        txtDetail = new javax.swing.JTextArea();
        btnScan = new javax.swing.JButton();
        btnSeen = new javax.swing.JButton();
        btnPenalty = new javax.swing.JButton();
        btnDismiss = new javax.swing.JButton();
        pnlSuspects = new javax.swing.JPanel();
        scrSuspects = new javax.swing.JScrollPane();
        tblSuspects = new javax.swing.JTable();
        pnlClones = new javax.swing.JPanel();
        scrClones = new javax.swing.JScrollPane();
        tblClones = new javax.swing.JTable();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Giám sát gian lận");

        tabRisk.setForeground(new java.awt.Color(23, 47, 60));
        tabRisk.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N

        pnlAlerts.setBackground(new java.awt.Color(255, 255, 255));

        tblAlerts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Dấu hiệu", "Trạng thái", "Thành viên", "Số hợp đồng", "TimeCoin", "Phát hiện lúc", "Người xử lý"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblAlerts.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblAlerts.setForeground(new java.awt.Color(23, 47, 60));
        tblAlerts.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblAlerts.setRowHeight(36);
        tblAlerts.setShowVerticalLines(false);
        tblAlerts.setFillsViewportHeight(true);
        tblAlerts.setGridColor(new java.awt.Color(223, 232, 235));
        tblAlerts.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblAlerts.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrAlerts.setViewportView(tblAlerts);

        txtDetail.setColumns(20);
        txtDetail.setEditable(false);
        txtDetail.setLineWrap(true);
        txtDetail.setRows(4);
        txtDetail.setWrapStyleWord(true);
        txtDetail.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtDetail.setForeground(new java.awt.Color(23, 47, 60));
        scrDetail.setViewportView(txtDetail);

        btnScan.setBackground(new java.awt.Color(8, 126, 115));
        btnScan.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnScan.setForeground(new java.awt.Color(255, 255, 255));
        btnScan.setText("Quét ngay");
        btnScan.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnScanActionPerformed(evt);
            }
        });

        btnSeen.setBackground(new java.awt.Color(255, 255, 255));
        btnSeen.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSeen.setForeground(new java.awt.Color(7, 111, 101));
        btnSeen.setText("Đã xem");
        btnSeen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSeenActionPerformed(evt);
            }
        });

        btnPenalty.setBackground(new java.awt.Color(255, 255, 255));
        btnPenalty.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPenalty.setForeground(new java.awt.Color(7, 111, 101));
        btnPenalty.setText("Phạt thành viên");
        btnPenalty.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPenaltyActionPerformed(evt);
            }
        });

        btnDismiss.setBackground(new java.awt.Color(255, 255, 255));
        btnDismiss.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnDismiss.setForeground(new java.awt.Color(166, 59, 50));
        btnDismiss.setText("Bỏ qua");
        btnDismiss.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDismissActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlAlertsLayout = new javax.swing.GroupLayout(pnlAlerts);
        pnlAlerts.setLayout(pnlAlertsLayout);
        pnlAlertsLayout.setHorizontalGroup(
            pnlAlertsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAlertsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlAlertsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrAlerts, 0, 600, Short.MAX_VALUE)
                    .addComponent(scrDetail, 0, 760, Short.MAX_VALUE)
                    .addGroup(pnlAlertsLayout.createSequentialGroup()
                        .addComponent(btnScan)
                        .addGap(9, 9, 9)
                        .addComponent(btnSeen)
                        .addGap(9, 9, 9)
                        .addComponent(btnPenalty)
                        .addGap(9, 9, 9)
                        .addComponent(btnDismiss)))
                .addGap(16, 16, 16))
        );
        pnlAlertsLayout.setVerticalGroup(
            pnlAlertsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlAlertsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrAlerts, 0, 220, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addComponent(scrDetail, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addGroup(pnlAlertsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnScan, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSeen, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnPenalty, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnDismiss, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );

        tabRisk.addTab("Cảnh báo", pnlAlerts);

        pnlSuspects.setBackground(new java.awt.Color(255, 255, 255));

        tblSuspects.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Thành viên A", "Thành viên B", "Số hợp đồng", "A thuê B", "B thuê A", "TimeCoin", "Gần nhất"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblSuspects.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblSuspects.setForeground(new java.awt.Color(23, 47, 60));
        tblSuspects.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblSuspects.setRowHeight(36);
        tblSuspects.setShowVerticalLines(false);
        tblSuspects.setFillsViewportHeight(true);
        tblSuspects.setGridColor(new java.awt.Color(223, 232, 235));
        tblSuspects.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblSuspects.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrSuspects.setViewportView(tblSuspects);

        javax.swing.GroupLayout pnlSuspectsLayout = new javax.swing.GroupLayout(pnlSuspects);
        pnlSuspects.setLayout(pnlSuspectsLayout);
        pnlSuspectsLayout.setHorizontalGroup(
            pnlSuspectsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSuspectsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrSuspects, 0, 600, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
        pnlSuspectsLayout.setVerticalGroup(
            pnlSuspectsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSuspectsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrSuspects, 0, 400, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );

        tabRisk.addTab("Cặp thuê qua lại", pnlSuspects);

        pnlClones.setBackground(new java.awt.Color(255, 255, 255));

        tblClones.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Hộp thư", "Thành viên"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblClones.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblClones.setForeground(new java.awt.Color(23, 47, 60));
        tblClones.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblClones.setRowHeight(36);
        tblClones.setShowVerticalLines(false);
        tblClones.setFillsViewportHeight(true);
        tblClones.setGridColor(new java.awt.Color(223, 232, 235));
        tblClones.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblClones.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrClones.setViewportView(tblClones);

        javax.swing.GroupLayout pnlClonesLayout = new javax.swing.GroupLayout(pnlClones);
        pnlClones.setLayout(pnlClonesLayout);
        pnlClonesLayout.setHorizontalGroup(
            pnlClonesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlClonesLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrClones, 0, 600, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
        pnlClonesLayout.setVerticalGroup(
            pnlClonesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlClonesLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrClones, 0, 400, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );

        tabRisk.addTab("Chung hộp thư", pnlClones);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(tabRisk, 0, 800, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(tabRisk, 0, 420, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnScanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnScanActionPerformed
        Ui.act(this, () -> api.post("/admin/alerts/scan", null), this::load);
    }//GEN-LAST:event_btnScanActionPerformed

    private void btnSeenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSeenActionPerformed
        mark("ACKNOWLEDGED", null);
    }//GEN-LAST:event_btnSeenActionPerformed

    private void btnPenaltyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPenaltyActionPerformed
        JsonNode a = Ui.need(tblAlerts);
        if (a == null) return;
        new PenaltyForm(this, api, a).setVisible(true);
        load();
    }//GEN-LAST:event_btnPenaltyActionPerformed

    private void btnDismissActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDismissActionPerformed
        String reason = Ui.selected(tblAlerts) == null ? "" : Ui.input(this, "Lý do bỏ qua (từ 10 ký tự):");
        if (reason != null) mark("DISMISSED", reason);
    }//GEN-LAST:event_btnDismissActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnDismiss;
    private javax.swing.JButton btnPenalty;
    private javax.swing.JButton btnScan;
    private javax.swing.JButton btnSeen;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlAlerts;
    private javax.swing.JPanel pnlClones;
    private javax.swing.JPanel pnlSuspects;
    private javax.swing.JScrollPane scrAlerts;
    private javax.swing.JScrollPane scrClones;
    private javax.swing.JScrollPane scrDetail;
    private javax.swing.JScrollPane scrSuspects;
    private javax.swing.JTabbedPane tabRisk;
    private javax.swing.JTable tblAlerts;
    private javax.swing.JTable tblClones;
    private javax.swing.JTable tblSuspects;
    private javax.swing.JTextArea txtDetail;
    // End of variables declaration//GEN-END:variables
}
