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

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Hồ sơ");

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
        tblEvents.setRowHeight(26);
        tblEvents.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrEvents.setViewportView(tblEvents);

        btnImage.setText("Xem ảnh của dòng đang chọn");
        btnImage.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnImageActionPerformed(evt);
            }
        });

        btnWithdraw.setText("Rút đơn");
        btnWithdraw.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnWithdrawActionPerformed(evt);
            }
        });

        btnEvidence.setText("Bằng chứng của hợp đồng");
        btnEvidence.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEvidenceActionPerformed(evt);
            }
        });

        btnClaim.setBackground(new java.awt.Color(15, 118, 110));
        btnClaim.setForeground(new java.awt.Color(255, 255, 255));
        btnClaim.setText("Tiếp nhận");
        btnClaim.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnClaimActionPerformed(evt);
            }
        });

        btnDecide.setBackground(new java.awt.Color(15, 118, 110));
        btnDecide.setForeground(new java.awt.Color(255, 255, 255));
        btnDecide.setText("Xử lý");
        btnDecide.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDecideActionPerformed(evt);
            }
        });

        pnlSupplement.setBorder(javax.swing.BorderFactory.createTitledBorder("Quản trị viên cần thêm thông tin"));

        txtNote.setColumns(20);
        txtNote.setLineWrap(true);
        txtNote.setRows(4);
        txtNote.setWrapStyleWord(true);
        scrNote.setViewportView(txtNote);

        btnAttach.setText("Đính kèm ảnh");
        btnAttach.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAttachActionPerformed(evt);
            }
        });

        lblImage.setText("Chưa có ảnh");

        btnSend.setBackground(new java.awt.Color(15, 118, 110));
        btnSend.setForeground(new java.awt.Color(255, 255, 255));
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
                .addContainerGap()
                .addGroup(pnlSupplementLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrNote, 0, 600, Short.MAX_VALUE)
                    .addGroup(pnlSupplementLayout.createSequentialGroup()
                        .addComponent(btnAttach)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblImage)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnSend)))
                .addContainerGap())
        );
        pnlSupplementLayout.setVerticalGroup(
            pnlSupplementLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSupplementLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(scrNote, javax.swing.GroupLayout.PREFERRED_SIZE, 70, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlSupplementLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnAttach)
                    .addComponent(lblImage)
                    .addComponent(btnSend))
                .addContainerGap())
        );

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
                    .addComponent(lblInfo, 0, 700, Short.MAX_VALUE)
                    .addComponent(scrEvents, 0, 760, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnImage)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnWithdraw)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnEvidence)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnClaim)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnDecide))
                    .addComponent(pnlSupplement, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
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
                .addComponent(scrEvents, 0, 240, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnImage)
                    .addComponent(btnWithdraw)
                    .addComponent(btnEvidence)
                    .addComponent(btnClaim)
                    .addComponent(btnDecide))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(pnlSupplement, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnClose)
                .addContainerGap())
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
    private javax.swing.JPanel pnlSupplement;
    private javax.swing.JScrollPane scrEvents;
    private javax.swing.JScrollPane scrNote;
    private javax.swing.JTable tblEvents;
    private javax.swing.JTextArea txtNote;
    // End of variables declaration//GEN-END:variables
}
