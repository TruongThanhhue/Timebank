package vn.edu.timebank.desktop.f15;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.math.BigDecimal;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F15 · Phạt thành viên liên quan đến một cảnh báo. */
public class PenaltyForm extends javax.swing.JDialog {
    private final Api api;
    private final String alert;

    public PenaltyForm(Component owner, Api api, JsonNode alert) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.alert = alert.get("id").asText();
        initComponents();
        for (JsonNode m : alert.get("members")) if (!m.get("admin").asBoolean()) cboMember.addItem(new Ui.Item(m.get("id").asText(), m.get("name").asText() + " · " + m.get("coins").asText() + " TimeCoin"));
        Ui.options(cboStars, "0", "Không trừ", "0.5", "Trừ 0,5 sao", "1", "Trừ 1 sao", "2", "Trừ 2 sao");
        Ui.place(this, owner);
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblMember = new javax.swing.JLabel();
        cboMember = new javax.swing.JComboBox<>();
        lblCoins = new javax.swing.JLabel();
        spnCoins = new javax.swing.JSpinner();
        lblStars = new javax.swing.JLabel();
        cboStars = new javax.swing.JComboBox<>();
        chkLock = new javax.swing.JCheckBox();
        lblReason = new javax.swing.JLabel();
        scrReason = new javax.swing.JScrollPane();
        txtReason = new javax.swing.JTextArea();
        btnClose = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Phạt thành viên");

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Phạt thành viên");

        lblMember.setText("Thành viên");

        lblCoins.setText("Trừ TimeCoin (0–100)");

        spnCoins.setModel(new javax.swing.SpinnerNumberModel(0, 0, 100, 5));

        lblStars.setText("Trừ sao uy tín");

        chkLock.setText("Khóa tài khoản");

        lblReason.setText("Lý do (từ 10 ký tự)");

        txtReason.setColumns(20);
        txtReason.setLineWrap(true);
        txtReason.setRows(4);
        txtReason.setWrapStyleWord(true);
        scrReason.setViewportView(txtReason);

        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSave.setBackground(new java.awt.Color(15, 118, 110));
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Phạt");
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
                            .addComponent(lblMember)
                            .addComponent(lblCoins)
                            .addComponent(lblStars)
                            .addComponent(chkLock))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cboMember, 0, 300, Short.MAX_VALUE)
                            .addComponent(spnCoins, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(cboStars, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addComponent(lblReason)
                    .addComponent(scrReason, 0, 420, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnClose)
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
                    .addComponent(lblMember)
                    .addComponent(cboMember, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCoins)
                    .addComponent(spnCoins, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblStars)
                    .addComponent(cboStars, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(chkLock)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblReason)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrReason, 0, 80, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnClose)
                    .addComponent(btnSave))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        var body = Api.body("member", Ui.code(cboMember), "coins", Ui.number(spnCoins), "stars", new BigDecimal(Ui.code(cboStars)), "lock", chkLock.isSelected(), "reason", txtReason.getText());
        if (Ui.ask(this, "Phạt thành viên này? Không hoàn tác được.")) Ui.act(this, () -> api.post("/admin/alerts/" + alert + "/penalties", body), this::dispose);
    }//GEN-LAST:event_btnSaveActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSave;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboMember;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboStars;
    private javax.swing.JCheckBox chkLock;
    private javax.swing.JLabel lblCoins;
    private javax.swing.JLabel lblMember;
    private javax.swing.JLabel lblReason;
    private javax.swing.JLabel lblStars;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrReason;
    private javax.swing.JSpinner spnCoins;
    private javax.swing.JTextArea txtReason;
    // End of variables declaration//GEN-END:variables
}
