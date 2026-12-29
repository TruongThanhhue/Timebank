package vn.edu.timebank.desktop.f15;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f03.ChatForm;
import vn.edu.timebank.desktop.f04.ScheduleForm;
import vn.edu.timebank.desktop.f05.RewardForm;
import vn.edu.timebank.desktop.f06.StatementForm;
import vn.edu.timebank.desktop.f07.RatingForm;
import vn.edu.timebank.desktop.f08.ReportAdminForm;
import vn.edu.timebank.desktop.f08.ReportForm;
import vn.edu.timebank.desktop.f11.CredentialAdminForm;
import vn.edu.timebank.desktop.f11.CredentialForm;
import vn.edu.timebank.desktop.f12.MyApplicationForm;
import vn.edu.timebank.desktop.f13.EscrowForm;

/** F15 · Hộp thông báo. */
public class NotificationForm extends javax.swing.JPanel {
    private static final Map<String, String> KINDS = Map.ofEntries(Map.entry("GENERAL", "Chung"), Map.entry("WALLET", "Ví"), Map.entry("JOBS", "Việc làm"), Map.entry("CHAT", "Tin nhắn"),
            Map.entry("SCHEDULE", "Lịch hẹn"), Map.entry("ESCROW", "Ký quỹ"), Map.entry("REWARD", "Ưu đãi"), Map.entry("REVIEW", "Đánh giá"), Map.entry("REPORT", "Tố cáo"),
            Map.entry("CREDENTIAL", "Chứng chỉ"), Map.entry("RISK", "Giám sát"));
    private final Api api;
    private com.fasterxml.jackson.databind.node.ArrayNode rows;

    public NotificationForm(Api api) {
        this.api = api;
        initComponents();
        load();
    }

    private void load() {
        rows = null;
        more();
    }
    private void more() {
        String query = Api.query("unread", chkUnread.isSelected(), "size", 30, "before", rows == null ? null : rows.get(rows.size() - 1).get("id").asText());
        Ui.run(this, () -> api.get("/me/notifications" + query), page -> {
            if (rows == null) rows = (com.fasterxml.jackson.databind.node.ArrayNode) page;
            else rows.addAll((com.fasterxml.jackson.databind.node.ArrayNode) page);
            btnMore.setEnabled(page.size() == 30);
            Ui.fill(tblNews, rows, n -> new Object[]{Ui.text(n.get("body")), KINDS.getOrDefault(Ui.text(n.get("category")), "Chung"), Ui.time(n.get("at")), Ui.blank(n.get("readAt")) ? "Mới" : "Đã đọc"});
        });
    }
    private void changed() {
        load();
        MainForm.of(this).refresh();
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        chkUnread = new javax.swing.JCheckBox();
        scrNews = new javax.swing.JScrollPane();
        tblNews = new javax.swing.JTable();
        btnOpen = new javax.swing.JButton();
        btnRead = new javax.swing.JButton();
        btnReadAll = new javax.swing.JButton();
        btnMore = new javax.swing.JButton();

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Thông báo");

        chkUnread.setText("Chỉ hiện thông báo chưa đọc");
        chkUnread.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                chkUnreadActionPerformed(evt);
            }
        });

        tblNews.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Nội dung", "Loại", "Lúc", "Tình trạng"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblNews.setRowHeight(26);
        tblNews.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrNews.setViewportView(tblNews);

        btnOpen.setBackground(new java.awt.Color(15, 118, 110));
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setText("Mở mục liên quan");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });

        btnRead.setText("Đánh dấu đã đọc");
        btnRead.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReadActionPerformed(evt);
            }
        });

        btnReadAll.setText("Đọc hết");
        btnReadAll.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReadAllActionPerformed(evt);
            }
        });

        btnMore.setText("Xem cũ hơn");
        btnMore.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMoreActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addComponent(chkUnread)
                    .addComponent(scrNews, 0, 600, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnOpen)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnRead)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnReadAll)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnMore)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(chkUnread)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrNews, 0, 460, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnOpen)
                    .addComponent(btnRead)
                    .addComponent(btnReadAll)
                    .addComponent(btnMore))
                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    private void chkUnreadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_chkUnreadActionPerformed
        load();
    }//GEN-LAST:event_chkUnreadActionPerformed

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        JsonNode n = Ui.need(tblNews);
        if (n == null) return;
        MainForm main = MainForm.of(this);
        Ui.act(this, () -> api.put("/me/notifications/" + n.get("id").asText() + "/read", null), () -> {
            main.open(switch (Ui.text(n.get("category"))) {
                case "WALLET" -> new StatementForm(api);
                case "JOBS" -> new MyApplicationForm(api);
                case "CHAT" -> new ChatForm(api, null);
                case "SCHEDULE" -> new ScheduleForm(api);
                case "ESCROW" -> new EscrowForm(api);
                case "REWARD" -> new RewardForm(api);
                case "REVIEW" -> new RatingForm(api);
                case "REPORT" -> api.isAdmin() ? new ReportAdminForm(api) : new ReportForm(api);
                case "CREDENTIAL" -> api.isAdmin() ? new CredentialAdminForm(api) : new CredentialForm(api);
                case "RISK" -> api.isAdmin() ? new RiskForm(api) : new NotificationForm(api);
                default -> new NotificationForm(api);
            });
            main.refresh();
        });
    }//GEN-LAST:event_btnOpenActionPerformed

    private void btnReadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReadActionPerformed
        JsonNode n = Ui.need(tblNews);
        if (n != null) Ui.act(this, () -> api.put("/me/notifications/" + n.get("id").asText() + "/read", null), this::changed);
    }//GEN-LAST:event_btnReadActionPerformed

    private void btnReadAllActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReadAllActionPerformed
        Ui.act(this, () -> api.put("/me/notifications/read-all?through=" + api.get("/me/notifications/status").get("newest").asText(), null), this::changed);
    }//GEN-LAST:event_btnReadAllActionPerformed

    private void btnMoreActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMoreActionPerformed
        more();
    }//GEN-LAST:event_btnMoreActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnMore;
    private javax.swing.JButton btnOpen;
    private javax.swing.JButton btnRead;
    private javax.swing.JButton btnReadAll;
    private javax.swing.JCheckBox chkUnread;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrNews;
    private javax.swing.JTable tblNews;
    // End of variables declaration//GEN-END:variables
}
