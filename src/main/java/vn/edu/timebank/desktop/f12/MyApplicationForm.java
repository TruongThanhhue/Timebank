package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f03.ChatForm;

/** F12 · Đơn ứng tuyển tôi đã gửi. */
public class MyApplicationForm extends javax.swing.JPanel {
    private final Api api;
    private int page;

    public MyApplicationForm(Api api) {
        this.api = api;
        initComponents();
        tblApplications.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) updateActions();
        });
        updateActions();
        load();
    }

    private void updateActions() {
        var selection = Ui.selected(tblApplications);
        btnChat.setEnabled(selection != null);
        btnOpen.setEnabled(selection != null);
        btnWithdraw.setEnabled(selection != null && (selection.path("undoable").asBoolean()
                || "SUBMITTED".equals(selection.path("status").asText())));
    }

    private void load() {
        Ui.run(this, () -> api.get("/me/job-applications?size=20&page=" + page), r -> {
            Ui.fill(tblApplications, r.get("items"), a -> new Object[]{Ui.text(a.get("jobTitle")), Ui.text(a.get("message")), Ui.time(a.get("submittedAt")), Ui.vi(a.get("status"))});
            updateActions();
            lblPage.setText("Trang " + (page + 1));
            btnPrev.setEnabled(page > 0);
            btnNext.setEnabled(r.get("hasNext").asBoolean());
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        scrApplications = new javax.swing.JScrollPane();
        tblApplications = new javax.swing.JTable();
        btnChat = new javax.swing.JButton();
        btnOpen = new javax.swing.JButton();
        btnWithdraw = new javax.swing.JButton();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Đơn tôi gửi");

        tblApplications.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Việc", "Lời nhắn", "Gửi lúc", "Trạng thái"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblApplications.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblApplications.setForeground(new java.awt.Color(23, 47, 60));
        tblApplications.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblApplications.setRowHeight(36);
        tblApplications.setShowVerticalLines(false);
        tblApplications.setFillsViewportHeight(true);
        tblApplications.setGridColor(new java.awt.Color(223, 232, 235));
        tblApplications.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblApplications.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrApplications.setViewportView(tblApplications);

        btnChat.setBackground(new java.awt.Color(8, 126, 115));
        btnChat.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnChat.setForeground(new java.awt.Color(255, 255, 255));
        btnChat.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/chat-w.png"))); // NOI18N
        btnChat.setText("Nhắn tin, thương lượng");
        btnChat.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnChatActionPerformed(evt);
            }
        });

        btnOpen.setBackground(new java.awt.Color(255, 255, 255));
        btnOpen.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOpen.setForeground(new java.awt.Color(7, 111, 101));
        btnOpen.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/open-t.png"))); // NOI18N
        btnOpen.setText("Xem tin");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });

        btnWithdraw.setBackground(new java.awt.Color(255, 255, 255));
        btnWithdraw.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnWithdraw.setForeground(new java.awt.Color(166, 59, 50));
        btnWithdraw.setText("Rút đơn");
        btnWithdraw.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnWithdrawActionPerformed(evt);
            }
        });

        btnPrev.setBackground(new java.awt.Color(255, 255, 255));
        btnPrev.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPrev.setForeground(new java.awt.Color(7, 111, 101));
        btnPrev.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/left-t.png"))); // NOI18N
        btnPrev.setText("Trang trước");
        btnPrev.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrevActionPerformed(evt);
            }
        });

        lblPage.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPage.setForeground(new java.awt.Color(83, 104, 118));
        lblPage.setText("Trang 1");

        btnNext.setBackground(new java.awt.Color(255, 255, 255));
        btnNext.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNext.setForeground(new java.awt.Color(7, 111, 101));
        btnNext.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/right-t.png"))); // NOI18N
        btnNext.setText("Trang sau");
        btnNext.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNextActionPerformed(evt);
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
                    .addComponent(scrApplications, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnChat)
                        .addGap(9, 9, 9)
                        .addComponent(btnOpen)
                        .addGap(9, 9, 9)
                        .addComponent(btnWithdraw)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnPrev)
                        .addGap(9, 9, 9)
                        .addComponent(lblPage)
                        .addGap(9, 9, 9)
                        .addComponent(btnNext)))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(scrApplications, 0, 480, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnChat, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnOpen, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnWithdraw, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnPrev, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPage)
                    .addComponent(btnNext, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnChatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnChatActionPerformed
        JsonNode a = Ui.need(tblApplications);
        if (a != null) MainForm.of(this).open(new ChatForm(api, a.get("id").asText()));
    }//GEN-LAST:event_btnChatActionPerformed

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        JsonNode a = Ui.need(tblApplications);
        if (a != null) new JobDetailForm(this, api, a.get("jobId").asText()).setVisible(true);
    }//GEN-LAST:event_btnOpenActionPerformed

    private void btnWithdrawActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnWithdrawActionPerformed
        JsonNode a = Ui.need(tblApplications);
        if (a != null && Ui.ask(this, "Rút đơn này?")) Ui.act(this, () -> api.post("/job-applications/" + a.get("id").asText() + "/withdraw", null), this::load);
    }//GEN-LAST:event_btnWithdrawActionPerformed

    private void btnPrevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevActionPerformed
        page--;
        load();
    }//GEN-LAST:event_btnPrevActionPerformed

    private void btnNextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextActionPerformed
        page++;
        load();
    }//GEN-LAST:event_btnNextActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnChat;
    private javax.swing.JButton btnNext;
    private javax.swing.JButton btnOpen;
    private javax.swing.JButton btnPrev;
    private javax.swing.JButton btnWithdraw;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrApplications;
    private javax.swing.JTable tblApplications;
    // End of variables declaration//GEN-END:variables
}
