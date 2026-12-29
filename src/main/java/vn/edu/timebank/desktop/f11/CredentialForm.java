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
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();
        scrCredentials = new javax.swing.JScrollPane();
        tblCredentials = new javax.swing.JTable();
        btnReview = new javax.swing.JButton();
        btnPublic = new javax.swing.JButton();
        btnProof = new javax.swing.JButton();
        btnOriginal = new javax.swing.JButton();
        btnUpload = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setText("Chứng chỉ của tôi");
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N

        btnPrev.setText("Trang trước");
        btnPrev.setForeground(new java.awt.Color(7, 111, 101));
        btnPrev.setBackground(new java.awt.Color(255, 255, 255));
        btnPrev.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPrev.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/left-t.png"))); // NOI18N
        btnPrev.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrevActionPerformed(evt);
            }
        });

        lblPage.setText("Trang 1");
        lblPage.setForeground(new java.awt.Color(83, 104, 118));
        lblPage.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        btnNext.setText("Trang sau");
        btnNext.setForeground(new java.awt.Color(7, 111, 101));
        btnNext.setBackground(new java.awt.Color(255, 255, 255));
        btnNext.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNext.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/right-t.png"))); // NOI18N
        btnNext.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNextActionPerformed(evt);
            }
        });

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
        tblCredentials.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblCredentials.setForeground(new java.awt.Color(23, 47, 60));
        tblCredentials.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblCredentials.setRowHeight(36);
        tblCredentials.setShowVerticalLines(false);
        tblCredentials.setFillsViewportHeight(true);
        tblCredentials.setGridColor(new java.awt.Color(223, 232, 235));
        tblCredentials.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblCredentials.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrCredentials.setViewportView(tblCredentials);

        btnReview.setText("Che và gửi duyệt");
        btnReview.setForeground(new java.awt.Color(7, 111, 101));
        btnReview.setBackground(new java.awt.Color(255, 255, 255));
        btnReview.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnReview.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReviewActionPerformed(evt);
            }
        });

        btnPublic.setText("Công khai / riêng tư");
        btnPublic.setForeground(new java.awt.Color(7, 111, 101));
        btnPublic.setBackground(new java.awt.Color(255, 255, 255));
        btnPublic.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPublic.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPublicActionPerformed(evt);
            }
        });

        btnProof.setText("Chứng thực");
        btnProof.setForeground(new java.awt.Color(7, 111, 101));
        btnProof.setBackground(new java.awt.Color(255, 255, 255));
        btnProof.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnProof.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProofActionPerformed(evt);
            }
        });

        btnOriginal.setText("Lưu bản gốc");
        btnOriginal.setForeground(new java.awt.Color(7, 111, 101));
        btnOriginal.setBackground(new java.awt.Color(255, 255, 255));
        btnOriginal.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOriginal.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOriginalActionPerformed(evt);
            }
        });

        btnUpload.setText("Tải lên");
        btnUpload.setForeground(new java.awt.Color(255, 255, 255));
        btnUpload.setBackground(new java.awt.Color(8, 126, 115));
        btnUpload.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnUpload.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/file-w.png"))); // NOI18N
        btnUpload.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUploadActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblTitle, 0, 300, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnPrev)
                        .addGap(9, 9, 9)
                        .addComponent(lblPage)
                        .addGap(9, 9, 9)
                        .addComponent(btnNext))
                    .addComponent(scrCredentials, 0, 820, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnReview)
                        .addGap(9, 9, 9)
                        .addComponent(btnPublic)
                        .addGap(9, 9, 9)
                        .addComponent(btnProof)
                        .addGap(9, 9, 9)
                        .addComponent(btnOriginal)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnUpload)))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblTitle)
                    .addComponent(btnPrev, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPage)
                    .addComponent(btnNext, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addComponent(scrCredentials, 110, 329, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnReview, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnPublic, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnProof, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnOriginal, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnUpload, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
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
