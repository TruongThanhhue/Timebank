package vn.edu.timebank.desktop.f11;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F11 · Quản trị viên xem hồ sơ chứng chỉ của mọi người. */
public class CredentialAdminForm extends javax.swing.JPanel {
    private final Api api;
    private int page;

    public CredentialAdminForm(Api api) {
        this.api = api;
        initComponents();
        load();
    }

    private void load() {
        Ui.run(this, () -> api.get("/admin/credentials?size=20&page=" + page), r -> {
            Ui.fill(tblCredentials, r.get("items"), c -> new Object[]{Ui.text(c.get("ownerName")), Ui.text(c.get("title")), Ui.text(c.get("skillName")), Ui.blank(c.get("level")) ? "" : "Cấp " + c.get("level").asText(), CredentialForm.state(c), c.get("pages").asInt(), Ui.time(c.get("createdAt"))});
            lblPage.setText("Trang " + (page + 1));
            btnPrev.setEnabled(page > 0);
            btnNext.setEnabled(r.get("hasNext").asBoolean());
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        scrCredentials = new javax.swing.JScrollPane();
        tblCredentials = new javax.swing.JTable();
        btnReview = new javax.swing.JButton();
        btnProof = new javax.swing.JButton();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Duyệt chứng chỉ");

        tblCredentials.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Chủ hồ sơ", "Chứng chỉ", "Kỹ năng", "Cấp", "Trạng thái duyệt", "Số trang", "Gửi lúc"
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

        btnReview.setBackground(new java.awt.Color(8, 126, 115));
        btnReview.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnReview.setForeground(new java.awt.Color(255, 255, 255));
        btnReview.setText("Xem và duyệt");
        btnReview.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReviewActionPerformed(evt);
            }
        });

        btnProof.setBackground(new java.awt.Color(255, 255, 255));
        btnProof.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnProof.setForeground(new java.awt.Color(7, 111, 101));
        btnProof.setText("Cấp / đình chỉ / thu hồi chứng thực");
        btnProof.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProofActionPerformed(evt);
            }
        });

        btnPrev.setBackground(new java.awt.Color(255, 255, 255));
        btnPrev.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPrev.setForeground(new java.awt.Color(7, 111, 101));
        btnPrev.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/left-t.png"))); // NOI18N
        btnPrev.setText("Trang trước");
        btnPrev.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrevActionPerformed(evt);
            }
        });

        lblPage.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPage.setForeground(new java.awt.Color(83, 104, 118));
        lblPage.setText("Trang 1");

        btnNext.setBackground(new java.awt.Color(255, 255, 255));
        btnNext.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNext.setForeground(new java.awt.Color(7, 111, 101));
        btnNext.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/right-t.png"))); // NOI18N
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
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(scrCredentials, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnReview)
                        .addGap(9, 9, 9)
                        .addComponent(btnProof)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnPrev)
                        .addGap(9, 9, 9)
                        .addComponent(lblPage)
                        .addGap(9, 9, 9)
                        .addComponent(btnNext)))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(scrCredentials, 0, 470, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnReview, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnProof, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnPrev, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPage)
                    .addComponent(btnNext, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnReviewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReviewActionPerformed
        JsonNode c = Ui.need(tblCredentials);
        if (c == null) return;
        new CredentialReviewForm(this, api, c).setVisible(true);
        load();
    }//GEN-LAST:event_btnReviewActionPerformed

    private void btnProofActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnProofActionPerformed
        JsonNode c = Ui.need(tblCredentials);
        if (c == null) return;
        if (c.get("reviewState").asText().equals("APPROVED")) new ProofForm(this, api, c).setVisible(true);
        else Ui.info(this, "Hãy duyệt chứng chỉ này trước.");
        load();
    }//GEN-LAST:event_btnProofActionPerformed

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
    private javax.swing.JButton btnPrev;
    private javax.swing.JButton btnProof;
    private javax.swing.JButton btnReview;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrCredentials;
    private javax.swing.JTable tblCredentials;
    // End of variables declaration//GEN-END:variables
}
