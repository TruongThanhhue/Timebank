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

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Thông báo");

        chkUnread.setBackground(new java.awt.Color(255, 255, 255));
        chkUnread.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkUnread.setForeground(new java.awt.Color(23, 47, 60));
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
        tblNews.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblNews.setForeground(new java.awt.Color(23, 47, 60));
        tblNews.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblNews.setRowHeight(36);
        tblNews.setShowVerticalLines(false);
        tblNews.setFillsViewportHeight(true);
        tblNews.setGridColor(new java.awt.Color(223, 232, 235));
        tblNews.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblNews.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrNews.setViewportView(tblNews);

        btnOpen.setBackground(new java.awt.Color(8, 126, 115));
        btnOpen.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/open-w.png"))); // NOI18N
        btnOpen.setText("Mở mục liên quan");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });

        btnRead.setBackground(new java.awt.Color(255, 255, 255));
        btnRead.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnRead.setForeground(new java.awt.Color(7, 111, 101));
        btnRead.setText("Đánh dấu đã đọc");
        btnRead.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReadActionPerformed(evt);
            }
        });

        btnReadAll.setBackground(new java.awt.Color(255, 255, 255));
        btnReadAll.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnReadAll.setForeground(new java.awt.Color(7, 111, 101));
        btnReadAll.setText("Đọc hết");
        btnReadAll.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReadAllActionPerformed(evt);
            }
        });

        btnMore.setBackground(new java.awt.Color(255, 255, 255));
        btnMore.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnMore.setForeground(new java.awt.Color(7, 111, 101));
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
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(chkUnread)
                    .addComponent(scrNews, 0, 600, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnOpen)
                        .addGap(9, 9, 9)
                        .addComponent(btnRead)
                        .addGap(9, 9, 9)
                        .addComponent(btnReadAll)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnMore)))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(chkUnread)
                .addGap(10, 10, 10)
                .addComponent(scrNews, 0, 460, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnOpen, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnRead, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnReadAll, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnMore, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void chkUnreadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_chkUnreadActionPerformed
        load();
    }//GEN-LAST:event_chkUnreadActionPerformed

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        JsonNode n = Ui.need(tblNews);
        if (n == null) return;
        follow(this,api,n);
    }//GEN-LAST:event_btnOpenActionPerformed

    public static void follow(java.awt.Component origin, Api api, JsonNode n) {
        MainForm main = MainForm.of(origin);
        Ui.act(origin, () -> api.put("/me/notifications/" + n.get("id").asText() + "/read", null), () -> {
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
    }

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
