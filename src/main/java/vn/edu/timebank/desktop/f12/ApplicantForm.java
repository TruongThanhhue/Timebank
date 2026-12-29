package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f03.ChatForm;
import vn.edu.timebank.desktop.f09.MemberForm;

/** F12 · Người đăng tin xem đơn, chọn hoặc từ chối. */
public class ApplicantForm extends javax.swing.JDialog {
    private final Api api;
    private final String job;
    private int page;

    public ApplicantForm(Component owner, Api api, JsonNode job) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.job = job.get("id").asText();
        initComponents();
        lblTitle.setText("Đơn cho: " + Ui.text(job.at("/terms/title")));
        Ui.place(this, owner);
        load();
    }

    private void load() {
        Ui.run(this, () -> api.get("/jobs/" + job + "/applications?page=" + page), r -> {
            Ui.fill(tblApplications, r.get("items"), a -> new Object[]{Ui.text(a.get("workerName")), Ui.text(a.get("message")), Ui.time(a.get("submittedAt")), Ui.vi(a.get("status"))});
            lblPage.setText("Trang " + (page + 1));
            btnPrev.setEnabled(page > 0);
            btnNext.setEnabled(r.get("hasNext").asBoolean());
        });
    }
    private void decide(String action) {
        JsonNode a = Ui.need(tblApplications);
        if (a != null) Ui.act(this, () -> api.post("/job-applications/" + a.get("id").asText() + "/" + action, null), this::load);
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();
        scrApplications = new javax.swing.JScrollPane();
        tblApplications = new javax.swing.JTable();
        btnClose = new javax.swing.JButton();
        btnProfile = new javax.swing.JButton();
        btnChat = new javax.swing.JButton();
        btnReject = new javax.swing.JButton();
        btnAccept = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Đơn ứng tuyển");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setText("Đơn ứng tuyển");
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N

        btnPrev.setText("Trang trước");
        btnPrev.setForeground(new java.awt.Color(7, 111, 101));
        btnPrev.setBackground(new java.awt.Color(255, 255, 255));
        btnPrev.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPrev.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/left-t.png"))); // NOI18N
        btnPrev.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrevActionPerformed(evt);
            }
        });

        lblPage.setText("Trang 1");
        lblPage.setForeground(new java.awt.Color(83, 104, 118));
        lblPage.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        btnNext.setText("Trang sau");
        btnNext.setForeground(new java.awt.Color(7, 111, 101));
        btnNext.setBackground(new java.awt.Color(255, 255, 255));
        btnNext.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNext.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/right-t.png"))); // NOI18N
        btnNext.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNextActionPerformed(evt);
            }
        });

        tblApplications.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Người ứng tuyển", "Lời nhắn", "Gửi lúc", "Trạng thái"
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

        btnClose.setText("Đóng");
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setBackground(new java.awt.Color(255, 255, 255));
        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnProfile.setText("Xem hồ sơ");
        btnProfile.setForeground(new java.awt.Color(7, 111, 101));
        btnProfile.setBackground(new java.awt.Color(255, 255, 255));
        btnProfile.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnProfile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/user-t.png"))); // NOI18N
        btnProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProfileActionPerformed(evt);
            }
        });

        btnChat.setText("Nhắn tin, thương lượng");
        btnChat.setForeground(new java.awt.Color(7, 111, 101));
        btnChat.setBackground(new java.awt.Color(255, 255, 255));
        btnChat.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnChat.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/chat-t.png"))); // NOI18N
        btnChat.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnChatActionPerformed(evt);
            }
        });

        btnReject.setText("Từ chối / bỏ chọn");
        btnReject.setForeground(new java.awt.Color(166, 59, 50));
        btnReject.setBackground(new java.awt.Color(255, 255, 255));
        btnReject.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnReject.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRejectActionPerformed(evt);
            }
        });

        btnAccept.setText("Chọn người này");
        btnAccept.setForeground(new java.awt.Color(255, 255, 255));
        btnAccept.setBackground(new java.awt.Color(8, 126, 115));
        btnAccept.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAccept.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAcceptActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlBodyLayout = new javax.swing.GroupLayout(pnlBody);
        pnlBody.setLayout(pnlBodyLayout);
        pnlBodyLayout.setHorizontalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(lblTitle, 120, 450, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnPrev)
                        .addGap(9, 9, 9)
                        .addComponent(lblPage)
                        .addGap(9, 9, 9)
                        .addComponent(btnNext))
                    .addComponent(scrApplications, 0, 850, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnClose)
                        .addGap(9, 9, 9)
                        .addComponent(btnProfile)
                        .addGap(9, 9, 9)
                        .addComponent(btnChat)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnReject)
                        .addGap(9, 9, 9)
                        .addComponent(btnAccept)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblTitle)
                    .addComponent(btnPrev, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPage)
                    .addComponent(btnNext, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(13, 13, 13)
                .addComponent(scrApplications, 120, 320, Short.MAX_VALUE)
                .addGap(13, 13, 13)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnProfile, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnChat, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnReject, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnAccept, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(20, 20, 20))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnAcceptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAcceptActionPerformed
        if (Ui.ask(this, "Chọn người này? Bước tiếp theo là ký quỹ trong Ký quỹ & hợp đồng.")) decide("accept");
    }//GEN-LAST:event_btnAcceptActionPerformed

    private void btnRejectActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRejectActionPerformed
        decide("reject");
    }//GEN-LAST:event_btnRejectActionPerformed

    private void btnChatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnChatActionPerformed
        JsonNode a = Ui.need(tblApplications);
        if (a != null) MainForm.of(this).open(new ChatForm(api, a.get("id").asText()));
    }//GEN-LAST:event_btnChatActionPerformed

    private void btnProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnProfileActionPerformed
        JsonNode a = Ui.need(tblApplications);
        if (a != null) new MemberForm(this, api, a.get("workerId").asText()).setVisible(true);
    }//GEN-LAST:event_btnProfileActionPerformed

    private void btnPrevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevActionPerformed
        page--;
        load();
    }//GEN-LAST:event_btnPrevActionPerformed

    private void btnNextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextActionPerformed
        page++;
        load();
    }//GEN-LAST:event_btnNextActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAccept;
    private javax.swing.JButton btnChat;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnNext;
    private javax.swing.JButton btnPrev;
    private javax.swing.JButton btnProfile;
    private javax.swing.JButton btnReject;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrApplications;
    private javax.swing.JTable tblApplications;
    // End of variables declaration//GEN-END:variables
}
