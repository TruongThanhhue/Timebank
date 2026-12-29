package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f03.ChatForm;
import vn.edu.timebank.desktop.f09.MemberForm;

/** F12 · Chi tiết một tin, ứng tuyển. */
public class JobDetailForm extends javax.swing.JDialog {
    private final Api api;
    private final String id;
    private JsonNode job;

    public JobDetailForm(Component owner, Api api, String id) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.id = id;
        initComponents();
        Ui.place(this, owner);
        load();
    }

    private void load() {
        Ui.run(this, () -> api.get("/jobs/" + id), j -> {
            job = j;
            JsonNode t = j.get("terms");
            int level = t.get("requiredLevel").asInt();
            lblTitle.setText(Ui.text(t.get("title")));
            lblInfo.setText(Ui.text(j.get("ownerName")) + " · " + Ui.text(j.get("skillName")) + " · " + Ui.vi(t.get("workMode")) + " · " + t.get("price").asText() + " TimeCoin · " + Ui.vi(j.get("state")));
            lblInfo2.setText("Hạn nộp " + Ui.time(t.get("deadline")) + " · " + (level == 0 ? "không cần chứng thực" : "cần chứng thực cấp " + level) + " · " + j.get("pending").asText() + "/" + t.get("maxApplicants").asText() + " đơn đang chờ"
                    + (Ui.blank(j.get("myStatus")) ? "" : " · đơn của bạn: " + Ui.vi(j.get("myStatus"))));
            txtDescription.setText(Ui.text(t.get("description")));
            txtDescription.setCaretPosition(0);
            boolean mine = api.isMe(j.get("ownerId"));
            btnApply.setVisible(!mine && Ui.blank(j.get("myStatus")) && j.get("state").asText().equals("OPEN"));
            btnChat.setVisible(!Ui.blank(j.get("myRoom")));
            btnOwner.setVisible(!mine);
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblInfo = new javax.swing.JLabel();
        lblInfo2 = new javax.swing.JLabel();
        scrDescription = new javax.swing.JScrollPane();
        txtDescription = new javax.swing.JTextArea();
        btnApply = new javax.swing.JButton();
        btnChat = new javax.swing.JButton();
        btnOwner = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Tin việc làm");

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("…");

        lblInfo.setText("…");

        lblInfo2.setText("…");

        txtDescription.setColumns(20);
        txtDescription.setEditable(false);
        txtDescription.setLineWrap(true);
        txtDescription.setRows(4);
        txtDescription.setWrapStyleWord(true);
        scrDescription.setViewportView(txtDescription);

        btnApply.setBackground(new java.awt.Color(15, 118, 110));
        btnApply.setForeground(new java.awt.Color(255, 255, 255));
        btnApply.setText("Ứng tuyển");
        btnApply.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnApplyActionPerformed(evt);
            }
        });

        btnChat.setBackground(new java.awt.Color(15, 118, 110));
        btnChat.setForeground(new java.awt.Color(255, 255, 255));
        btnChat.setText("Mở Tin nhắn");
        btnChat.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnChatActionPerformed(evt);
            }
        });

        btnOwner.setText("Hồ sơ người đăng");
        btnOwner.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOwnerActionPerformed(evt);
            }
        });

        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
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
                    .addComponent(lblInfo, 0, 600, Short.MAX_VALUE)
                    .addComponent(lblInfo2, 0, 600, Short.MAX_VALUE)
                    .addComponent(scrDescription, 0, 620, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnApply)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnChat)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnOwner)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnClose)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblInfo)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblInfo2)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrDescription, 0, 220, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnApply)
                    .addComponent(btnChat)
                    .addComponent(btnOwner)
                    .addComponent(btnClose))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnApplyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnApplyActionPerformed
        new ApplyForm(this, api, job).setVisible(true);
        load();
    }//GEN-LAST:event_btnApplyActionPerformed

    private void btnChatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnChatActionPerformed
        MainForm.of(this).open(new ChatForm(api, job.get("myRoom").asText()));
    }//GEN-LAST:event_btnChatActionPerformed

    private void btnOwnerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOwnerActionPerformed
        new MemberForm(this, api, job.get("ownerId").asText()).setVisible(true);
    }//GEN-LAST:event_btnOwnerActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnApply;
    private javax.swing.JButton btnChat;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnOwner;
    private javax.swing.JLabel lblInfo;
    private javax.swing.JLabel lblInfo2;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrDescription;
    private javax.swing.JTextArea txtDescription;
    // End of variables declaration//GEN-END:variables
}
