package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.*;
import static vn.edu.timebank.desktop.Style.*;

/** F12 · Tìm việc làm và ứng tuyển. */
public class JobForm extends javax.swing.JPanel {
    private final Api api;
    private int page;
    public JobForm(Api api) {
        this.api = api;
        initComponents();
        Ui.options(sort,"recent","Mới nhất","deadline","Sắp hết hạn");
        txtKeyword.putClientProperty("JTextField.placeholderText","Tìm theo công việc, mô tả hoặc kỹ năng…");
        openOnDoubleClick(tblJobs,btnOpen);
        status.setVisible(false);
        btnOpen.setEnabled(false);
        Ui.onSelect(tblJobs,item->btnOpen.setEnabled(true));
        Ui.options(cboMode, "", "Mọi hình thức", "ONLINE", "Trực tuyến", "OFFLINE", "Trực tiếp");
        Ui.options(cboState, "OPEN", "Đang nhận đơn", "ALL", "Mọi trạng thái", "CLOSED", "Đã đóng", "EXPIRED", "Hết hạn");
        cboSkill.addItem(new Ui.Item("", "Mọi kỹ năng"));
        txtKeyword.addActionListener(e -> btnSearch.doClick());
        cboSkill.setPrototypeDisplayValue(new Ui.Item("","Tất cả kỹ năng"));
        tblJobs.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        Ui.run(this, () -> api.get("/skills"), skills -> {
            for (JsonNode s : skills) cboSkill.addItem(new Ui.Item(s.get("code").asText(), s.get("name").asText()));
        });
        load();
    }

    private void load() {
        String query = Api.query("keyword", txtKeyword.getText().trim(), "skillCode", Ui.code(cboSkill), "mode", Ui.code(cboMode), "state", Ui.code(cboState), "sort",Ui.code(sort), "page", page, "size", 20);
        Ui.run(this, () -> new JsonNode[]{api.get("/jobs" + query), api.get("/me/job-quota")}, all -> {
            JsonNode r = all[0], quota = all[1];
            Ui.fill(tblJobs, r.get("items"), j -> new Object[]{Ui.text(j.at("/terms/title")), Ui.text(j.get("skillName")), Ui.vi(j.at("/terms/workMode")), j.at("/terms/price").asLong(), Ui.text(j.get("ownerName")),
                Ui.time(j.at("/terms/deadline")), j.get("pending").asInt() + "/" + j.at("/terms/maxApplicants").asInt(), Ui.vi(j.get("state")), Ui.vi(j.get("myStatus"))});
            lblQuota.setText("Còn " + (quota.get("dailyLimit").asInt() - quota.get("used").asInt()) + "/" + quota.get("dailyLimit").asText() + " lượt ứng tuyển hôm nay");
            btnOpen.setEnabled(tblJobs.getSelectedRow()>=0);
            int widths=java.util.Collections.list(tblJobs.getColumnModel().getColumns()).stream()
                    .mapToInt(javax.swing.table.TableColumn::getPreferredWidth).sum();
            tblJobs.setAutoResizeMode(widths>scrJobs.getViewport().getWidth()?JTable.AUTO_RESIZE_OFF:JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);
            status.setText("Chưa có tin phù hợp. Hãy thử thay đổi bộ lọc.");
            status.setVisible(tblJobs.getRowCount()==0);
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
        lblQuota = new javax.swing.JLabel();
        lblKeyword = new javax.swing.JLabel();
        txtKeyword = new javax.swing.JTextField();
        btnSearch = new javax.swing.JButton();
        cboSkill = new javax.swing.JComboBox<>();
        cboMode = new javax.swing.JComboBox<>();
        cboState = new javax.swing.JComboBox<>();
        sort = new javax.swing.JComboBox<>();
        scrJobs = new javax.swing.JScrollPane();
        tblJobs = new javax.swing.JTable();
        status = new javax.swing.JLabel();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();
        btnOpen = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Tìm việc");

        lblQuota.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblQuota.setForeground(new java.awt.Color(83, 104, 118));
        lblQuota.setText("…");

        lblKeyword.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblKeyword.setForeground(new java.awt.Color(23, 47, 60));
        lblKeyword.setText("Từ khóa");

        txtKeyword.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtKeyword.setForeground(new java.awt.Color(23, 47, 60));

        btnSearch.setBackground(new java.awt.Color(8, 126, 115));
        btnSearch.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/search-w.png"))); // NOI18N
        btnSearch.setText("Tìm kiếm");
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchActionPerformed(evt);
            }
        });

        cboSkill.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboSkill.setForeground(new java.awt.Color(23, 47, 60));

        cboMode.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboMode.setForeground(new java.awt.Color(23, 47, 60));

        cboState.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboState.setForeground(new java.awt.Color(23, 47, 60));

        sort.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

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

        status.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        status.setForeground(new java.awt.Color(83, 104, 118));
        status.setText("Chưa có tin phù hợp. Hãy thử thay đổi bộ lọc.");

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

        btnOpen.setBackground(new java.awt.Color(8, 126, 115));
        btnOpen.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/open-w.png"))); // NOI18N
        btnOpen.setText("Xem tin và ứng tuyển");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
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
                        .addComponent(lblQuota))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblKeyword)
                        .addGap(9, 9, 9)
                        .addComponent(txtKeyword, 0, 600, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnSearch))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(cboSkill, 0, 200, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(cboMode, 0, 200, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(cboState, 0, 200, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(sort, 0, 200, Short.MAX_VALUE))
                    .addComponent(scrJobs, 0, 830, Short.MAX_VALUE)
                    .addComponent(status, 0, 620, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnPrev)
                        .addGap(9, 9, 9)
                        .addComponent(lblPage)
                        .addGap(9, 9, 9)
                        .addComponent(btnNext)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnOpen)))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblTitle)
                    .addComponent(lblQuota))
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblKeyword)
                    .addComponent(txtKeyword, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(cboSkill, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboMode, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboState, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(sort, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(scrJobs, 84, 272, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addComponent(status)
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnPrev, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPage)
                    .addComponent(btnNext, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnOpen, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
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
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> sort;
    private javax.swing.JLabel status;
    private javax.swing.JTable tblJobs;
    private javax.swing.JTextField txtKeyword;
    // End of variables declaration//GEN-END:variables
}
