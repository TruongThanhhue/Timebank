package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F12 · Tìm việc làm và ứng tuyển. */
public class JobForm extends javax.swing.JPanel {
    private final Api api;
    private int page;

    public JobForm(Api api) {
        this.api = api;
        initComponents();
        Ui.options(cboMode, "", "Mọi hình thức", "ONLINE", "Trực tuyến", "OFFLINE", "Trực tiếp");
        Ui.options(cboState, "OPEN", "Đang nhận đơn", "ALL", "Mọi trạng thái", "CLOSED", "Đã đóng", "EXPIRED", "Hết hạn");
        cboSkill.addItem(new Ui.Item("", "Mọi kỹ năng"));
        txtKeyword.addActionListener(e -> btnSearch.doClick());
        Ui.run(this, () -> api.get("/skills"), skills -> {
            for (JsonNode s : skills) cboSkill.addItem(new Ui.Item(s.get("code").asText(), s.get("name").asText()));
        });
        load();
    }

    private void load() {
        String query = Api.query("keyword", txtKeyword.getText().trim(), "skillCode", Ui.code(cboSkill), "mode", Ui.code(cboMode), "state", Ui.code(cboState), "page", page, "size", 20);
        Ui.run(this, () -> new JsonNode[]{api.get("/jobs" + query), api.get("/me/job-quota")}, all -> {
            JsonNode r = all[0], quota = all[1];
            Ui.fill(tblJobs, r.get("items"), j -> new Object[]{Ui.text(j.at("/terms/title")), Ui.text(j.get("skillName")), Ui.vi(j.at("/terms/workMode")), j.at("/terms/price").asLong(), Ui.text(j.get("ownerName")),
                Ui.time(j.at("/terms/deadline")), j.get("pending").asInt() + "/" + j.at("/terms/maxApplicants").asInt(), Ui.vi(j.get("state")), Ui.vi(j.get("myStatus"))});
            lblQuota.setText("Còn " + (quota.get("dailyLimit").asInt() - quota.get("used").asInt()) + "/" + quota.get("dailyLimit").asText() + " lượt ứng tuyển hôm nay");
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
        lblKeyword = new javax.swing.JLabel();
        txtKeyword = new javax.swing.JTextField();
        cboSkill = new javax.swing.JComboBox<>();
        cboMode = new javax.swing.JComboBox<>();
        cboState = new javax.swing.JComboBox<>();
        btnSearch = new javax.swing.JButton();
        scrJobs = new javax.swing.JScrollPane();
        tblJobs = new javax.swing.JTable();
        btnOpen = new javax.swing.JButton();
        lblQuota = new javax.swing.JLabel();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Tìm việc");

        lblKeyword.setText("Từ khóa");

        btnSearch.setBackground(new java.awt.Color(15, 118, 110));
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setText("Tìm");
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchActionPerformed(evt);
            }
        });

        tblJobs.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Việc", "Kỹ năng", "Hình thức", "TimeCoin", "Người đăng", "Hạn nộp", "Đơn chờ", "Trạng thái", "Đơn của tôi"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblJobs.setRowHeight(26);
        tblJobs.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrJobs.setViewportView(tblJobs);

        btnOpen.setBackground(new java.awt.Color(15, 118, 110));
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setText("Xem tin và ứng tuyển");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });

        lblQuota.setText("…");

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
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblKeyword)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtKeyword, 0, 180, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboSkill, javax.swing.GroupLayout.PREFERRED_SIZE, 190, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboMode, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboState, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnSearch))
                    .addComponent(scrJobs, 0, 600, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnOpen)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblQuota)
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
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKeyword)
                    .addComponent(txtKeyword, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboSkill, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboMode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboState, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSearch))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrJobs, 0, 440, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnOpen)
                    .addComponent(lblQuota)
                    .addComponent(btnPrev)
                    .addComponent(lblPage)
                    .addComponent(btnNext))
                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        page = 0;
        load();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        JsonNode job = Ui.need(tblJobs);
        if (job == null) return;
        new JobDetailForm(this, api, job.get("id").asText()).setVisible(true);
        load();
    }//GEN-LAST:event_btnOpenActionPerformed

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
    private javax.swing.JButton btnOpen;
    private javax.swing.JButton btnPrev;
    private javax.swing.JButton btnSearch;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboMode;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboSkill;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboState;
    private javax.swing.JLabel lblKeyword;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblQuota;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrJobs;
    private javax.swing.JTable tblJobs;
    private javax.swing.JTextField txtKeyword;
    // End of variables declaration//GEN-END:variables
}
