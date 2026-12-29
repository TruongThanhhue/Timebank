package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f02.MatchWorkerForm;
import vn.edu.timebank.desktop.f10.SlotForm;
import java.awt.BorderLayout;
import static vn.edu.timebank.desktop.Style.*;

/** F12 · Tin tôi đăng: đăng, sửa, đóng, xem đơn. */
public class MyJobForm extends javax.swing.JPanel {
    private final Api api;
    private int page;

    public MyJobForm(Api api) {
        this.api = api;
        initComponents();
        for(var b:new javax.swing.JButton[]{btnMatch,slot,btnEdit,btnCloseJob,btnApplicants})b.setEnabled(false);
        tblJobs.getSelectionModel().addListSelectionListener(e->{
            var j=Ui.selected(tblJobs);boolean open=j!=null && "OPEN".equals(j.path("state").asText());
            btnApplicants.setEnabled(j!=null);btnMatch.setEnabled(open);slot.setEnabled(open);
            btnEdit.setEnabled(open&&j.path("total").asInt()==0);
            btnCloseJob.setEnabled(j!=null && !java.util.Set.of("CLOSED","FILLED").contains(j.path("state").asText()));
        });
        openOnDoubleClick(tblJobs,btnApplicants);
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
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();
        scrJobs = new javax.swing.JScrollPane();
        tblJobs = new javax.swing.JTable();
        btnMatch = new javax.swing.JButton();
        slot = new javax.swing.JButton();
        btnEdit = new javax.swing.JButton();
        btnCloseJob = new javax.swing.JButton();
        btnApplicants = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Tin của tôi");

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
        tblJobs.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblJobs.setForeground(new java.awt.Color(23, 47, 60));
        tblJobs.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblJobs.setRowHeight(36);
        tblJobs.setShowVerticalLines(false);
        tblJobs.setFillsViewportHeight(true);
        tblJobs.setGridColor(new java.awt.Color(223, 232, 235));
        tblJobs.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblJobs.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrJobs.setViewportView(tblJobs);

        btnMatch.setBackground(new java.awt.Color(255, 255, 255));
        btnMatch.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnMatch.setForeground(new java.awt.Color(7, 111, 101));
        btnMatch.setText("Gợi ý người làm");
        btnMatch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMatchActionPerformed(evt);
            }
        });

        slot.setBackground(new java.awt.Color(255, 255, 255));
        slot.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        slot.setForeground(new java.awt.Color(7, 111, 101));
        slot.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/calendar-t.png"))); // NOI18N
        slot.setText("Ca dự kiến");
        slot.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                slotActionPerformed(evt);
            }
        });

        btnEdit.setBackground(new java.awt.Color(255, 255, 255));
        btnEdit.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnEdit.setForeground(new java.awt.Color(7, 111, 101));
        btnEdit.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/edit-t.png"))); // NOI18N
        btnEdit.setText("Sửa tin");
        btnEdit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEditActionPerformed(evt);
            }
        });

        btnCloseJob.setBackground(new java.awt.Color(255, 255, 255));
        btnCloseJob.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCloseJob.setForeground(new java.awt.Color(166, 59, 50));
        btnCloseJob.setText("Đóng tin");
        btnCloseJob.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseJobActionPerformed(evt);
            }
        });

        btnApplicants.setBackground(new java.awt.Color(8, 126, 115));
        btnApplicants.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnApplicants.setForeground(new java.awt.Color(255, 255, 255));
        btnApplicants.setText("Đơn ứng tuyển");
        btnApplicants.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnApplicantsActionPerformed(evt);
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
                        .addComponent(lblTitle)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnPrev)
                        .addGap(9, 9, 9)
                        .addComponent(lblPage)
                        .addGap(9, 9, 9)
                        .addComponent(btnNext))
                    .addComponent(scrJobs, 0, 848, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnMatch)
                        .addGap(9, 9, 9)
                        .addComponent(slot)
                        .addGap(9, 9, 9)
                        .addComponent(btnEdit)
                        .addGap(9, 9, 9)
                        .addComponent(btnCloseJob)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnApplicants)))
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
                .addComponent(scrJobs, 100, 330, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnMatch, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(slot, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnEdit, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCloseJob, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnApplicants, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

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

    private void slotActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_slotActionPerformed
        var selected=Ui.need(tblJobs);
        if(selected!=null)new SlotForm(this,api,selected).setVisible(true);
    }//GEN-LAST:event_slotActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnApplicants;
    private javax.swing.JButton btnCloseJob;
    private javax.swing.JButton btnEdit;
    private javax.swing.JButton btnMatch;
    private javax.swing.JButton btnNext;
    private javax.swing.JButton btnPrev;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrJobs;
    private javax.swing.JButton slot;
    private javax.swing.JTable tblJobs;
    // End of variables declaration//GEN-END:variables
}
