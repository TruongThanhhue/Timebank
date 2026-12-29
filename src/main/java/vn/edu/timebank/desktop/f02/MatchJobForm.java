package vn.edu.timebank.desktop.f02;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f12.JobDetailForm;

/** F02 · Tìm kiếm và ghép cặp: việc hợp với tôi, xếp theo điểm. */
public class MatchJobForm extends javax.swing.JPanel {
    private final Api api;

    public MatchJobForm(Api api) {
        this.api = api;
        initComponents();
        Ui.run(this, () -> api.get("/matching/open-to-work"), r -> chkOpen.setSelected(r.get("open").asBoolean()));
        load();
    }

    private void load() {
        String keyword = txtKeyword.getText().trim();
        Ui.run(this, () -> api.get("/matching/jobs" + Api.query("keyword", keyword)), rows -> Ui.fill(tblJobs, rows, j -> new Object[]{
            j.get("score").asInt() + (j.get("invited").asBoolean() ? " · được mời" : ""), Ui.text(j.get("title")), Ui.text(j.get("skill")), Ui.vi(j.get("workMode")),
            j.get("price").asLong(), Ui.text(j.get("employerName")), Ui.time(j.get("deadline")), why(j)}));
    }

    /** Vì sao được gợi ý, để người dùng tự kiểm tra điểm. */
    static String why(JsonNode m) {
        int verified = m.get("verifiedLevel").asInt(), self = m.get("selfLevel").asInt();
        return (verified > 0 ? "Chứng thực cấp " + verified : self > 0 ? "Tự khai " + self + "/5" : "Chưa khai kỹ năng")
                + (m.get("bothFree").asBoolean() ? ", có giờ rảnh chung" : "") + (m.get("ratings").asInt() > 0 ? ", " + m.get("stars").asText() + " sao" : "")
                + (m.get("preferred").asBoolean() ? ", đúng kỹ năng ưu tiên" : "") + (m.get("modeOk").asBoolean() ? "" : ", khác hình thức ưu tiên");
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblKeyword = new javax.swing.JLabel();
        txtKeyword = new javax.swing.JTextField();
        btnSearch = new javax.swing.JButton();
        chkOpen = new javax.swing.JCheckBox();
        scrJobs = new javax.swing.JScrollPane();
        tblJobs = new javax.swing.JTable();
        btnOpen = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Việc hợp với tôi");

        lblKeyword.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblKeyword.setForeground(new java.awt.Color(23, 47, 60));
        lblKeyword.setText("Từ khóa");

        txtKeyword.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtKeyword.setForeground(new java.awt.Color(23, 47, 60));
        txtKeyword.setToolTipText("Ví dụ: gia su java");

        btnSearch.setBackground(new java.awt.Color(8, 126, 115));
        btnSearch.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSearch.setForeground(new java.awt.Color(255, 255, 255));
        btnSearch.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/search-w.png"))); // NOI18N
        btnSearch.setText("Tìm");
        btnSearch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSearchActionPerformed(evt);
            }
        });

        chkOpen.setBackground(new java.awt.Color(255, 255, 255));
        chkOpen.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkOpen.setForeground(new java.awt.Color(23, 47, 60));
        chkOpen.setText("Cho chủ tin thấy tôi trong gợi ý người làm");
        chkOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                chkOpenActionPerformed(evt);
            }
        });

        tblJobs.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Điểm hợp", "Việc", "Kỹ năng", "Hình thức", "TimeCoin", "Người đăng", "Hạn nộp", "Lý do gợi ý"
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
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblKeyword)
                        .addGap(9, 9, 9)
                        .addComponent(txtKeyword, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(btnSearch)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(chkOpen))
                    .addComponent(scrJobs, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnOpen))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblKeyword)
                    .addComponent(txtKeyword, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSearch, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(chkOpen))
                .addGap(10, 10, 10)
                .addComponent(scrJobs, 0, 440, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addComponent(btnOpen, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnSearchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSearchActionPerformed
        load();
    }//GEN-LAST:event_btnSearchActionPerformed

    private void chkOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_chkOpenActionPerformed
        boolean open = chkOpen.isSelected();
        Ui.act(this, () -> api.put("/matching/open-to-work", Api.body("open", open)), () -> {});
    }//GEN-LAST:event_chkOpenActionPerformed

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        JsonNode job = Ui.need(tblJobs);
        if (job == null) return;
        new JobDetailForm(this, api, job.get("id").asText()).setVisible(true);
        load();
    }//GEN-LAST:event_btnOpenActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnOpen;
    private javax.swing.JButton btnSearch;
    private javax.swing.JCheckBox chkOpen;
    private javax.swing.JLabel lblKeyword;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrJobs;
    private javax.swing.JTable tblJobs;
    private javax.swing.JTextField txtKeyword;
    // End of variables declaration//GEN-END:variables
}
