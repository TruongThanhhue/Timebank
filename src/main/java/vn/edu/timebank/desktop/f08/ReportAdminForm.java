package vn.edu.timebank.desktop.f08;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F08 · Quản trị viên xem hàng đợi tố cáo và tranh chấp. */
public class ReportAdminForm extends javax.swing.JPanel {
    private final Api api;
    private int page;

    public ReportAdminForm(Api api) {
        this.api = api;
        initComponents();
        Ui.options(cboKind, "", "Tất cả", "REPORT", "Tố cáo", "DISPUTE", "Tranh chấp");
        Ui.options(cboStatus, "", "Mọi trạng thái", "SUBMITTED", "Đã gửi", "UNDER_REVIEW", "Đang xem xét", "NEED_MORE_INFO", "Cần bổ sung", "RESOLVED", "Đã xử lý", "REJECTED", "Đã từ chối", "WITHDRAWN", "Đã rút");
    }

    private void load() {
        String query = Api.query("status", Ui.code(cboStatus), "kind", Ui.code(cboKind), "page", page);
        Ui.run(this, () -> api.get("/admin/disputes" + query), rows -> {
            Ui.fill(tblReports, rows, r -> new Object[]{Ui.vi(r.get("kind")), Ui.text(r.get("title")), Ui.text(r.get("target_name")), Ui.vi(r.get("category")), Ui.vi(r.get("status")),
                r.get("mine").asBoolean() ? "Bạn" : "", Ui.time(r.get("updated_at"))});
            lblPage.setText("Trang " + (page + 1));
            btnPrev.setEnabled(page > 0);
            btnNext.setEnabled(rows.size() > 20); // máy chủ gửi thêm dòng thứ 21 để báo còn trang sau
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblKind = new javax.swing.JLabel();
        cboKind = new javax.swing.JComboBox<>();
        lblStatus = new javax.swing.JLabel();
        cboStatus = new javax.swing.JComboBox<>();
        scrReports = new javax.swing.JScrollPane();
        tblReports = new javax.swing.JTable();
        btnOpen = new javax.swing.JButton();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Xử lý tố cáo và tranh chấp");

        lblKind.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblKind.setForeground(new java.awt.Color(23, 47, 60));
        lblKind.setText("Loại");

        cboKind.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboKind.setForeground(new java.awt.Color(23, 47, 60));
        cboKind.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboKindActionPerformed(evt);
            }
        });

        lblStatus.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblStatus.setForeground(new java.awt.Color(83, 104, 118));
        lblStatus.setText("Trạng thái");

        cboStatus.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboStatus.setForeground(new java.awt.Color(23, 47, 60));
        cboStatus.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboStatusActionPerformed(evt);
            }
        });

        tblReports.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Loại", "Đối tượng", "Bên bị tố cáo", "Lý do", "Trạng thái", "Bạn phụ trách", "Cập nhật"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblReports.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblReports.setForeground(new java.awt.Color(23, 47, 60));
        tblReports.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblReports.setRowHeight(36);
        tblReports.setShowVerticalLines(false);
        tblReports.setFillsViewportHeight(true);
        tblReports.setGridColor(new java.awt.Color(223, 232, 235));
        tblReports.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblReports.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrReports.setViewportView(tblReports);

        btnOpen.setBackground(new java.awt.Color(8, 126, 115));
        btnOpen.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/open-w.png"))); // NOI18N
        btnOpen.setText("Mở hồ sơ");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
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
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblKind)
                        .addGap(9, 9, 9)
                        .addComponent(cboKind, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(lblStatus)
                        .addGap(9, 9, 9)
                        .addComponent(cboStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(scrReports, 0, 600, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnOpen)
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
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKind)
                    .addComponent(cboKind, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblStatus)
                    .addComponent(cboStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(scrReports, 0, 440, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnOpen, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnPrev, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPage)
                    .addComponent(btnNext, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void cboKindActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboKindActionPerformed
        page = 0;
        if (Ui.code(cboStatus).isEmpty() && cboStatus.getItemCount() == 0) return; // đang dựng form
        load();
    }//GEN-LAST:event_cboKindActionPerformed

    private void cboStatusActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboStatusActionPerformed
        page = 0;
        load();
    }//GEN-LAST:event_cboStatusActionPerformed

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        JsonNode report = Ui.need(tblReports);
        if (report == null) return;
        new ReportDetailForm(this, api, report.get("id").asText(), true).setVisible(true);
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
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboKind;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboStatus;
    private javax.swing.JLabel lblKind;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblStatus;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrReports;
    private javax.swing.JTable tblReports;
    // End of variables declaration//GEN-END:variables
}
