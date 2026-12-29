package vn.edu.timebank.desktop.f11;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F11 · Chứng thực có chữ ký số: xem, cấp, đình chỉ, mở lại, thu hồi. */
public class ProofForm extends javax.swing.JDialog {
    private final Api api;
    private final String path;
    private int revision;
    private JsonNode proof;

    public ProofForm(Component owner, Api api, JsonNode item) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        path = "/credentials/" + item.get("id").asText();
        initComponents();
        lblTitle.setText(Ui.text(item.get("title")));
        Ui.place(this, owner);
        load();
    }

    private void load() {
        Ui.run(this, () -> new JsonNode[]{api.get(path + "/review"), api.get(path + "/proof")}, r -> {
            revision = r[0].get("revision").asInt();
            proof = r[1];
            String state = proof.get("state").asText();
            boolean manage = proof.get("canManage").asBoolean(), active = state.equals("ACTIVE"), paused = state.equals("SUSPENDED");
            txtProof.setText(Ui.vi(state) + (Ui.blank(proof.get("credentialId")) ? "\nQuyết định duyệt chưa cấp quyền nhận việc, cần cấp chứng thực." : "\nĐã kiểm tra chữ ký và chuỗi sự kiện.\nMã chứng thực: " + Ui.text(proof.get("credentialId"))
                    + "\nKhóa: " + Ui.text(proof.get("keyId")) + ", sự kiện số " + proof.get("sequence").asText() + ", lúc " + Ui.time(proof.get("changedAt")) + "\nSHA-256: " + Ui.text(proof.get("eventHash")))
                    + (Ui.blank(proof.get("reason")) ? "" : "\nLý do: " + Ui.text(proof.get("reason"))));
            btnIssue.setVisible(manage && state.equals("UNISSUED"));
            btnSuspend.setVisible(manage && active);
            btnResume.setVisible(manage && paused);
            btnRevoke.setVisible(manage && (active || paused));
            lblReason.setVisible(manage && (active || paused));
            txtReason.setVisible(manage && (active || paused));
        });
    }
    private void change(String action) {
        var body = Api.body("revision", revision, "expectedSequence", proof.get("sequence").asLong(), "action", action, "reason", txtReason.getText());
        Ui.act(this, () -> api.post(path + "/proof", body), this::load);
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        scrProof = new javax.swing.JScrollPane();
        txtProof = new javax.swing.JTextArea();
        lblReason = new javax.swing.JLabel();
        txtReason = new javax.swing.JTextField();
        btnIssue = new javax.swing.JButton();
        btnSuspend = new javax.swing.JButton();
        btnResume = new javax.swing.JButton();
        btnRevoke = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Chứng thực kỹ năng");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Chứng thực kỹ năng");

        txtProof.setColumns(20);
        txtProof.setEditable(false);
        txtProof.setLineWrap(true);
        txtProof.setRows(4);
        txtProof.setWrapStyleWord(true);
        txtProof.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtProof.setForeground(new java.awt.Color(23, 47, 60));
        scrProof.setViewportView(txtProof);

        lblReason.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblReason.setForeground(new java.awt.Color(23, 47, 60));
        lblReason.setText("Lý do");

        txtReason.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtReason.setForeground(new java.awt.Color(23, 47, 60));

        btnIssue.setBackground(new java.awt.Color(8, 126, 115));
        btnIssue.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnIssue.setForeground(new java.awt.Color(255, 255, 255));
        btnIssue.setText("Cấp chứng thực");
        btnIssue.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnIssueActionPerformed(evt);
            }
        });

        btnSuspend.setBackground(new java.awt.Color(255, 255, 255));
        btnSuspend.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSuspend.setForeground(new java.awt.Color(7, 111, 101));
        btnSuspend.setText("Đình chỉ");
        btnSuspend.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSuspendActionPerformed(evt);
            }
        });

        btnResume.setBackground(new java.awt.Color(255, 255, 255));
        btnResume.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnResume.setForeground(new java.awt.Color(7, 111, 101));
        btnResume.setText("Mở lại");
        btnResume.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnResumeActionPerformed(evt);
            }
        });

        btnRevoke.setBackground(new java.awt.Color(255, 255, 255));
        btnRevoke.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnRevoke.setForeground(new java.awt.Color(166, 59, 50));
        btnRevoke.setText("Thu hồi");
        btnRevoke.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRevokeActionPerformed(evt);
            }
        });

        btnClose.setBackground(new java.awt.Color(255, 255, 255));
        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlBodyLayout = new javax.swing.GroupLayout(pnlBody);
        pnlBody.setLayout(pnlBodyLayout);
        pnlBodyLayout.setHorizontalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(scrProof, 0, 520, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(lblReason)
                        .addGap(9, 9, 9)
                        .addComponent(txtReason, 0, 380, Short.MAX_VALUE))
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnIssue)
                        .addGap(9, 9, 9)
                        .addComponent(btnSuspend)
                        .addGap(9, 9, 9)
                        .addComponent(btnResume)
                        .addGap(9, 9, 9)
                        .addComponent(btnRevoke)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnClose)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(scrProof, 0, 160, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblReason)
                    .addComponent(txtReason, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnIssue, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSuspend, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnResume, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnRevoke, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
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

    private void btnIssueActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnIssueActionPerformed
        change("ISSUE");
    }//GEN-LAST:event_btnIssueActionPerformed

    private void btnSuspendActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSuspendActionPerformed
        change("SUSPEND");
    }//GEN-LAST:event_btnSuspendActionPerformed

    private void btnResumeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResumeActionPerformed
        change("RESUME");
    }//GEN-LAST:event_btnResumeActionPerformed

    private void btnRevokeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRevokeActionPerformed
        if (Ui.ask(this, "Thu hồi vĩnh viễn chứng thực này? Không khôi phục được.")) change("REVOKE");
    }//GEN-LAST:event_btnRevokeActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnIssue;
    private javax.swing.JButton btnResume;
    private javax.swing.JButton btnRevoke;
    private javax.swing.JButton btnSuspend;
    private javax.swing.JLabel lblReason;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrProof;
    private javax.swing.JTextArea txtProof;
    private javax.swing.JTextField txtReason;
    // End of variables declaration//GEN-END:variables
}
