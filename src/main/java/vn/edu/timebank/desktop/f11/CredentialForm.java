package vn.edu.timebank.desktop.f11;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F11 · Chứng chỉ của tôi. */
public class CredentialForm extends javax.swing.JPanel {
    private final Api api;
    private int page;

    public CredentialForm(Api api) {
        this.api = api;
        initComponents();
        load();
    }

    private void load() {
        Ui.run(this, () -> api.get("/credentials/me?size=20&page=" + page), r -> {
            Ui.fill(tblCredentials, r.get("items"), c -> new Object[]{Ui.text(c.get("title")), Ui.text(c.get("skillName")), Ui.blank(c.get("level")) ? "" : "Cấp " + c.get("level").asText(), state(c), c.get("visible").asBoolean() ? "Công khai" : "Riêng tư", c.get("pages").asInt(), Ui.time(c.get("createdAt"))});
            lblPage.setText("Trang " + (page + 1));
            btnPrev.setEnabled(page > 0);
            btnNext.setEnabled(r.get("hasNext").asBoolean());
        });
    }
    static String state(JsonNode c) {
        return switch (c.get("reviewState").asText()) {
            case "NEW" -> "Chưa gửi duyệt";
            case "DRAFT" -> "Bản nháp, chưa gửi";
            case "PENDING" -> "Chờ quản trị viên duyệt";
            default -> Ui.vi(c.get("reviewState"));
        };
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        scrCredentials = new javax.swing.JScrollPane();
        tblCredentials = new javax.swing.JTable();
        btnUpload = new javax.swing.JButton();
        btnReview = new javax.swing.JButton();
        btnPublic = new javax.swing.JButton();
        btnProof = new javax.swing.JButton();
        btnOriginal = new javax.swing.JButton();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Chứng chỉ của tôi");

        tblCredentials.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Chứng chỉ", "Kỹ năng", "Cấp", "Trạng thái duyệt", "Hiển thị", "Số trang", "Gửi lúc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblCredentials.setRowHeight(26);
        tblCredentials.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrCredentials.setViewportView(tblCredentials);

        btnUpload.setBackground(new java.awt.Color(15, 118, 110));
        btnUpload.setForeground(new java.awt.Color(255, 255, 255));
        btnUpload.setText("Tải lên");
        btnUpload.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUploadActionPerformed(evt);
            }
        });

        btnReview.setText("Che và gửi duyệt");
        btnReview.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReviewActionPerformed(evt);
            }
        });

        btnPublic.setText("Công khai / riêng tư");
        btnPublic.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPublicActionPerformed(evt);
            }
        });

        btnProof.setText("Chứng thực");
        btnProof.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProofActionPerformed(evt);
            }
        });

        btnOriginal.setText("Lưu bản gốc");
        btnOriginal.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOriginalActionPerformed(evt);
            }
        });

        btnPrev.setText("Trang trước");
        btnPrev.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrevActionPerformed(evt);
            }
        });

        lblPage.setText("Trang 1");

        btnNext.setText("Trang sau");
        btnNext.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNextActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addComponent(scrCredentials, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnUpload)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnReview)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnPublic)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnProof)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnOriginal)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnPrev)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblPage)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnNext)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrCredentials, 0, 440, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnUpload)
                    .addComponent(btnReview)
                    .addComponent(btnPublic)
                    .addComponent(btnProof)
                    .addComponent(btnOriginal)
                    .addComponent(btnPrev)
                    .addComponent(lblPage)
                    .addComponent(btnNext))
                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnUploadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUploadActionPerformed
        new CredentialUploadForm(this, api).setVisible(true);
        load();
    }//GEN-LAST:event_btnUploadActionPerformed

    private void btnReviewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReviewActionPerformed
        JsonNode c = Ui.need(tblCredentials);
        if (c == null) return;
        new RedactForm(this, api, c).setVisible(true);
        load();
    }//GEN-LAST:event_btnReviewActionPerformed

    private void btnPublicActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPublicActionPerformed
        JsonNode c = Ui.need(tblCredentials);
        if (c != null) Ui.act(this, () -> api.put("/credentials/" + c.get("id").asText() + "/public", Api.body("visible", !c.get("visible").asBoolean())), this::load);
    }//GEN-LAST:event_btnPublicActionPerformed

    private void btnProofActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnProofActionPerformed
        JsonNode c = Ui.need(tblCredentials);
        if (c == null) return;
        if (c.get("reviewState").asText().equals("APPROVED")) new ProofForm(this, api, c).setVisible(true);
        else Ui.info(this, "Chứng chỉ này chưa được duyệt.");
    }//GEN-LAST:event_btnProofActionPerformed

    private void btnOriginalActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOriginalActionPerformed
        JsonNode c = Ui.need(tblCredentials);
        if (c == null) return;
        String ending = c.get("mediaType").asText().endsWith("pdf") ? ".pdf" : c.get("mediaType").asText().endsWith("png") ? ".png" : ".jpg";
        Ui.run(this, () -> api.bytes("/credentials/" + c.get("id").asText() + "/original"), file -> Ui.saveFile(this, "chung-chi" + ending, file));
    }//GEN-LAST:event_btnOriginalActionPerformed

    private void btnPrevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevActionPerformed
        page--;
        load();
    }//GEN-LAST:event_btnPrevActionPerformed

    private void btnNextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextActionPerformed
        page++;
        load();
    }//GEN-LAST:event_btnNextActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnNext;
    private javax.swing.JButton btnOriginal;
    private javax.swing.JButton btnPrev;
    private javax.swing.JButton btnProof;
    private javax.swing.JButton btnPublic;
    private javax.swing.JButton btnReview;
    private javax.swing.JButton btnUpload;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrCredentials;
    private javax.swing.JTable tblCredentials;
    // End of variables declaration//GEN-END:variables
}
