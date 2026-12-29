package vn.edu.timebank.desktop.f01;

import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F01 · Đăng ký tài khoản, lưu luôn hồ sơ ban đầu. */
public class RegisterForm extends javax.swing.JDialog {
    private final Api api;

    public RegisterForm(Component owner, Api api) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        initComponents();
        Ui.options(cboMode, "EITHER", "Cả hai", "ONLINE", "Trực tuyến", "OFFLINE", "Trực tiếp");
        Ui.place(this, owner);
        Ui.run(this, () -> api.get("/skills"), skills -> Ui.options(cboSkill, skills, "code", "name"));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblName = new javax.swing.JLabel();
        txtName = new javax.swing.JTextField();
        lblEmail = new javax.swing.JLabel();
        txtEmail = new javax.swing.JTextField();
        lblPassword = new javax.swing.JLabel();
        txtPassword = new javax.swing.JPasswordField();
        lblAgain = new javax.swing.JLabel();
        txtAgain = new javax.swing.JPasswordField();
        lblMode = new javax.swing.JLabel();
        cboMode = new javax.swing.JComboBox<>();
        lblSkill = new javax.swing.JLabel();
        cboSkill = new javax.swing.JComboBox<>();
        chkEmployer = new javax.swing.JCheckBox();
        lblHint = new javax.swing.JLabel();
        btnCancel = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Đăng ký tài khoản");

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Đăng ký");

        lblName.setText("Họ tên");

        lblEmail.setText("Email");

        lblPassword.setText("Mật khẩu");

        lblAgain.setText("Nhập lại mật khẩu");

        lblMode.setText("Hình thức làm việc");

        lblSkill.setText("Kỹ năng của bạn");

        chkEmployer.setSelected(true);
        chkEmployer.setText("Hiện tên người đăng trong phần gợi ý việc");

        lblHint.setForeground(new java.awt.Color(100, 116, 139));
        lblHint.setText("Xác minh email xong bạn được tặng 50 TimeCoin.");

        btnCancel.setText("Đóng");
        btnCancel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelActionPerformed(evt);
            }
        });

        btnSave.setBackground(new java.awt.Color(15, 118, 110));
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Đăng ký");
        btnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblName)
                            .addComponent(lblEmail)
                            .addComponent(lblPassword)
                            .addComponent(lblAgain)
                            .addComponent(lblMode)
                            .addComponent(lblSkill))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txtName, 0, 300, Short.MAX_VALUE)
                            .addComponent(txtEmail, 0, 300, Short.MAX_VALUE)
                            .addComponent(txtPassword, 0, 300, Short.MAX_VALUE)
                            .addComponent(txtAgain, 0, 300, Short.MAX_VALUE)
                            .addComponent(cboMode, 0, 300, Short.MAX_VALUE)
                            .addComponent(cboSkill, 0, 300, Short.MAX_VALUE)))
                    .addComponent(chkEmployer)
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnCancel)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnSave)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblName)
                    .addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblEmail)
                    .addComponent(txtEmail, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPassword)
                    .addComponent(txtPassword, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblAgain)
                    .addComponent(txtAgain, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMode)
                    .addComponent(cboMode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblSkill)
                    .addComponent(cboSkill, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(chkEmployer)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblHint)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnCancel)
                    .addComponent(btnSave))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        dispose();
    }//GEN-LAST:event_btnCancelActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        String name = txtName.getText().trim(), email = txtEmail.getText().trim(), password = new String(txtPassword.getPassword());
        String mode = Ui.code(cboMode), skill = Ui.code(cboSkill);
        boolean employer = chkEmployer.isSelected();
        if (name.length() < 2) { Ui.info(this, "Hãy nhập họ tên từ 2 ký tự."); return; }
        if (!password.equals(new String(txtAgain.getPassword()))) { Ui.info(this, "Hai mật khẩu chưa giống nhau."); return; }
        Ui.act(this, () -> {
            api.post("/auth/register", Api.body("email", email, "password", password));
            api.login(email, password);
            api.put("/profile/me", Api.body("displayName", name, "bio", "", "preferredMode", mode));
            api.post("/profile/me/skills", Api.body("skillCode", skill, "level", 1));
            api.put("/profile/me/preferences", Api.body("preferredSkill", skill, "showEmployer", employer));
            api.post("/account/verification", null);
            api.login(email, password); // đọc lại tên vừa lưu
        }, () -> {
            Ui.info(this, "Đã tạo tài khoản và gửi thư xác minh.\nChưa cài Gmail thì liên kết nằm ở dòng [DEV MAIL] trong cửa sổ Output của NetBeans.");
            dispose();
        });
    }//GEN-LAST:event_btnSaveActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnSave;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboMode;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboSkill;
    private javax.swing.JCheckBox chkEmployer;
    private javax.swing.JLabel lblAgain;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblMode;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblPassword;
    private javax.swing.JLabel lblSkill;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPasswordField txtAgain;
    private javax.swing.JTextField txtEmail;
    private javax.swing.JTextField txtName;
    private javax.swing.JPasswordField txtPassword;
    // End of variables declaration//GEN-END:variables
}
