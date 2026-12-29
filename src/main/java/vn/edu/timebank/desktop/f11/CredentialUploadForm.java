package vn.edu.timebank.desktop.f11;

import java.awt.Component;
import java.io.File;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F11 · Tải chứng chỉ lên, xem trước trang đầu. */
public class CredentialUploadForm extends javax.swing.JDialog {
    private final Api api;
    private File file;

    public CredentialUploadForm(Component owner, Api api) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        initComponents();
        Ui.place(this, owner);
        Ui.run(this, () -> api.get("/skills"), skills -> Ui.options(cboSkill, skills, "code", "name"));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblName = new javax.swing.JLabel();
        txtTitle = new javax.swing.JTextField();
        lblSkill = new javax.swing.JLabel();
        cboSkill = new javax.swing.JComboBox<>();
        lblFileName = new javax.swing.JLabel();
        lblFile = new javax.swing.JLabel();
        btnFile = new javax.swing.JButton();
        chkVisible = new javax.swing.JCheckBox();
        lblPreview = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        btnClose = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Tải chứng chỉ lên");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Tải chứng chỉ lên");

        lblName.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblName.setForeground(new java.awt.Color(23, 47, 60));
        lblName.setText("Tên chứng chỉ");

        txtTitle.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtTitle.setForeground(new java.awt.Color(23, 47, 60));

        lblSkill.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblSkill.setForeground(new java.awt.Color(23, 47, 60));
        lblSkill.setText("Kỹ năng");

        cboSkill.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboSkill.setForeground(new java.awt.Color(23, 47, 60));

        lblFileName.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblFileName.setForeground(new java.awt.Color(23, 47, 60));
        lblFileName.setText("Tệp");

        lblFile.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblFile.setForeground(new java.awt.Color(23, 47, 60));
        lblFile.setText("Chưa chọn tệp");

        btnFile.setBackground(new java.awt.Color(255, 255, 255));
        btnFile.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnFile.setForeground(new java.awt.Color(7, 111, 101));
        btnFile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/file-t.png"))); // NOI18N
        btnFile.setText("Chọn tệp");
        btnFile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFileActionPerformed(evt);
            }
        });

        chkVisible.setBackground(new java.awt.Color(255, 255, 255));
        chkVisible.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkVisible.setForeground(new java.awt.Color(23, 47, 60));
        chkVisible.setText("Hiện tên chứng chỉ trên hồ sơ công khai");

        lblPreview.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblPreview.setForeground(new java.awt.Color(23, 47, 60));
        lblPreview.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblPreview.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(203, 213, 225)));

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("PDF, PNG hoặc JPG, tối đa 5 MB. Bản gốc luôn được mã hóa và giữ riêng tư.");

        btnClose.setBackground(new java.awt.Color(255, 255, 255));
        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSave.setBackground(new java.awt.Color(8, 126, 115));
        btnSave.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Tải lên");
        btnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveActionPerformed(evt);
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
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblName)
                            .addComponent(lblSkill)
                            .addComponent(lblFileName))
                        .addGap(9, 9, 9)
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txtTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(cboSkill, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(pnlBodyLayout.createSequentialGroup()
                                .addComponent(lblFile, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addGap(9, 9, 9)
                                .addComponent(btnFile))))
                    .addComponent(chkVisible)
                    .addComponent(lblPreview, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnClose)
                        .addGap(9, 9, 9)
                        .addComponent(btnSave)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblName)
                    .addComponent(txtTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblSkill)
                    .addComponent(cboSkill, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblFileName)
                    .addComponent(lblFile)
                    .addComponent(btnFile, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(chkVisible)
                .addGap(10, 10, 10)
                .addComponent(lblPreview, 0, 320, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addComponent(lblHint)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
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

    private void btnFileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFileActionPerformed
        File chosen = Ui.chooseFile(this, "PDF, PNG, JPG", "pdf", "png", "jpg", "jpeg");
        if (chosen != null) Ui.run(this, () -> api.uploadForImage("/credentials/preview", "file", chosen), picture -> {
            file = chosen;
            lblFile.setText(chosen.getName());
            Ui.image(lblPreview, picture, 480, 320);
        });
    }//GEN-LAST:event_btnFileActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        if (file == null) { Ui.info(this, "Hãy chọn tệp chứng chỉ."); return; }
        var body = Api.body("title", txtTitle.getText(), "skillCode", Ui.code(cboSkill), "visible", chkVisible.isSelected());
        Ui.act(this, () -> api.upload("/credentials", body, "file", file), () -> {
            Ui.info(this, "Đã tải lên. Bước tiếp theo: che thông tin cá nhân rồi gửi duyệt.");
            dispose();
        });
    }//GEN-LAST:event_btnSaveActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnFile;
    private javax.swing.JButton btnSave;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboSkill;
    private javax.swing.JCheckBox chkVisible;
    private javax.swing.JLabel lblFile;
    private javax.swing.JLabel lblFileName;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblPreview;
    private javax.swing.JLabel lblSkill;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JTextField txtTitle;
    // End of variables declaration//GEN-END:variables
}
