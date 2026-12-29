package vn.edu.timebank.desktop.f05;

import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F05 · Quản trị viên thêm quà mới. */
public class RewardEditForm extends javax.swing.JDialog {
    private final Api api;

    public RewardEditForm(Component owner, Api api) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        initComponents();
        Ui.dateTime(spnExpires, Ui.soon(30 * 24 * 60));
        Ui.place(this, owner);
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblName = new javax.swing.JLabel();
        txtName = new javax.swing.JTextField();
        lblDescription = new javax.swing.JLabel();
        txtDescription = new javax.swing.JTextField();
        lblCost = new javax.swing.JLabel();
        spnCost = new javax.swing.JSpinner();
        lblStock = new javax.swing.JLabel();
        spnStock = new javax.swing.JSpinner();
        lblPerMember = new javax.swing.JLabel();
        spnPerMember = new javax.swing.JSpinner();
        chkExpires = new javax.swing.JCheckBox();
        spnExpires = new javax.swing.JSpinner();
        btnClose = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Thêm quà");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Thêm quà");

        lblName.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblName.setForeground(new java.awt.Color(23, 47, 60));
        lblName.setText("Tên quà");

        txtName.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtName.setForeground(new java.awt.Color(23, 47, 60));

        lblDescription.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblDescription.setForeground(new java.awt.Color(23, 47, 60));
        lblDescription.setText("Mô tả");

        txtDescription.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtDescription.setForeground(new java.awt.Color(23, 47, 60));

        lblCost.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblCost.setForeground(new java.awt.Color(23, 47, 60));
        lblCost.setText("Giá (TimeCoin)");

        spnCost.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnCost.setModel(new javax.swing.SpinnerNumberModel(50, 1, 1000000, 5));

        lblStock.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblStock.setForeground(new java.awt.Color(23, 47, 60));
        lblStock.setText("Số lượng");

        spnStock.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnStock.setModel(new javax.swing.SpinnerNumberModel(10, 0, 1000000, 1));

        lblPerMember.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblPerMember.setForeground(new java.awt.Color(23, 47, 60));
        lblPerMember.setText("Mỗi người đổi tối đa");

        spnPerMember.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnPerMember.setModel(new javax.swing.SpinnerNumberModel(1, 1, 100, 1));

        chkExpires.setBackground(new java.awt.Color(255, 255, 255));
        chkExpires.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkExpires.setForeground(new java.awt.Color(23, 47, 60));
        chkExpires.setText("Có hạn đổi");

        spnExpires.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnExpires.setModel(new javax.swing.SpinnerDateModel(new java.util.Date(1799028000000L), null, null, java.util.Calendar.MINUTE));
        spnExpires.setEditor(new javax.swing.JSpinner.DateEditor(spnExpires, "HH:mm dd/MM/yyyy"));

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
        btnSave.setText("Lưu");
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
                            .addComponent(lblDescription)
                            .addComponent(lblCost)
                            .addComponent(lblStock)
                            .addComponent(lblPerMember)
                            .addComponent(chkExpires))
                        .addGap(9, 9, 9)
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txtName, 0, 340, Short.MAX_VALUE)
                            .addComponent(txtDescription, 0, 340, Short.MAX_VALUE)
                            .addComponent(spnCost, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(spnStock, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(spnPerMember, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(spnExpires, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)))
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
                    .addComponent(txtName, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblDescription)
                    .addComponent(txtDescription, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCost)
                    .addComponent(spnCost, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblStock)
                    .addComponent(spnStock, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPerMember)
                    .addComponent(spnPerMember, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(chkExpires)
                    .addComponent(spnExpires, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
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
            .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        var body = Api.body("name", txtName.getText(), "description", txtDescription.getText(), "cost", Ui.number(spnCost), "stock", Ui.number(spnStock),
                "perMember", Ui.number(spnPerMember), "expiresAt", chkExpires.isSelected() ? Ui.instant(spnExpires).toString() : null);
        Ui.act(this, () -> api.post("/admin/rewards", body), this::dispose);
    }//GEN-LAST:event_btnSaveActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSave;
    private javax.swing.JCheckBox chkExpires;
    private javax.swing.JLabel lblCost;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblPerMember;
    private javax.swing.JLabel lblStock;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JSpinner spnCost;
    private javax.swing.JSpinner spnExpires;
    private javax.swing.JSpinner spnPerMember;
    private javax.swing.JSpinner spnStock;
    private javax.swing.JTextField txtDescription;
    private javax.swing.JTextField txtName;
    // End of variables declaration//GEN-END:variables
}
