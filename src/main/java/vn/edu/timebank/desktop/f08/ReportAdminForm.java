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

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Xử lý tố cáo và tranh chấp");

        lblKind.setText("Loại");

        cboKind.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboKindActionPerformed(evt);
            }
        });

        lblStatus.setText("Trạng thái");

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
        tblReports.setRowHeight(26);
        tblReports.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrReports.setViewportView(tblReports);

        btnOpen.setBackground(new java.awt.Color(15, 118, 110));
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setText("Mở hồ sơ");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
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
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblKind)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboKind, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblStatus)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboStatus, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(scrReports, 0, 600, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnOpen)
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
                    .addComponent(lblKind)
                    .addComponent(cboKind, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblStatus)
                    .addComponent(cboStatus, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrReports, 0, 440, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnOpen)
                    .addComponent(btnPrev)
                    .addComponent(lblPage)
                    .addComponent(btnNext))
                .addContainerGap())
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
