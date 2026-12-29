package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f02.MatchWorkerForm;

/** F12 · Tin tôi đăng: đăng, sửa, đóng, xem đơn. */
public class MyJobForm extends javax.swing.JPanel {
    private final Api api;
    private int page;

    public MyJobForm(Api api) {
        this.api = api;
        initComponents();
        load();
    }

    private void load() {
        Ui.run(this, () -> api.get("/jobs?mine=true&state=ALL&size=20&page=" + page), r -> {
            Ui.fill(tblJobs, r.get("items"), j -> new Object[]{Ui.text(j.at("/terms/title")), Ui.text(j.get("skillName")), Ui.vi(j.at("/terms/workMode")), j.at("/terms/price").asLong(), Ui.time(j.at("/terms/deadline")),
                j.get("pending").asInt() + "/" + j.at("/terms/maxApplicants").asInt(), j.get("total").asInt(), Ui.vi(j.get("state"))});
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
        scrJobs = new javax.swing.JScrollPane();
        tblJobs = new javax.swing.JTable();
        btnAdd = new javax.swing.JButton();
        btnEdit = new javax.swing.JButton();
        btnCloseJob = new javax.swing.JButton();
        btnApplicants = new javax.swing.JButton();
        btnMatch = new javax.swing.JButton();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Tin tôi đăng");

        tblJobs.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Việc", "Kỹ năng", "Hình thức", "TimeCoin", "Hạn nộp", "Đơn chờ", "Tổng đơn", "Trạng thái"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblJobs.setRowHeight(26);
        tblJobs.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrJobs.setViewportView(tblJobs);

        btnAdd.setBackground(new java.awt.Color(15, 118, 110));
        btnAdd.setForeground(new java.awt.Color(255, 255, 255));
        btnAdd.setText("Đăng tin mới");
        btnAdd.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddActionPerformed(evt);
            }
        });

        btnEdit.setText("Sửa tin");
        btnEdit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEditActionPerformed(evt);
            }
        });

        btnCloseJob.setText("Đóng tin");
        btnCloseJob.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseJobActionPerformed(evt);
            }
        });

        btnApplicants.setText("Đơn ứng tuyển");
        btnApplicants.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnApplicantsActionPerformed(evt);
            }
        });

        btnMatch.setText("Gợi ý người làm");
        btnMatch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMatchActionPerformed(evt);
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
                    .addComponent(scrJobs, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnAdd)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnEdit)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnCloseJob)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnApplicants)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnMatch)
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
                .addComponent(scrJobs, 0, 470, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnAdd)
                    .addComponent(btnEdit)
                    .addComponent(btnCloseJob)
                    .addComponent(btnApplicants)
                    .addComponent(btnMatch)
                    .addComponent(btnPrev)
                    .addComponent(lblPage)
                    .addComponent(btnNext))
                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnAddActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddActionPerformed
        new JobEditForm(this, api, null).setVisible(true);
        load();
    }//GEN-LAST:event_btnAddActionPerformed

    private void btnEditActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEditActionPerformed
        JsonNode job = Ui.need(tblJobs);
        if (job == null) return;
        new JobEditForm(this, api, job).setVisible(true);
        load();
    }//GEN-LAST:event_btnEditActionPerformed

    private void btnCloseJobActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseJobActionPerformed
        JsonNode job = Ui.need(tblJobs);
        if (job != null && Ui.ask(this, "Đóng tin này? Đơn đang chờ sẽ bị từ chối."))
            Ui.act(this, () -> api.post("/jobs/" + job.get("id").asText() + "/close?revision=" + job.get("revision").asText(), null), this::load);
    }//GEN-LAST:event_btnCloseJobActionPerformed

    private void btnApplicantsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnApplicantsActionPerformed
        JsonNode job = Ui.need(tblJobs);
        if (job == null) return;
        new ApplicantForm(this, api, job).setVisible(true);
        load();
    }//GEN-LAST:event_btnApplicantsActionPerformed

    private void btnMatchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMatchActionPerformed
        JsonNode job = Ui.need(tblJobs);
        if (job != null) new MatchWorkerForm(this, api, job).setVisible(true);
    }//GEN-LAST:event_btnMatchActionPerformed

    private void btnPrevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevActionPerformed
        page--;
        load();
    }//GEN-LAST:event_btnPrevActionPerformed

    private void btnNextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextActionPerformed
        page++;
        load();
    }//GEN-LAST:event_btnNextActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdd;
    private javax.swing.JButton btnApplicants;
    private javax.swing.JButton btnCloseJob;
    private javax.swing.JButton btnEdit;
    private javax.swing.JButton btnMatch;
    private javax.swing.JButton btnNext;
    private javax.swing.JButton btnPrev;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrJobs;
    private javax.swing.JTable tblJobs;
    // End of variables declaration//GEN-END:variables
}
