package vn.edu.timebank.desktop.f01;

import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.Ui;

import vn.edu.timebank.desktop.LocalServer;

import java.awt.*;
import javax.swing.*;
import static vn.edu.timebank.desktop.Style.*;

/** F01 · Đăng nhập. Form đầu tiên khi chạy chương trình. */
public class LoginForm extends javax.swing.JFrame {
    private final Api api = new Api();

    public LoginForm() {
        initComponents();
        Ui.options(cboSample, "", "Chọn để điền nhanh", "mai@demo.test", "Mai · có việc đã làm", "bao@demo.test", "Bảo · đang ứng tuyển tin của Mai",
                "ha@demo.test", "Hà · đăng nhiều tin", "nam@demo.test", "Nam · tìm việc Java", "an@demo.test", "An · có giờ rảnh",
                "binh@example.test", "Bình · đang chờ duyệt kết quả", "lan@example.test", "Lan · đã nộp kết quả cho Bình",
                "admin@demo.test", "Quản trị viên", "admin1@example.test", "Quản trị viên thứ hai");
        getRootPane().setDefaultButton(btnLogin); // bấm Enter là đăng nhập
        lblSample.setVisible(!LocalServer.usesWeb());
        cboSample.setVisible(!LocalServer.usesWeb());
        txtEmail.putClientProperty("JTextField.placeholderText","Địa chỉ email");
        txtPassword.putClientProperty("JTextField.placeholderText","Nhập mật khẩu");
        polish(getContentPane());
        pack();
        setLocationRelativeTo(null);
        Ui.exitWhenLastClosed(this);
    }

    private void enter() {
        new MainForm(api).setVisible(true);
        dispose();
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBrand = new javax.swing.JPanel();
        lblBrand = new javax.swing.JLabel();
        lblClock = new javax.swing.JLabel();
        lblIntro = new javax.swing.JLabel();
        lblCommunity = new javax.swing.JLabel();
        pnlLogin = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        lblEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        lblPassword = new javax.swing.JLabel();
        btnForgot = new javax.swing.JButton();
        txtPassword = new javax.swing.JPasswordField();
        btnLogin = new javax.swing.JButton();
        lblRegister = new javax.swing.JLabel();
        btnRegister = new javax.swing.JButton();
        lblSample = new javax.swing.JLabel();
        cboSample = new javax.swing.JComboBox<>();
        btnVerify = new javax.swing.JButton();
        btnWindow = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Đăng nhập TimeBank");

        pnlBrand.setBackground(new java.awt.Color(16, 45, 56));

        lblBrand.setFont(new java.awt.Font("Segoe UI", 1, 25)); // NOI18N
        lblBrand.setForeground(new java.awt.Color(255, 255, 255));
        lblBrand.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/time-logo.png"))); // NOI18N
        lblBrand.setText("TimeBank");

        lblClock.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblClock.setForeground(new java.awt.Color(255, 255, 255));
        lblClock.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/clock.png"))); // NOI18N

        lblIntro.setFont(new java.awt.Font("Segoe UI", 1, 26)); // NOI18N
        lblIntro.setForeground(new java.awt.Color(255, 255, 255));
        lblIntro.setText("Trao đổi kỹ năng");

        lblCommunity.setFont(new java.awt.Font("Segoe UI", 1, 26)); // NOI18N
        lblCommunity.setForeground(new java.awt.Color(153, 239, 220));
        lblCommunity.setText("cùng cộng đồng");

        javax.swing.GroupLayout pnlBrandLayout = new javax.swing.GroupLayout(pnlBrand);
        pnlBrand.setLayout(pnlBrandLayout);
        pnlBrandLayout.setHorizontalGroup(
            pnlBrandLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBrandLayout.createSequentialGroup()
                .addGap(30, 30, 30)
                .addGroup(pnlBrandLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblBrand)
                    .addComponent(lblClock)
                    .addComponent(lblIntro)
                    .addComponent(lblCommunity))
                .addGap(30, 30, 30))
        );
        pnlBrandLayout.setVerticalGroup(
            pnlBrandLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBrandLayout.createSequentialGroup()
                .addGap(32, 32, 32)
                .addComponent(lblBrand)
                .addGap(0, 0, Short.MAX_VALUE)
                .addComponent(lblClock)
                .addGap(0, 0, Short.MAX_VALUE)
                .addComponent(lblIntro)
                .addGap(3, 3, 3)
                .addComponent(lblCommunity)
                .addGap(36, 36, 36))
        );

        pnlLogin.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 28)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Đăng nhập");

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Chào mừng bạn trở lại TimeBank.");

        lblEmail.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblEmail.setForeground(new java.awt.Color(23, 47, 60));
        lblEmail.setText("Email");

        txtEmail.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtEmail.setForeground(new java.awt.Color(23, 47, 60));

        lblPassword.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblPassword.setForeground(new java.awt.Color(23, 47, 60));
        lblPassword.setText("Mật khẩu");

        btnForgot.setBackground(new java.awt.Color(255, 255, 255));
        btnForgot.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnForgot.setForeground(new java.awt.Color(7, 111, 101));
        btnForgot.setText("Quên mật khẩu");
        btnForgot.setBorderPainted(false);
        btnForgot.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnForgotActionPerformed(evt);
            }
        });

        txtPassword.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtPassword.setForeground(new java.awt.Color(23, 47, 60));

        btnLogin.setBackground(new java.awt.Color(8, 126, 115));
        btnLogin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnLogin.setForeground(new java.awt.Color(255, 255, 255));
        btnLogin.setText("Đăng nhập");
        btnLogin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoginActionPerformed(evt);
            }
        });

        lblRegister.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblRegister.setForeground(new java.awt.Color(23, 47, 60));
        lblRegister.setText("Chưa có tài khoản?");

        btnRegister.setBackground(new java.awt.Color(255, 255, 255));
        btnRegister.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnRegister.setForeground(new java.awt.Color(7, 111, 101));
        btnRegister.setText("Đăng ký");
        btnRegister.setBorderPainted(false);
        btnRegister.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRegisterActionPerformed(evt);
            }
        });

        lblSample.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblSample.setForeground(new java.awt.Color(23, 47, 60));
        lblSample.setText("Tài khoản mẫu");

        cboSample.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboSample.setForeground(new java.awt.Color(23, 47, 60));
        cboSample.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboSampleActionPerformed(evt);
            }
        });

        btnVerify.setBackground(new java.awt.Color(255, 255, 255));
        btnVerify.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnVerify.setForeground(new java.awt.Color(7, 111, 101));
        btnVerify.setText("Xác minh email");
        btnVerify.setBorderPainted(false);
        btnVerify.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnVerifyActionPerformed(evt);
            }
        });

        btnWindow.setBackground(new java.awt.Color(255, 255, 255));
        btnWindow.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnWindow.setForeground(new java.awt.Color(7, 111, 101));
        btnWindow.setText("Mở thêm cửa sổ");
        btnWindow.setToolTipText("Để đăng nhập hai tài khoản cùng lúc");
        btnWindow.setBorderPainted(false);
        btnWindow.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnWindowActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlLoginLayout = new javax.swing.GroupLayout(pnlLogin);
        pnlLogin.setLayout(pnlLoginLayout);
        pnlLoginLayout.setHorizontalGroup(
            pnlLoginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlLoginLayout.createSequentialGroup()
                .addGap(39, 39, 39)
                .addGroup(pnlLoginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addComponent(lblHint)
                    .addComponent(lblEmail)
                    .addComponent(txtEmail, 0, 340, Short.MAX_VALUE)
                    .addGroup(pnlLoginLayout.createSequentialGroup()
                        .addComponent(lblPassword)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnForgot))
                    .addComponent(txtPassword, 0, 340, Short.MAX_VALUE)
                    .addComponent(btnLogin, 0, 340, Short.MAX_VALUE)
                    .addGroup(pnlLoginLayout.createSequentialGroup()
                        .addComponent(lblRegister)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnRegister))
                    .addGroup(pnlLoginLayout.createSequentialGroup()
                        .addComponent(lblSample)
                        .addGap(9, 9, 9)
                        .addComponent(cboSample, 0, 150, Short.MAX_VALUE))
                    .addGroup(pnlLoginLayout.createSequentialGroup()
                        .addComponent(btnVerify)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnWindow)))
                .addGap(39, 39, 39))
        );
        pnlLoginLayout.setVerticalGroup(
            pnlLoginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlLoginLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGap(0, 0, Short.MAX_VALUE)
                .addComponent(lblTitle)
                .addGap(6, 6, 6)
                .addComponent(lblHint)
                .addGap(20, 20, 20)
                .addComponent(lblEmail)
                .addGap(6, 6, 6)
                .addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(6, 6, 6)
                .addGroup(pnlLoginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblPassword)
                    .addComponent(btnForgot, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6, 6, 6)
                .addComponent(txtPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(18, 18, 18)
                .addComponent(btnLogin, javax.swing.GroupLayout.PREFERRED_SIZE, 43, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(6, 6, 6)
                .addGroup(pnlLoginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblRegister)
                    .addComponent(btnRegister, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6, 6, 6)
                .addGroup(pnlLoginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblSample)
                    .addComponent(cboSample, javax.swing.GroupLayout.PREFERRED_SIZE, 33, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6, 6, 6)
                .addGroup(pnlLoginLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnVerify, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnWindow, javax.swing.GroupLayout.PREFERRED_SIZE, 35, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(0, 0, Short.MAX_VALUE)
                .addGap(20, 20, 20))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlBrand, javax.swing.GroupLayout.PREFERRED_SIZE, 355, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(pnlLogin, 395, 440, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(pnlBrand, 480, 548, Short.MAX_VALUE)
                    .addComponent(pnlLogin, 480, 548, Short.MAX_VALUE)))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cboSampleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboSampleActionPerformed
        if (Ui.code(cboSample).isEmpty()) return;
        txtEmail.setText(Ui.code(cboSample));
        txtPassword.setText("TrangThai123");
    }//GEN-LAST:event_cboSampleActionPerformed

    private void btnLoginActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoginActionPerformed
        String email = txtEmail.getText().trim(), password = new String(txtPassword.getPassword());
        Ui.act(this, () -> api.login(email, password), this::enter);
    }//GEN-LAST:event_btnLoginActionPerformed

    private void btnRegisterActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRegisterActionPerformed
        new RegisterForm(this, api).setVisible(true);
        if (api.memberId() != null) enter(); // đăng ký xong thì vào luôn
    }//GEN-LAST:event_btnRegisterActionPerformed

    private void btnForgotActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnForgotActionPerformed
        new ForgotPasswordForm(this, api, txtEmail.getText().trim()).setVisible(true);
    }//GEN-LAST:event_btnForgotActionPerformed

    private void btnVerifyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnVerifyActionPerformed
        new VerifyEmailForm(this, api, txtEmail.getText().trim(), false, false).setVisible(true);
    }//GEN-LAST:event_btnVerifyActionPerformed

    private void btnWindowActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnWindowActionPerformed
        new LoginForm().setVisible(true);
    }//GEN-LAST:event_btnWindowActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnForgot;
    private javax.swing.JButton btnLogin;
    private javax.swing.JButton btnRegister;
    private javax.swing.JButton btnVerify;
    private javax.swing.JButton btnWindow;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboSample;
    private javax.swing.JLabel lblBrand;
    private javax.swing.JLabel lblClock;
    private javax.swing.JLabel lblCommunity;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblIntro;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblRegister;
    private javax.swing.JLabel lblSample;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBrand;
    private javax.swing.JPanel pnlLogin;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JPasswordField txtPassword;
    // End of variables declaration//GEN-END:variables
}
