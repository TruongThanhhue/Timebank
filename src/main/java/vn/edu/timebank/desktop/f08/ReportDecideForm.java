package vn.edu.timebank.desktop.f08;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.math.BigDecimal;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F08 · Quản trị viên phân xử tranh chấp hoặc kết luận tố cáo. */
public class ReportDecideForm extends javax.swing.JDialog {
    private final Api api;
    private final JsonNode report;
    private final boolean dispute;

    public ReportDecideForm(Component owner, Api api, JsonNode report) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.report = report;
        dispute = report.get("kind").asText().equals("DISPUTE");
        initComponents();
        if (dispute) lblAward.setText("Phần trả cho người làm (0–" + report.get("amount").asText() + ")");
        Ui.options(cboStars, "0", "Không trừ", "0.5", "Trừ 0,5 sao", "1", "Trừ 1 sao", "2", "Trừ 2 sao");
        cboAction.addItem(new Ui.Item("RESOLVE", dispute ? "Phân xử ký quỹ" : "Xác nhận vi phạm"));
        if (!dispute) cboAction.addItem(new Ui.Item("REJECT", "Từ chối tố cáo"));
        if (report.get("status").asText().equals("UNDER_REVIEW")) cboAction.addItem(new Ui.Item("REQUEST_INFO", "Yêu cầu bổ sung"));
        Ui.place(this, owner);
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblAction = new javax.swing.JLabel();
        cboAction = new javax.swing.JComboBox<>();
        lblAward = new javax.swing.JLabel();
        spnAward = new javax.swing.JSpinner();
        pnlFine = new javax.swing.JPanel();
        lblCoins = new javax.swing.JLabel();
        spnCoins = new javax.swing.JSpinner();
        lblStars = new javax.swing.JLabel();
        cboStars = new javax.swing.JComboBox<>();
        chkLock = new javax.swing.JCheckBox();
        lblNote = new javax.swing.JLabel();
        scrNote = new javax.swing.JScrollPane();
        txtNote = new javax.swing.JTextArea();
        btnClose = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Xử lý đơn");

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Xử lý đơn");

        lblAction.setText("Hướng xử lý");

        cboAction.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboActionActionPerformed(evt);
            }
        });

        lblAward.setText("Phần trả cho người làm");

        spnAward.setModel(new javax.swing.SpinnerNumberModel(0, 0, 1000000000, 5));

        pnlFine.setBorder(javax.swing.BorderFactory.createTitledBorder("Hình phạt cho người bị tố cáo"));

        lblCoins.setText("Trừ TimeCoin, cộng cho người tố cáo");

        spnCoins.setModel(new javax.swing.SpinnerNumberModel(0, 0, 100, 5));

        lblStars.setText("Trừ sao uy tín");

        chkLock.setText("Khóa tài khoản");

        javax.swing.GroupLayout pnlFineLayout = new javax.swing.GroupLayout(pnlFine);
        pnlFine.setLayout(pnlFineLayout);
        pnlFineLayout.setHorizontalGroup(
            pnlFineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFineLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlFineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblCoins)
                    .addComponent(lblStars)
                    .addComponent(chkLock))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlFineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(spnCoins, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboStars, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addContainerGap())
        );
        pnlFineLayout.setVerticalGroup(
            pnlFineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlFineLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlFineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCoins)
                    .addComponent(spnCoins, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlFineLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblStars)
                    .addComponent(cboStars, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(chkLock)
                .addContainerGap())
        );

        lblNote.setText("Lý do (10–1000 ký tự)");

        txtNote.setColumns(20);
        txtNote.setLineWrap(true);
        txtNote.setRows(4);
        txtNote.setWrapStyleWord(true);
        scrNote.setViewportView(txtNote);

        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSave.setBackground(new java.awt.Color(15, 118, 110));
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Xác nhận");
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
                            .addComponent(lblAction)
                            .addComponent(lblAward))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cboAction, 0, 300, Short.MAX_VALUE)
                            .addComponent(spnAward, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addComponent(pnlFine, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(lblNote)
                    .addComponent(scrNote, 0, 480, Short.MAX_VALUE)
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
                    .addComponent(lblAction)
                    .addComponent(cboAction, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblAward)
                    .addComponent(spnAward, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(pnlFine, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblNote)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrNote, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnClose)
                    .addComponent(btnSave))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cboActionActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboActionActionPerformed
        boolean resolve = Ui.code(cboAction).equals("RESOLVE");
        lblAward.setVisible(dispute && resolve);
        spnAward.setVisible(dispute && resolve);
        pnlFine.setVisible(!dispute && resolve);
        pack();
    }//GEN-LAST:event_cboActionActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        String action = Ui.code(cboAction);
        var body = Api.body("revision", report.get("revision").asInt(), "note", txtNote.getText());
        if (action.equals("RESOLVE") && dispute) body.put("award", Ui.number(spnAward));
        if (action.equals("RESOLVE") && !dispute) body.put("fine", Api.body("coins", Ui.number(spnCoins), "stars", new BigDecimal(Ui.code(cboStars)), "lock", chkLock.isSelected()));
        if (!action.equals("REQUEST_INFO") && !Ui.ask(this, "Chốt kết quả này? Không sửa lại được.")) return;
        Ui.act(this, () -> api.post("/admin/disputes/" + report.get("id").asText() + "/" + action, body), this::dispose);
    }//GEN-LAST:event_btnSaveActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSave;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboAction;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboStars;
    private javax.swing.JCheckBox chkLock;
    private javax.swing.JLabel lblAction;
    private javax.swing.JLabel lblAward;
    private javax.swing.JLabel lblCoins;
    private javax.swing.JLabel lblNote;
    private javax.swing.JLabel lblStars;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlFine;
    private javax.swing.JScrollPane scrNote;
    private javax.swing.JSpinner spnAward;
    private javax.swing.JSpinner spnCoins;
    private javax.swing.JTextArea txtNote;
    // End of variables declaration//GEN-END:variables
}
