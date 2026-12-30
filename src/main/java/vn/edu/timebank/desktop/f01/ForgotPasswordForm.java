package vn.edu.timebank.desktop.f01;

import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F01 · Nhập OTP và mật khẩu mới ngay trong Swing. */
public class ForgotPasswordForm extends javax.swing.JDialog {
    private final Api api;

    public ForgotPasswordForm(Component owner, Api api, String email) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        initComponents();
        txtEmail.setText(email);
        OtpInput.bind(txtOtp);
        getRootPane().setDefaultButton(btnSend);
        Ui.place(this, owner);
    }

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
        lblPassword = new javax.swing.JLabel();
        txtPassword = new javax.swing.JPasswordField();
        lblAgain = new javax.swing.JLabel();
        txtAgain = new javax.swing.JPasswordField();
        btnSend = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();
        btnReset = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Quên mật khẩu");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22));
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Quên mật khẩu");

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13));
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Nhập email và bấm Gửi mã OTP. Mã có hiệu lực trong 5 phút.");

        lblEmail.setFont(new java.awt.Font("Segoe UI", 1, 14));
        lblEmail.setForeground(new java.awt.Color(23, 47, 60));
        lblEmail.setText("Email đã đăng ký");

        txtEmail.setFont(new java.awt.Font("Segoe UI", 0, 14));
        txtEmail.setForeground(new java.awt.Color(23, 47, 60));

        lblOtp.setFont(new java.awt.Font("Segoe UI", 1, 14));
        lblOtp.setForeground(new java.awt.Color(23, 47, 60));
        lblOtp.setText("Mã OTP 6 số");

        txtOtp.setFont(new java.awt.Font("Consolas", 1, 21));
        txtOtp.setForeground(new java.awt.Color(7, 111, 101));
        txtOtp.setHorizontalAlignment(javax.swing.JTextField.CENTER);

        lblPassword.setFont(new java.awt.Font("Segoe UI", 1, 14));
        lblPassword.setForeground(new java.awt.Color(23, 47, 60));
        lblPassword.setText("Mật khẩu mới");

        txtPassword.setFont(new java.awt.Font("Segoe UI", 0, 14));
        txtPassword.setForeground(new java.awt.Color(23, 47, 60));

        lblAgain.setFont(new java.awt.Font("Segoe UI", 1, 14));
        lblAgain.setForeground(new java.awt.Color(23, 47, 60));
        lblAgain.setText("Nhập lại mật khẩu");

        txtAgain.setFont(new java.awt.Font("Segoe UI", 0, 14));
        txtAgain.setForeground(new java.awt.Color(23, 47, 60));

        btnSend.setFont(new java.awt.Font("Segoe UI", 1, 14));
        btnSend.setForeground(new java.awt.Color(7, 111, 101));
        btnSend.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/send-t.png")));
        btnSend.setText("Gửi mã OTP");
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

        btnReset.setBackground(new java.awt.Color(8, 126, 115));
        btnReset.setFont(new java.awt.Font("Segoe UI", 1, 14));
        btnReset.setForeground(new java.awt.Color(255, 255, 255));
        btnReset.setText("Đổi mật khẩu");
        btnReset.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnResetActionPerformed(evt);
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
                                .addComponent(lblOtp)
                                .addComponent(lblPassword)
                                .addComponent(lblAgain))
                            .addGap(18, 18, 18)
                            .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(txtEmail, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(txtOtp, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(txtPassword, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addComponent(txtAgain, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                        .addGroup(pnlBodyLayout.createSequentialGroup()
                            .addComponent(btnSend)
                            .addGap(0, 0, Short.MAX_VALUE)
                            .addComponent(btnClose)
                            .addGap(10, 10, 10)
                            .addComponent(btnReset)))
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
                    .addGap(12, 12, 12)
                    .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblPassword)
                        .addComponent(txtPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(12, 12, 12)
                    .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(lblAgain)
                        .addComponent(txtAgain, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(22, 22, 22)
                    .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                        .addComponent(btnSend, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnReset, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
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
        String email = txtEmail.getText().trim();
        if (email.isBlank()) { Ui.info(this, "Hãy nhập địa chỉ email đã đăng ký."); return; }
        Ui.run(this, () -> api.post("/auth/password/forgot", Api.body("email", email)), result -> {
            lblHint.setText("Nếu tài khoản tồn tại, hãy nhập OTP từ email mới nhất trong 5 phút.");
            txtOtp.setText("");
            OtpInput.cooldown(btnSend);
            getRootPane().setDefaultButton(btnReset);
            txtOtp.requestFocusInWindow();
        });
    }//GEN-LAST:event_btnSendActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnResetActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnResetActionPerformed
        String email = txtEmail.getText().trim();
        if (email.isBlank()) { Ui.info(this, "Hãy nhập địa chỉ email đã đăng ký."); return; }
        if (!OtpInput.complete(txtOtp)) return;
        String otp = txtOtp.getText(), password = new String(txtPassword.getPassword());
        if (!password.equals(new String(txtAgain.getPassword()))) {
            Ui.info(this, "Hai mật khẩu chưa giống nhau.");
            txtAgain.requestFocusInWindow();
            return;
        }
        Ui.act(this, () -> api.post("/auth/password/reset", Api.body("email", email, "otp", otp, "password", password)), () -> {
            Ui.info(this, "Đã đổi mật khẩu. Hãy đăng nhập lại.");
            dispose();
        });
    }//GEN-LAST:event_btnResetActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnReset;
    private javax.swing.JButton btnSend;
    private javax.swing.JLabel lblAgain;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblOtp;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JPasswordField txtAgain;
    private javax.swing.JPasswordField txtPassword;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtOtp;
    // End of variables declaration//GEN-END:variables
}
