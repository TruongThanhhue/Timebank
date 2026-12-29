package vn.edu.timebank.desktop.f05;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F05 · Đổi TimeCoin lấy quà và xem phiếu quà. */
public class RewardForm extends javax.swing.JPanel {
    private final Api api;

    public RewardForm(Api api) {
        this.api = api;
        initComponents();
        load();
    }

    private void load() {
        Ui.run(this, () -> new JsonNode[]{api.get("/rewards"), api.get("/rewards/mine")}, r -> {
            lblCoins.setText("Bạn đổi được " + r[0].get("coins").asText() + " TimeCoin");
            Ui.fill(tblRewards, r[0].get("items"), i -> new Object[]{Ui.text(i.get("name")), Ui.text(i.get("description")), i.get("cost").asLong(), i.get("stock").asInt(),
                i.get("mine").asInt() + "/" + i.get("perMember").asInt(), Ui.blank(i.get("expiresAt")) ? "Không hạn" : Ui.time(i.get("expiresAt"))});
            Ui.fill(tblVouchers, r[1], v -> new Object[]{code(v), Ui.text(v.get("name")), v.get("cost").asLong(), Ui.vi(v.get("status")), Ui.time(v.get("createdAt")), Ui.text(v.get("reason"))});
        });
    }
    /** ABCDE12345 hiện thành ABCDE-12345 cho dễ đọc. */
    static String code(JsonNode voucher) { return voucher.get("code").asText().replaceFirst("(.{5})", "$1-"); }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblCoins = new javax.swing.JLabel();
        scrRewards = new javax.swing.JScrollPane();
        tblRewards = new javax.swing.JTable();
        btnRedeem = new javax.swing.JButton();
        lblMine = new javax.swing.JLabel();
        scrVouchers = new javax.swing.JScrollPane();
        tblVouchers = new javax.swing.JTable();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Ưu đãi");

        lblCoins.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblCoins.setForeground(new java.awt.Color(23, 47, 60));
        lblCoins.setText("…");

        tblRewards.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Quà", "Mô tả", "TimeCoin", "Còn lại", "Bạn đã đổi", "Hạn đổi"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblRewards.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblRewards.setForeground(new java.awt.Color(23, 47, 60));
        tblRewards.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblRewards.setRowHeight(36);
        tblRewards.setShowVerticalLines(false);
        tblRewards.setFillsViewportHeight(true);
        tblRewards.setGridColor(new java.awt.Color(223, 232, 235));
        tblRewards.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblRewards.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrRewards.setViewportView(tblRewards);

        btnRedeem.setBackground(new java.awt.Color(8, 126, 115));
        btnRedeem.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnRedeem.setForeground(new java.awt.Color(255, 255, 255));
        btnRedeem.setText("Đổi quà");
        btnRedeem.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRedeemActionPerformed(evt);
            }
        });

        lblMine.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblMine.setForeground(new java.awt.Color(23, 47, 60));
        lblMine.setText("Phiếu quà của tôi");

        tblVouchers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Mã phiếu", "Quà", "TimeCoin", "Trạng thái", "Đổi lúc", "Lý do hủy"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblVouchers.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblVouchers.setForeground(new java.awt.Color(23, 47, 60));
        tblVouchers.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblVouchers.setRowHeight(36);
        tblVouchers.setShowVerticalLines(false);
        tblVouchers.setFillsViewportHeight(true);
        tblVouchers.setGridColor(new java.awt.Color(223, 232, 235));
        tblVouchers.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblVouchers.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrVouchers.setViewportView(tblVouchers);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblCoins)
                    .addComponent(scrRewards, 0, 600, Short.MAX_VALUE)
                    .addComponent(btnRedeem)
                    .addComponent(lblMine)
                    .addComponent(scrVouchers, 0, 600, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(lblCoins)
                .addGap(10, 10, 10)
                .addComponent(scrRewards, 0, 260, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addComponent(btnRedeem, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addComponent(lblMine)
                .addGap(10, 10, 10)
                .addComponent(scrVouchers, 0, 180, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnRedeemActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRedeemActionPerformed
        JsonNode gift = Ui.need(tblRewards);
        if (gift == null || !Ui.ask(this, "Đổi " + Ui.text(gift.get("name")) + " với giá " + gift.get("cost").asText() + " TimeCoin?")) return;
        Ui.act(this, () -> api.post("/rewards/" + gift.get("id").asText() + "/redeem", null), () -> {
            Ui.info(this, "Đã đổi quà. Đưa mã phiếu cho quản trị viên khi nhận.");
            load();
        });
    }//GEN-LAST:event_btnRedeemActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnRedeem;
    private javax.swing.JLabel lblCoins;
    private javax.swing.JLabel lblMine;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrRewards;
    private javax.swing.JScrollPane scrVouchers;
    private javax.swing.JTable tblRewards;
    private javax.swing.JTable tblVouchers;
    // End of variables declaration//GEN-END:variables
}
