package vn.edu.timebank.desktop.f02;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f09.MemberForm;

/** F02 · Người làm hợp với một tin của tôi, mời ứng tuyển. */
public class MatchWorkerForm extends javax.swing.JDialog {
    private final Api api;
    private final String job;

    public MatchWorkerForm(Component owner, Api api, JsonNode job) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.job = job.get("id").asText();
        initComponents();
        lblTitle.setText("Người hợp với: " + Ui.text(job.at("/terms/title")));
        Ui.place(this, owner);
        load();
    }

    private void load() {
        Ui.run(this, () -> api.get("/matching/jobs/" + job + "/workers"), rows -> Ui.fill(tblWorkers, rows, w -> new Object[]{
            w.get("score").asInt(), Ui.text(w.get("name")), MatchJobForm.why(w), w.get("invited").asBoolean() ? "Đã mời" : ""}));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        scrWorkers = new javax.swing.JScrollPane();
        tblWorkers = new javax.swing.JTable();
        btnClose = new javax.swing.JButton();
        btnProfile = new javax.swing.JButton();
        btnInvite = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Gợi ý người làm");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Người hợp với tin");

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Chỉ gồm người có kỹ năng này và tự bật gợi ý.");

        tblWorkers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Điểm hợp", "Tên", "Lý do gợi ý", "Đã mời"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblWorkers.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblWorkers.setForeground(new java.awt.Color(23, 47, 60));
        tblWorkers.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblWorkers.setRowHeight(36);
        tblWorkers.setShowVerticalLines(false);
        tblWorkers.setFillsViewportHeight(true);
        tblWorkers.setGridColor(new java.awt.Color(223, 232, 235));
        tblWorkers.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblWorkers.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrWorkers.setViewportView(tblWorkers);

        btnClose.setBackground(new java.awt.Color(255, 255, 255));
        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnProfile.setBackground(new java.awt.Color(255, 255, 255));
        btnProfile.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnProfile.setForeground(new java.awt.Color(7, 111, 101));
        btnProfile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/user-t.png"))); // NOI18N
        btnProfile.setText("Xem hồ sơ");
        btnProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProfileActionPerformed(evt);
            }
        });

        btnInvite.setBackground(new java.awt.Color(8, 126, 115));
        btnInvite.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnInvite.setForeground(new java.awt.Color(255, 255, 255));
        btnInvite.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/user-w.png"))); // NOI18N
        btnInvite.setText("Mời ứng tuyển");
        btnInvite.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnInviteActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlBodyLayout = new javax.swing.GroupLayout(pnlBody);
        pnlBody.setLayout(pnlBodyLayout);
        pnlBodyLayout.setHorizontalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, 786, Short.MAX_VALUE)
                    .addComponent(lblHint, 0, 786, Short.MAX_VALUE)
                    .addComponent(scrWorkers, 430, 786, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnClose)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnProfile)
                        .addGap(9, 9, 9)
                        .addComponent(btnInvite)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle)
                .addGap(4, 4, 4)
                .addComponent(lblHint)
                .addGap(14, 14, 14)
                .addComponent(scrWorkers, 116, 314, Short.MAX_VALUE)
                .addGap(14, 14, 14)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnProfile, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnInvite, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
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

    private void btnInviteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnInviteActionPerformed
        JsonNode worker = Ui.need(tblWorkers);
        if (worker != null) Ui.act(this, () -> api.post("/matching/jobs/" + job + "/workers/" + worker.get("id").asText() + "/invite", null), this::load);
    }//GEN-LAST:event_btnInviteActionPerformed

    private void btnProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnProfileActionPerformed
        JsonNode worker = Ui.need(tblWorkers);
        if (worker != null) new MemberForm(this, api, worker.get("id").asText()).setVisible(true);
    }//GEN-LAST:event_btnProfileActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnInvite;
    private javax.swing.JButton btnProfile;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrWorkers;
    private javax.swing.JTable tblWorkers;
    // End of variables declaration//GEN-END:variables
}
