package vn.edu.timebank.desktop.f01;

import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F01 · Xác minh địa chỉ hiện tại hoặc xác nhận đổi sang địa chỉ mới. */
public class VerifyEmailForm extends javax.swing.JDialog {
    private final Api api;
    private final boolean change;
    private boolean verified;

    public VerifyEmailForm(Component owner, Api api, String email, boolean change, boolean justSent) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.change = change;
        initComponents();
        txtEmail.setText(email);
        txtEmail.setEditable(api.memberId() == null);
        btnSend.setVisible(api.memberId() != null);
        if (change) {
            setTitle("Xác nhận đổi email");
            lblTitle.setText("Xác nhận đổi email");
            lblEmail.setText("Email mới");
            btnVerify.setText("Xác nhận đổi");
        }
        if (justSent) OtpInput.cooldown(btnSend);
        OtpInput.bind(txtOtp);
        getRootPane().setDefaultButton(btnVerify);
        Ui.place(this, owner);
        javax.swing.SwingUtilities.invokeLater(() -> (txtEmail.getText().isBlank() ? txtEmail : txtOtp).requestFocusInWindow());
    }

    public boolean verified() { return verified; }

    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        lblEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        lblOtp = new javax.swing.JLabel();
        txtOtp = new javax.swing.JTextField();
        btnSend = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();
        btnVerify = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Xác minh email");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Xác minh email");

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Nhập mã trong email mới nhất. Mã có hiệu lực 5 phút và chỉ dùng một lần.");

        lblEmail.setFont(new java.awt.Font("Segoe UI", 1, 14));
        lblEmail.setForeground(new java.awt.Color(23, 47, 60));
        lblEmail.setText("Email");

        txtEmail.setFont(new java.awt.Font("Segoe UI", 0, 14));
        txtEmail.setForeground(new java.awt.Color(23, 47, 60));

        lblOtp.setFont(new java.awt.Font("Segoe UI", 1, 14));
        lblOtp.setForeground(new java.awt.Color(23, 47, 60));
        lblOtp.setText("Mã OTP 6 số");

        txtOtp.setFont(new java.awt.Font("Consolas", 1, 21));
        txtOtp.setForeground(new java.awt.Color(7, 111, 101));
        txtOtp.setHorizontalAlignment(javax.swing.JTextField.CENTER);

        btnSend.setFont(new java.awt.Font("Segoe UI", 1, 14));
        btnSend.setForeground(new java.awt.Color(7, 111, 101));
        btnSend.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/send-t.png")));
        btnSend.setText("Gửi lại OTP");
        btnSend.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSendActionPerformed(evt);
            }
        });

        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14));
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnVerify.setBackground(new java.awt.Color(8, 126, 115));
        btnVerify.setFont(new java.awt.Font("Segoe UI", 1, 14));
        btnVerify.setForeground(new java.awt.Color(255, 255, 255));
        btnVerify.setText("Xác minh");
        btnVerify.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnVerifyActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlBodyLayout = new javax.swing.GroupLayout(pnlBody);
        pnlBody.setLayout(pnlBodyLayout);
        pnlBodyLayout.setHorizontalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlBodyLayout.createSequentialGroup()
                    .addGap(24, 24, 24)
                    .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(lblHint, 0, 478, Short.MAX_VALUE)
                        .addGroup(pnlBodyLayout.createSequentialGroup()
                            .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(lblEmail)
                                .addComponent(lblOtp))
                            .addGap(18, 18, 18)
                            .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(txtEmail, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(txtOtp, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                        .addGroup(pnlBodyLayout.createSequentialGroup()
                            .addComponent(btnSend)
                            .addGap(0, 0, Short.MAX_VALUE)
                            .addComponent(btnClose)
                            .addGap(10, 10, 10)
                            .addComponent(btnVerify)))
                    .addGap(24, 24, 24))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlBodyLayout.createSequentialGroup()
                    .addGap(22, 22, 22)
                    .addComponent(lblTitle)
                    .addGap(6, 6, 6)
                    .addComponent(lblHint)
                    .addGap(20, 20, 20)
                    .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblEmail)
                        .addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(12, 12, 12)
                    .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblOtp)
                        .addComponent(txtOtp, javax.swing.GroupLayout.PREFERRED_SIZE, 42, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(22, 22, 22)
                    .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(btnSend, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnVerify, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(22, 22, 22))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnSendActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSendActionPerformed
        String route = change ? "/account/email/resend" : "/account/verification";
        Ui.act(this, () -> api.post(route, null), () -> {
            txtOtp.setText("");
            lblHint.setText("Đã gửi lại mã. Hãy nhập OTP mới nhất trong vòng 5 phút.");
            OtpInput.cooldown(btnSend);
            txtOtp.requestFocusInWindow();
        });
    }//GEN-LAST:event_btnSendActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnVerifyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnVerifyActionPerformed
        String email = txtEmail.getText().trim();
        if (email.isBlank()) { Ui.info(this, "Hãy nhập địa chỉ email."); return; }
        if (!OtpInput.complete(txtOtp)) return;
        String otp = txtOtp.getText();
        String path = change ? "/account/email/confirm" : "/auth/email/verify";
        var body = change ? Api.body("otp", otp) : Api.body("email", email, "otp", otp);
        Ui.act(this, () -> api.post(path, body), () -> {
            verified = true;
            if (!change) Ui.info(this, "Đã xác minh email.");
            dispose();
        });
    }//GEN-LAST:event_btnVerifyActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSend;
    private javax.swing.JButton btnVerify;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblOtp;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtOtp;
    // End of variables declaration//GEN-END:variables
}
