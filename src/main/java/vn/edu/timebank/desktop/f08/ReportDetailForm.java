package vn.edu.timebank.desktop.f08;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.io.File;
import java.util.Map;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F08 · Chi tiết một đơn: lịch sử xử lý và các bước tiếp theo. */
public class ReportDetailForm extends javax.swing.JDialog {
    private final Api api;
    private final String id;
    private final boolean admin;
    private JsonNode report;
    private File image;

    public ReportDetailForm(Component owner, Api api, String id, boolean admin) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.id = id;
        this.admin = admin;
        initComponents();
        Ui.place(this, owner);
        load();
    }

    private void load() {
        Ui.run(this, () -> api.get("/disputes/" + id), r -> {
            report = r.get("report");
            boolean dispute = report.get("kind").asText().equals("DISPUTE"), mine = report.get("mine").asBoolean(), accused = api.memberId().equals(Ui.text(report.get("target_id")));
            String status = report.get("status").asText();
            lblTitle.setText(Ui.vi(report.get("kind")) + ": " + Ui.text(report.get("title")));
            lblInfo.setText(Ui.vi(report.get("category")) + " · " + Ui.vi(status) + (Ui.blank(report.get("target_name")) ? "" : " · bên bị tố cáo: " + Ui.text(report.get("target_name")))
                    + (dispute ? " · hợp đồng " + report.get("amount").asText() + " TimeCoin" : "") + (Ui.blank(report.get("award")) ? "" : " · trả người làm " + report.get("award").asText()));
            Ui.fill(tblEvents, r.get("events"), e -> new Object[]{Ui.time(e.get("created_at")), e.get("by_owner").asBoolean() ? Ui.text(e.get("actor_name")) : "Quản trị viên", Ui.vi(e.get("status")), Ui.text(e.get("note")), e.get("image").asBoolean() ? "Có" : ""});
            btnWithdraw.setVisible(!admin && !dispute && status.equals("SUBMITTED"));
            pnlSupplement.setVisible(!admin && !accused && status.equals("NEED_MORE_INFO"));
            btnEvidence.setVisible(admin && dispute);
            btnClaim.setVisible(admin && report.get("claimable").asBoolean() && !mine);
            btnDecide.setVisible(admin && mine && (status.equals("UNDER_REVIEW") || status.equals("NEED_MORE_INFO")));
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblInfo = new javax.swing.JLabel();
        scrEvents = new javax.swing.JScrollPane();
        tblEvents = new javax.swing.JTable();
        btnImage = new javax.swing.JButton();
        btnWithdraw = new javax.swing.JButton();
        btnEvidence = new javax.swing.JButton();
        btnClaim = new javax.swing.JButton();
        btnDecide = new javax.swing.JButton();
        pnlSupplement = new javax.swing.JPanel();
        scrNote = new javax.swing.JScrollPane();
        txtNote = new javax.swing.JTextArea();
        btnAttach = new javax.swing.JButton();
        lblImage = new javax.swing.JLabel();
        btnSend = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Hồ sơ");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Hồ sơ");

        lblInfo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblInfo.setForeground(new java.awt.Color(83, 104, 118));
        lblInfo.setText("…");

        tblEvents.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Lúc", "Người thực hiện", "Trạng thái", "Nội dung", "Ảnh"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblEvents.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblEvents.setForeground(new java.awt.Color(23, 47, 60));
        tblEvents.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblEvents.setRowHeight(36);
        tblEvents.setShowVerticalLines(false);
        tblEvents.setFillsViewportHeight(true);
        tblEvents.setGridColor(new java.awt.Color(223, 232, 235));
        tblEvents.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblEvents.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrEvents.setViewportView(tblEvents);

        btnImage.setBackground(new java.awt.Color(255, 255, 255));
        btnImage.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnImage.setForeground(new java.awt.Color(7, 111, 101));
        btnImage.setText("Xem ảnh của dòng đang chọn");
        btnImage.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnImageActionPerformed(evt);
            }
        });

        btnWithdraw.setBackground(new java.awt.Color(255, 255, 255));
        btnWithdraw.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnWithdraw.setForeground(new java.awt.Color(166, 59, 50));
        btnWithdraw.setText("Rút đơn");
        btnWithdraw.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnWithdrawActionPerformed(evt);
            }
        });

        btnEvidence.setBackground(new java.awt.Color(255, 255, 255));
        btnEvidence.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnEvidence.setForeground(new java.awt.Color(7, 111, 101));
        btnEvidence.setText("Bằng chứng của hợp đồng");
        btnEvidence.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEvidenceActionPerformed(evt);
            }
        });

        btnClaim.setBackground(new java.awt.Color(8, 126, 115));
        btnClaim.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClaim.setForeground(new java.awt.Color(255, 255, 255));
        btnClaim.setText("Tiếp nhận");
        btnClaim.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnClaimActionPerformed(evt);
            }
        });

        btnDecide.setBackground(new java.awt.Color(8, 126, 115));
        btnDecide.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnDecide.setForeground(new java.awt.Color(255, 255, 255));
        btnDecide.setText("Xử lý");
        btnDecide.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDecideActionPerformed(evt);
            }
        });

        pnlSupplement.setBackground(new java.awt.Color(255, 255, 255));
        pnlSupplement.setBorder(javax.swing.BorderFactory.createTitledBorder("Quản trị viên cần thêm thông tin"));

        txtNote.setColumns(20);
        txtNote.setLineWrap(true);
        txtNote.setRows(4);
        txtNote.setWrapStyleWord(true);
        txtNote.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtNote.setForeground(new java.awt.Color(23, 47, 60));
        scrNote.setViewportView(txtNote);

        btnAttach.setBackground(new java.awt.Color(255, 255, 255));
        btnAttach.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAttach.setForeground(new java.awt.Color(7, 111, 101));
        btnAttach.setText("Đính kèm ảnh");
        btnAttach.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAttachActionPerformed(evt);
            }
        });

        lblImage.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblImage.setForeground(new java.awt.Color(23, 47, 60));
        lblImage.setText("Chưa có ảnh");

        btnSend.setBackground(new java.awt.Color(8, 126, 115));
        btnSend.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSend.setForeground(new java.awt.Color(255, 255, 255));
        btnSend.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/send-w.png"))); // NOI18N
        btnSend.setText("Gửi bổ sung");
        btnSend.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSendActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlSupplementLayout = new javax.swing.GroupLayout(pnlSupplement);
        pnlSupplement.setLayout(pnlSupplementLayout);
        pnlSupplementLayout.setHorizontalGroup(
            pnlSupplementLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSupplementLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlSupplementLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrNote, 0, 600, Short.MAX_VALUE)
                    .addGroup(pnlSupplementLayout.createSequentialGroup()
                        .addComponent(btnAttach)
                        .addGap(9, 9, 9)
                        .addComponent(lblImage)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnSend)))
                .addGap(16, 16, 16))
        );
        pnlSupplementLayout.setVerticalGroup(
            pnlSupplementLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSupplementLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrNote, javax.swing.GroupLayout.PREFERRED_SIZE, 70, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addGroup(pnlSupplementLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnAttach, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblImage)
                    .addComponent(btnSend, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );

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
                    .addComponent(lblInfo, 0, 700, Short.MAX_VALUE)
                    .addComponent(scrEvents, 0, 760, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnImage)
                        .addGap(9, 9, 9)
                        .addComponent(btnWithdraw)
                        .addGap(9, 9, 9)
                        .addComponent(btnEvidence)
                        .addGap(9, 9, 9)
                        .addComponent(btnClaim)
                        .addGap(9, 9, 9)
                        .addComponent(btnDecide))
                    .addComponent(pnlSupplement, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnClose)))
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
                .addComponent(scrEvents, 0, 240, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnImage, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnWithdraw, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnEvidence, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClaim, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnDecide, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(pnlSupplement, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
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

    private void btnImageActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnImageActionPerformed
        JsonNode event = Ui.need(tblEvents);
        if (event == null) return;
        if (!event.get("image").asBoolean()) Ui.info(this, "Dòng này không có ảnh.");
        else Ui.run(this, () -> api.bytes("/disputes/" + id + "/images/" + event.get("revision").asText()), picture -> Ui.showImage(this, "Ảnh minh chứng", picture));
    }//GEN-LAST:event_btnImageActionPerformed

    private void btnWithdrawActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnWithdrawActionPerformed
        if (Ui.ask(this, "Rút đơn tố cáo này?")) Ui.act(this, () -> api.post("/disputes/" + id + "/withdraw", Api.body("revision", report.get("revision").asInt())), this::load);
    }//GEN-LAST:event_btnWithdrawActionPerformed

    private void btnEvidenceActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEvidenceActionPerformed
        new EvidenceForm(this, api, report).setVisible(true);
    }//GEN-LAST:event_btnEvidenceActionPerformed

    private void btnClaimActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClaimActionPerformed
        Ui.act(this, () -> api.post("/admin/disputes/" + id + "/CLAIM", Api.body("revision", report.get("revision").asInt())), this::load);
    }//GEN-LAST:event_btnClaimActionPerformed

    private void btnDecideActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDecideActionPerformed
        new ReportDecideForm(this, api, report).setVisible(true);
        load();
    }//GEN-LAST:event_btnDecideActionPerformed

    private void btnAttachActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAttachActionPerformed
        image = Ui.chooseFile(this, "Ảnh PNG, JPG", "png", "jpg", "jpeg");
        lblImage.setText(image == null ? "Chưa có ảnh" : image.getName());
    }//GEN-LAST:event_btnAttachActionPerformed

    private void btnSendActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSendActionPerformed
        var entry = Api.body("revision", report.get("revision").asInt(), "note", txtNote.getText());
        Ui.act(this, () -> {
            if (image == null) api.post("/disputes/" + id + "/supplement", entry);
            else api.upload("/disputes/" + id + "/supplement", Map.of("entry", entry), "image", image);
        }, this::load);
    }//GEN-LAST:event_btnSendActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAttach;
    private javax.swing.JButton btnClaim;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnDecide;
    private javax.swing.JButton btnEvidence;
    private javax.swing.JButton btnImage;
    private javax.swing.JButton btnSend;
    private javax.swing.JButton btnWithdraw;
    private javax.swing.JLabel lblImage;
    private javax.swing.JLabel lblInfo;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JPanel pnlSupplement;
    private javax.swing.JScrollPane scrEvents;
    private javax.swing.JScrollPane scrNote;
    private javax.swing.JTable tblEvents;
    private javax.swing.JTextArea txtNote;
    // End of variables declaration//GEN-END:variables
}
