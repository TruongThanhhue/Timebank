package vn.edu.timebank.desktop.f14;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.io.File;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f13.EscrowForm;

/** F14 · Vòng đời hợp đồng: bắt đầu, check-in, check-out, nộp kết quả, tranh chấp. */
public class ContractForm extends javax.swing.JDialog {
    private final Api api;
    private JsonNode escrow;
    private String path;

    /** escrow: một dòng trong danh sách ký quỹ. */
    public ContractForm(Component owner, Api api, JsonNode escrow) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.escrow = escrow;
        path = "/contracts/" + escrow.get("contractId").asText();
        initComponents();
        Ui.place(this, owner);
        load();
    }

    private boolean can(String action) { return escrow.get("actions").toString().contains('"' + action + '"'); }
    private void load() {
        Ui.run(this, () -> {
            for (JsonNode e : api.get("/escrows")) if (e.get("submissionId").equals(escrow.get("submissionId"))) escrow = e; // đọc lại các việc được làm lúc này
            return api.get(path);
        }, c -> {
            boolean offline = c.get("offline").asBoolean(), checkIn = can("CHECK_IN") || can("CHECK_IN_CODE");
            lblTitle.setText(Ui.text(c.get("jobTitle")));
            var text = new StringBuilder("Trạng thái: " + EscrowForm.state(escrow) + "\nNgười thuê: " + Ui.text(c.get("employerName")) + "\nNgười làm: " + Ui.text(c.get("workerName"))
                    + "\nGiá trị: " + c.get("amount").asText() + " TimeCoin\nHình thức: " + (offline ? "Trực tiếp, xác nhận bằng mã" : "Trực tuyến, nộp tệp kết quả"));
            line(text, "Ký quỹ lúc", c.get("signedAt"));
            line(text, "Bắt đầu", c.get("startsAt"));
            line(text, "Kết thúc", c.get("endsAt"));
            line(text, "Nộp kết quả lúc", c.get("submittedAt"));
            line(text, "Tự giải ngân lúc", c.get("autoReleaseAt"));
            txtInfo.setText(text + "\n\nĐiều khoản đã ký\n" + Ui.terms(c.get("terms")));
            txtInfo.setCaretPosition(0);
            btnStart.setVisible(can("START"));
            btnCode.setVisible(can("CHECK_IN_CODE") || can("OTP"));
            btnCode.setText(checkIn ? "Tạo mã Check-in" : "Tạo mã Check-out");
            btnVerify.setVisible(can("CHECK_IN") || offline && can("SUBMIT"));
            btnVerify.setText(checkIn ? "Check-in" : "Check-out");
            btnSubmit.setVisible(!offline && can("SUBMIT"));
            btnFile.setVisible(can("FILE") || c.get("hasEvidence").asBoolean());
            btnDispute.setVisible(can("DISPUTE"));
        });
    }
    private static void line(StringBuilder text, String name, JsonNode time) {
        if (!Ui.blank(time)) text.append('\n').append(name).append(": ").append(Ui.time(time));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        scrInfo = new javax.swing.JScrollPane();
        txtInfo = new javax.swing.JTextArea();
        btnStart = new javax.swing.JButton();
        btnCode = new javax.swing.JButton();
        btnVerify = new javax.swing.JButton();
        btnSubmit = new javax.swing.JButton();
        btnFile = new javax.swing.JButton();
        btnDispute = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Hợp đồng");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Hợp đồng");

        txtInfo.setColumns(20);
        txtInfo.setEditable(false);
        txtInfo.setLineWrap(true);
        txtInfo.setRows(4);
        txtInfo.setWrapStyleWord(true);
        txtInfo.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtInfo.setForeground(new java.awt.Color(23, 47, 60));
        scrInfo.setViewportView(txtInfo);

        btnStart.setBackground(new java.awt.Color(8, 126, 115));
        btnStart.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnStart.setForeground(new java.awt.Color(255, 255, 255));
        btnStart.setText("Bắt đầu làm");
        btnStart.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnStartActionPerformed(evt);
            }
        });

        btnCode.setBackground(new java.awt.Color(8, 126, 115));
        btnCode.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCode.setForeground(new java.awt.Color(255, 255, 255));
        btnCode.setText("Tạo mã");
        btnCode.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCodeActionPerformed(evt);
            }
        });

        btnVerify.setBackground(new java.awt.Color(8, 126, 115));
        btnVerify.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnVerify.setForeground(new java.awt.Color(255, 255, 255));
        btnVerify.setText("Nhập mã");
        btnVerify.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnVerifyActionPerformed(evt);
            }
        });

        btnSubmit.setBackground(new java.awt.Color(8, 126, 115));
        btnSubmit.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSubmit.setForeground(new java.awt.Color(255, 255, 255));
        btnSubmit.setText("Nộp tệp kết quả");
        btnSubmit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSubmitActionPerformed(evt);
            }
        });

        btnFile.setBackground(new java.awt.Color(255, 255, 255));
        btnFile.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnFile.setForeground(new java.awt.Color(7, 111, 101));
        btnFile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/file-t.png"))); // NOI18N
        btnFile.setText("Tải kết quả");
        btnFile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFileActionPerformed(evt);
            }
        });

        btnDispute.setBackground(new java.awt.Color(255, 255, 255));
        btnDispute.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnDispute.setForeground(new java.awt.Color(7, 111, 101));
        btnDispute.setText("Mở tranh chấp");
        btnDispute.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDisputeActionPerformed(evt);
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
                    .addComponent(scrInfo, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnStart)
                        .addGap(9, 9, 9)
                        .addComponent(btnCode)
                        .addGap(9, 9, 9)
                        .addComponent(btnVerify)
                        .addGap(9, 9, 9)
                        .addComponent(btnSubmit)
                        .addGap(9, 9, 9)
                        .addComponent(btnFile)
                        .addGap(9, 9, 9)
                        .addComponent(btnDispute)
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
                .addComponent(scrInfo, 0, 300, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnStart, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCode, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnVerify, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSubmit, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnFile, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnDispute, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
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

    private void btnStartActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnStartActionPerformed
        if (Ui.ask(this, "Bắt đầu làm? Từ lúc này hủy kèo sẽ bị phạt.")) Ui.act(this, () -> api.post(path + "/start", null), this::load);
    }//GEN-LAST:event_btnStartActionPerformed

    private void btnCodeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCodeActionPerformed
        new CodeForm(this, api, escrow.get("contractId").asText(), can("CHECK_IN_CODE"), true).setVisible(true);
        load();
    }//GEN-LAST:event_btnCodeActionPerformed

    private void btnVerifyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnVerifyActionPerformed
        new CodeForm(this, api, escrow.get("contractId").asText(), can("CHECK_IN"), false).setVisible(true);
        load();
    }//GEN-LAST:event_btnVerifyActionPerformed

    private void btnSubmitActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSubmitActionPerformed
        File file = Ui.chooseFile(this, "Tệp kết quả, tối đa 1 MB");
        if (file != null) Ui.act(this, () -> api.sendFile("POST", path + "/file", file), this::load);
    }//GEN-LAST:event_btnSubmitActionPerformed

    private void btnFileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFileActionPerformed
        Ui.run(this, () -> api.bytes(path + "/file"), file -> Ui.saveFile(this, "ket-qua", file));
    }//GEN-LAST:event_btnFileActionPerformed

    private void btnDisputeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDisputeActionPerformed
        String reason = Ui.input(this, "Tiền sẽ đóng băng chờ quản trị viên phân xử. Bên kia đọc được lý do này.\nLý do (từ 10 ký tự):");
        if (reason != null) Ui.act(this, () -> api.post(path + "/dispute", Api.body("reason", reason)), this::load);
    }//GEN-LAST:event_btnDisputeActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnCode;
    private javax.swing.JButton btnDispute;
    private javax.swing.JButton btnFile;
    private javax.swing.JButton btnStart;
    private javax.swing.JButton btnSubmit;
    private javax.swing.JButton btnVerify;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrInfo;
    private javax.swing.JTextArea txtInfo;
    // End of variables declaration//GEN-END:variables
}
