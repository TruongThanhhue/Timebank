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
        report.setVisible(false);
        btnOwner.setEnabled(false);
        btnApply.setEnabled(false);
        btnChat.setEnabled(false);
        lblTitle.setText("Đang tải chi tiết công việc…");
        lblInfo.setText(" ");
        lblInfo2.setText(" ");
        txtDescription.setText("");
        Ui.place(this, owner);
        load();
    }

    private void load() {
        Ui.run(this, () -> new JsonNode[]{api.get("/jobs/"+id),api.get("/me/job-quota")}, result -> {
            var j=result[0];
            boolean quota=result[1].path("used").asInt()<result[1].path("dailyLimit").asInt();
            job = j;
            JsonNode t = j.get("terms");
            int level = t.get("requiredLevel").asInt();
            lblTitle.setText(Ui.text(t.get("title")));
            lblInfo.setText(Ui.text(j.get("ownerName")) + " · " + Ui.text(j.get("skillName")) + " · " + Ui.vi(t.get("workMode")) + " · " + t.get("price").asText() + " TimeCoin · " + Ui.vi(j.get("state")));
            lblInfo2.setText("Hạn nộp " + Ui.time(t.get("deadline")) + " · " + (level == 0 ? "không cần chứng thực" : "cần chứng thực cấp " + level) + " · " + j.get("pending").asText() + "/" + t.get("maxApplicants").asText() + " đơn đang chờ"
                    + (Ui.blank(j.get("myStatus")) ? "" : " · đơn của bạn: " + Ui.vi(j.get("myStatus"))));
            lblTitle.setToolTipText(lblTitle.getText());
            txtDescription.setText(Ui.blank(t.get("description")) ? "Chưa có mô tả công việc." : Ui.text(t.get("description")));
            txtDescription.setCaretPosition(0);
            boolean mine = api.isMe(j.get("ownerId"));
            boolean eligible=!mine && Ui.blank(j.get("myStatus")) && j.path("state").asText().equals("OPEN");
            if(eligible&&!quota)lblInfo2.setText(lblInfo2.getText()+" · Hết lượt ứng tuyển hôm nay");
            btnApply.setVisible(eligible&&quota);
            btnChat.setText(Ui.blank(j.get("myRoom"))?"Thương lượng":"Mở tin nhắn");
            btnChat.setVisible(!Ui.blank(j.get("myRoom")) || eligible&&quota);
            btnOwner.setVisible(!mine);
            report.setVisible(!mine);
            btnOwner.setEnabled(true);
            btnApply.setEnabled(true);
            btnChat.setEnabled(true);
            lblInfo.setToolTipText(lblInfo.getText());
            lblInfo2.setToolTipText(lblInfo2.getText());
        }, error -> {
            lblTitle.setText("Không tải được chi tiết công việc");
            txtDescription.setText("Đóng cửa sổ và mở lại tin để thử lại.");
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblInfo = new javax.swing.JLabel();
        lblInfo2 = new javax.swing.JLabel();
        scrDescription = new javax.swing.JScrollPane();
        txtDescription = new javax.swing.JTextArea();
        btnOwner = new javax.swing.JButton();
        report = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();
        btnChat = new javax.swing.JButton();
        btnApply = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Tin việc làm");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Tên công việc");

        lblInfo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblInfo.setForeground(new java.awt.Color(83, 104, 118));
        lblInfo.setText("Người đăng · Kỹ năng · Hình thức · Giá TimeCoin · Trạng thái");

        lblInfo2.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblInfo2.setForeground(new java.awt.Color(83, 104, 118));
        lblInfo2.setText("Hạn nộp · Cấp chứng thực cần có · Số đơn đang chờ");

        txtDescription.setColumns(20);
        txtDescription.setEditable(false);
        txtDescription.setLineWrap(true);
        txtDescription.setRows(4);
        txtDescription.setWrapStyleWord(true);
        txtDescription.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtDescription.setForeground(new java.awt.Color(23, 47, 60));
        txtDescription.setText("Mô tả công việc hiện ở đây.");
        txtDescription.setBackground(new java.awt.Color(251, 253, 253));
        scrDescription.setViewportView(txtDescription);

        btnOwner.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOwner.setForeground(new java.awt.Color(7, 111, 101));
        btnOwner.setText("Hồ sơ người đăng");
        btnOwner.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOwnerActionPerformed(evt);
            }
        });

        report.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        report.setForeground(new java.awt.Color(7, 111, 101));
        report.setText("Tố cáo tin");
        report.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                reportActionPerformed(evt);
            }
        });

        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnChat.setBackground(new java.awt.Color(8, 126, 115));
        btnChat.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnChat.setForeground(new java.awt.Color(255, 255, 255));
        btnChat.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/chat-w.png"))); // NOI18N
        btnChat.setText("Thương lượng");
        btnChat.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnChatActionPerformed(evt);
            }
        });

        btnApply.setBackground(new java.awt.Color(8, 126, 115));
        btnApply.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnApply.setForeground(new java.awt.Color(255, 255, 255));
        btnApply.setText("Ứng tuyển");
        btnApply.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnApplyActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlBodyLayout = new javax.swing.GroupLayout(pnlBody);
        pnlBody.setLayout(pnlBodyLayout);
        pnlBodyLayout.setHorizontalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, 766, Short.MAX_VALUE)
                    .addComponent(lblInfo, 0, 766, Short.MAX_VALUE)
                    .addComponent(lblInfo2, 0, 766, Short.MAX_VALUE)
                    .addComponent(scrDescription, 0, 766, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnOwner)
                        .addGap(9, 9, 9)
                        .addComponent(report)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnClose)
                        .addGap(9, 9, 9)
                        .addComponent(btnChat)
                        .addGap(9, 9, 9)
                        .addComponent(btnApply)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(lblInfo)
                .addGap(10, 10, 10)
                .addComponent(lblInfo2)
                .addGap(10, 10, 10)
                .addComponent(scrDescription, 100, 265, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnOwner, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(report, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnChat, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnApply, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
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

    private void btnApplyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnApplyActionPerformed
        new ApplyForm(this, api, job).setVisible(true);
        load();
    }//GEN-LAST:event_btnApplyActionPerformed

    private void btnChatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnChatActionPerformed
        String room=Ui.text(job.get("myRoom"));
        if(room.isEmpty()){
            var first=new ApplyForm(this,api,job).negotiate();
            first.setVisible(true);
            room=first.room();
        }
        if (room!=null && !room.isEmpty())MainForm.of(this).open(new ChatForm(api,room));
    }//GEN-LAST:event_btnChatActionPerformed

    private void btnOwnerActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOwnerActionPerformed
        MemberForm.showDialog(this, api, job.get("ownerId").asText());
    }//GEN-LAST:event_btnOwnerActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void reportActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_reportActionPerformed
        if(job!=null)new vn.edu.timebank.desktop.f08.ReportCreateForm(this,api,null).forJob(id,lblTitle.getText()).setVisible(true);
    }//GEN-LAST:event_reportActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnApply;
    private javax.swing.JButton btnChat;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnOwner;
    private javax.swing.JLabel lblInfo;
    private javax.swing.JLabel lblInfo2;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JButton report;
    private javax.swing.JScrollPane scrDescription;
    private javax.swing.JTextArea txtDescription;
    // End of variables declaration//GEN-END:variables
}
