package vn.edu.timebank.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.f12.JobDetailForm;

/** Trang chủ: số liệu của tôi, việc gợi ý và thông báo mới. */
public class HomeForm extends javax.swing.JPanel {
    private final Api api;

    public HomeForm(Api api) {
        this.api = api;
        initComponents();
        lblTitle.setText("Xin chào, " + api.name());
        load();
    }

    private void load() {
        Ui.run(this, () -> new JsonNode[]{api.get("/me/wallet"), api.get("/me/summary"), api.get("/members/" + api.memberId() + "/reputation"),
            api.get("/matching/jobs"), api.get("/me/notifications?size=10")}, r -> {
            lblBalance.setText(r[0].get("balance").asText());
            lblHeld.setText(r[1].get("held").asText());
            lblEarned.setText(r[1].get("earned").asText());
            lblHours.setText(r[1].get("hours").asText());
            lblStars.setText(r[2].isEmpty() ? "Chưa có" : r[2].get(0).get("stars").asText() + " ★");
            Ui.fill(tblJobs, r[3], j -> new Object[]{j.get("score").asInt(), Ui.text(j.get("title")), Ui.text(j.get("skill")), j.get("price").asLong(), Ui.text(j.get("employerName"))});
            Ui.fill(tblNews, r[4], n -> new Object[]{Ui.text(n.get("body")), Ui.time(n.get("at"))});
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        pnlBalance = new javax.swing.JPanel();
        lblBalance = new javax.swing.JLabel();
        pnlHeld = new javax.swing.JPanel();
        lblHeld = new javax.swing.JLabel();
        pnlEarned = new javax.swing.JPanel();
        lblEarned = new javax.swing.JLabel();
        pnlHours = new javax.swing.JPanel();
        lblHours = new javax.swing.JLabel();
        pnlStars = new javax.swing.JPanel();
        lblStars = new javax.swing.JLabel();
        lblJobs = new javax.swing.JLabel();
        scrJobs = new javax.swing.JScrollPane();
        tblJobs = new javax.swing.JTable();
        btnOpen = new javax.swing.JButton();
        btnReload = new javax.swing.JButton();
        lblNews = new javax.swing.JLabel();
        scrNews = new javax.swing.JScrollPane();
        tblNews = new javax.swing.JTable();

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Xin chào");

        pnlBalance.setBorder(javax.swing.BorderFactory.createTitledBorder("Số dư"));

        lblBalance.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblBalance.setForeground(new java.awt.Color(15, 118, 110));
        lblBalance.setText("…");

        javax.swing.GroupLayout pnlBalanceLayout = new javax.swing.GroupLayout(pnlBalance);
        pnlBalance.setLayout(pnlBalanceLayout);
        pnlBalanceLayout.setHorizontalGroup(
            pnlBalanceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBalanceLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblBalance, 0, 120, Short.MAX_VALUE)
                .addContainerGap())
        );
        pnlBalanceLayout.setVerticalGroup(
            pnlBalanceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBalanceLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblBalance)
                .addContainerGap())
        );

        pnlHeld.setBorder(javax.swing.BorderFactory.createTitledBorder("Đang ký quỹ"));

        lblHeld.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblHeld.setForeground(new java.awt.Color(15, 118, 110));
        lblHeld.setText("…");

        javax.swing.GroupLayout pnlHeldLayout = new javax.swing.GroupLayout(pnlHeld);
        pnlHeld.setLayout(pnlHeldLayout);
        pnlHeldLayout.setHorizontalGroup(
            pnlHeldLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeldLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblHeld, 0, 120, Short.MAX_VALUE)
                .addContainerGap())
        );
        pnlHeldLayout.setVerticalGroup(
            pnlHeldLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeldLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblHeld)
                .addContainerGap())
        );

        pnlEarned.setBorder(javax.swing.BorderFactory.createTitledBorder("Đã kiếm được"));

        lblEarned.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblEarned.setForeground(new java.awt.Color(15, 118, 110));
        lblEarned.setText("…");

        javax.swing.GroupLayout pnlEarnedLayout = new javax.swing.GroupLayout(pnlEarned);
        pnlEarned.setLayout(pnlEarnedLayout);
        pnlEarnedLayout.setHorizontalGroup(
            pnlEarnedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlEarnedLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblEarned, 0, 120, Short.MAX_VALUE)
                .addContainerGap())
        );
        pnlEarnedLayout.setVerticalGroup(
            pnlEarnedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlEarnedLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblEarned)
                .addContainerGap())
        );

        pnlHours.setBorder(javax.swing.BorderFactory.createTitledBorder("Số giờ đã trao đổi"));

        lblHours.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblHours.setForeground(new java.awt.Color(15, 118, 110));
        lblHours.setText("…");

        javax.swing.GroupLayout pnlHoursLayout = new javax.swing.GroupLayout(pnlHours);
        pnlHours.setLayout(pnlHoursLayout);
        pnlHoursLayout.setHorizontalGroup(
            pnlHoursLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHoursLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblHours, 0, 120, Short.MAX_VALUE)
                .addContainerGap())
        );
        pnlHoursLayout.setVerticalGroup(
            pnlHoursLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHoursLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblHours)
                .addContainerGap())
        );

        pnlStars.setBorder(javax.swing.BorderFactory.createTitledBorder("Điểm uy tín"));

        lblStars.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblStars.setForeground(new java.awt.Color(15, 118, 110));
        lblStars.setText("…");

        javax.swing.GroupLayout pnlStarsLayout = new javax.swing.GroupLayout(pnlStars);
        pnlStars.setLayout(pnlStarsLayout);
        pnlStarsLayout.setHorizontalGroup(
            pnlStarsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlStarsLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblStars, 0, 120, Short.MAX_VALUE)
                .addContainerGap())
        );
        pnlStarsLayout.setVerticalGroup(
            pnlStarsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlStarsLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblStars)
                .addContainerGap())
        );

        lblJobs.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblJobs.setText("Việc hợp với bạn");

        tblJobs.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Điểm hợp", "Việc", "Kỹ năng", "TimeCoin", "Người đăng"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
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
        btnOpen.setText("Xem tin");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });

        btnReload.setText("Tải lại");
        btnReload.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReloadActionPerformed(evt);
            }
        });

        lblNews.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblNews.setText("Thông báo mới");

        tblNews.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Nội dung", "Lúc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblNews.setRowHeight(26);
        tblNews.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrNews.setViewportView(tblNews);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(pnlBalance, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pnlHeld, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pnlEarned, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pnlHours, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pnlStars, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addComponent(lblJobs)
                    .addComponent(scrJobs, 0, 600, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnOpen)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnReload))
                    .addComponent(lblNews)
                    .addComponent(scrNews, 0, 600, Short.MAX_VALUE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(pnlBalance, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlHeld, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlEarned, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlHours, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlStars, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblJobs)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrJobs, 0, 220, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnOpen)
                    .addComponent(btnReload))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblNews)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrNews, 0, 160, Short.MAX_VALUE)
                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        JsonNode job = Ui.need(tblJobs);
        if (job != null) new JobDetailForm(this, api, job.get("id").asText()).setVisible(true);
    }//GEN-LAST:event_btnOpenActionPerformed

    private void btnReloadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReloadActionPerformed
        load();
    }//GEN-LAST:event_btnReloadActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnOpen;
    private javax.swing.JButton btnReload;
    private javax.swing.JLabel lblBalance;
    private javax.swing.JLabel lblEarned;
    private javax.swing.JLabel lblHeld;
    private javax.swing.JLabel lblHours;
    private javax.swing.JLabel lblJobs;
    private javax.swing.JLabel lblNews;
    private javax.swing.JLabel lblStars;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBalance;
    private javax.swing.JPanel pnlEarned;
    private javax.swing.JPanel pnlHeld;
    private javax.swing.JPanel pnlHours;
    private javax.swing.JPanel pnlStars;
    private javax.swing.JScrollPane scrJobs;
    private javax.swing.JScrollPane scrNews;
    private javax.swing.JTable tblJobs;
    private javax.swing.JTable tblNews;
    // End of variables declaration//GEN-END:variables
}
