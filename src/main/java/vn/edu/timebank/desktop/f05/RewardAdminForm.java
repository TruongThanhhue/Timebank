package vn.edu.timebank.desktop.f05;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F05 · Quản trị viên quản lý quà và phiếu quà. */
public class RewardAdminForm extends javax.swing.JPanel {
    private final Api api;

    public RewardAdminForm(Api api) {
        this.api = api;
        initComponents();
        load();
    }

    private void load() {
        String code = txtCode.getText().trim().replace("-", "");
        Ui.run(this, () -> new JsonNode[]{api.get("/admin/rewards"), api.get("/admin/redemptions" + Api.query("code", code))}, r -> {
            Ui.fill(tblRewards, r[0], i -> new Object[]{Ui.text(i.get("name")), i.get("cost").asLong(), i.get("stock").asInt(), i.get("perMember").asInt(), i.get("redeemed").asInt(),
                Ui.blank(i.get("expiresAt")) ? "Không hạn" : Ui.time(i.get("expiresAt")), i.get("active").asBoolean() ? "Đang mở" : "Đã ngừng"});
            Ui.fill(tblVouchers, r[1], v -> new Object[]{RewardForm.code(v), Ui.text(v.get("memberName")), Ui.text(v.get("name")), v.get("cost").asLong(), Ui.vi(v.get("status")), Ui.time(v.get("createdAt")), Ui.text(v.get("reason"))});
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        tabReward = new javax.swing.JTabbedPane();
        pnlGifts = new javax.swing.JPanel();
        scrRewards = new javax.swing.JScrollPane();
        tblRewards = new javax.swing.JTable();
        btnAdd = new javax.swing.JButton();
        btnStock = new javax.swing.JButton();
        btnActive = new javax.swing.JButton();
        pnlVouchers = new javax.swing.JPanel();
        lblCode = new javax.swing.JLabel();
        txtCode = new javax.swing.JTextField();
        btnFind = new javax.swing.JButton();
        scrVouchers = new javax.swing.JScrollPane();
        tblVouchers = new javax.swing.JTable();
        btnUse = new javax.swing.JButton();
        btnCancel = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Quản lý quà tặng");

        tabReward.setForeground(new java.awt.Color(23, 47, 60));
        tabReward.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N

        pnlGifts.setBackground(new java.awt.Color(255, 255, 255));

        tblRewards.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Quà", "TimeCoin", "Còn lại", "Mỗi người", "Đã đổi", "Hạn đổi", "Trạng thái"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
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

        btnAdd.setBackground(new java.awt.Color(8, 126, 115));
        btnAdd.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAdd.setForeground(new java.awt.Color(255, 255, 255));
        btnAdd.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/plus-w.png"))); // NOI18N
        btnAdd.setText("Thêm quà");
        btnAdd.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddActionPerformed(evt);
            }
        });

        btnStock.setBackground(new java.awt.Color(255, 255, 255));
        btnStock.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnStock.setForeground(new java.awt.Color(7, 111, 101));
        btnStock.setText("Nhập thêm hàng");
        btnStock.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnStockActionPerformed(evt);
            }
        });

        btnActive.setBackground(new java.awt.Color(255, 255, 255));
        btnActive.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnActive.setForeground(new java.awt.Color(7, 111, 101));
        btnActive.setText("Ngừng / mở đổi");
        btnActive.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnActiveActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlGiftsLayout = new javax.swing.GroupLayout(pnlGifts);
        pnlGifts.setLayout(pnlGiftsLayout);
        pnlGiftsLayout.setHorizontalGroup(
            pnlGiftsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlGiftsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlGiftsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrRewards, 0, 600, Short.MAX_VALUE)
                    .addGroup(pnlGiftsLayout.createSequentialGroup()
                        .addComponent(btnAdd)
                        .addGap(9, 9, 9)
                        .addComponent(btnStock)
                        .addGap(9, 9, 9)
                        .addComponent(btnActive)))
                .addGap(16, 16, 16))
        );
        pnlGiftsLayout.setVerticalGroup(
            pnlGiftsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlGiftsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrRewards, 0, 380, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlGiftsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnStock, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnActive, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );

        tabReward.addTab("Quà tặng", pnlGifts);

        pnlVouchers.setBackground(new java.awt.Color(255, 255, 255));

        lblCode.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblCode.setForeground(new java.awt.Color(23, 47, 60));
        lblCode.setText("Mã phiếu");

        txtCode.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtCode.setForeground(new java.awt.Color(23, 47, 60));

        btnFind.setBackground(new java.awt.Color(255, 255, 255));
        btnFind.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnFind.setForeground(new java.awt.Color(7, 111, 101));
        btnFind.setText("Tìm");
        btnFind.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFindActionPerformed(evt);
            }
        });

        tblVouchers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Mã phiếu", "Thành viên", "Quà", "TimeCoin", "Trạng thái", "Đổi lúc", "Lý do hủy"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false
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

        btnUse.setBackground(new java.awt.Color(8, 126, 115));
        btnUse.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnUse.setForeground(new java.awt.Color(255, 255, 255));
        btnUse.setText("Đã giao quà");
        btnUse.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUseActionPerformed(evt);
            }
        });

        btnCancel.setBackground(new java.awt.Color(255, 255, 255));
        btnCancel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCancel.setForeground(new java.awt.Color(7, 111, 101));
        btnCancel.setText("Hủy phiếu, trả TimeCoin");
        btnCancel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlVouchersLayout = new javax.swing.GroupLayout(pnlVouchers);
        pnlVouchers.setLayout(pnlVouchersLayout);
        pnlVouchersLayout.setHorizontalGroup(
            pnlVouchersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlVouchersLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlVouchersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlVouchersLayout.createSequentialGroup()
                        .addComponent(lblCode)
                        .addGap(9, 9, 9)
                        .addComponent(txtCode, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(btnFind))
                    .addComponent(scrVouchers, 0, 600, Short.MAX_VALUE)
                    .addGroup(pnlVouchersLayout.createSequentialGroup()
                        .addComponent(btnUse)
                        .addGap(9, 9, 9)
                        .addComponent(btnCancel)))
                .addGap(16, 16, 16))
        );
        pnlVouchersLayout.setVerticalGroup(
            pnlVouchersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlVouchersLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlVouchersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCode)
                    .addComponent(txtCode, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnFind, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(scrVouchers, 0, 340, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlVouchersLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnUse, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );

        tabReward.addTab("Phiếu quà", pnlVouchers);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(tabReward, 0, 800, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(tabReward, 0, 420, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnAddActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddActionPerformed
        new RewardEditForm(this, api).setVisible(true);
        load();
    }//GEN-LAST:event_btnAddActionPerformed

    private void btnStockActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnStockActionPerformed
        JsonNode gift = Ui.need(tblRewards);
        String add = gift == null ? null : Ui.input(this, "Nhập thêm bao nhiêu phần " + Ui.text(gift.get("name")) + "?");
        if (add == null) return;
        if (!add.trim().matches("\\d{1,6}")) { Ui.info(this, "Hãy nhập một số nguyên dương."); return; }
        Ui.act(this, () -> api.post("/admin/rewards/" + gift.get("id").asText() + "/stock", Api.body("add", Integer.parseInt(add.trim()))), this::load);
    }//GEN-LAST:event_btnStockActionPerformed

    private void btnActiveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnActiveActionPerformed
        JsonNode gift = Ui.need(tblRewards);
        if (gift != null) Ui.act(this, () -> api.put("/admin/rewards/" + gift.get("id").asText() + "/active", Api.body("active", !gift.get("active").asBoolean())), this::load);
    }//GEN-LAST:event_btnActiveActionPerformed

    private void btnFindActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFindActionPerformed
        load();
    }//GEN-LAST:event_btnFindActionPerformed

    private void btnUseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUseActionPerformed
        JsonNode voucher = Ui.need(tblVouchers);
        if (voucher != null) Ui.act(this, () -> api.post("/admin/redemptions/" + voucher.get("id").asText() + "/use", null), this::load);
    }//GEN-LAST:event_btnUseActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        JsonNode voucher = Ui.need(tblVouchers);
        String reason = voucher == null ? null : Ui.input(this, "Lý do hủy phiếu (từ 10 ký tự):");
        if (reason != null) Ui.act(this, () -> api.post("/admin/redemptions/" + voucher.get("id").asText() + "/cancel", Api.body("reason", reason)), this::load);
    }//GEN-LAST:event_btnCancelActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnActive;
    private javax.swing.JButton btnAdd;
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnFind;
    private javax.swing.JButton btnStock;
    private javax.swing.JButton btnUse;
    private javax.swing.JLabel lblCode;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlGifts;
    private javax.swing.JPanel pnlVouchers;
    private javax.swing.JScrollPane scrRewards;
    private javax.swing.JScrollPane scrVouchers;
    private javax.swing.JTabbedPane tabReward;
    private javax.swing.JTable tblRewards;
    private javax.swing.JTable tblVouchers;
    private javax.swing.JTextField txtCode;
    // End of variables declaration//GEN-END:variables
}
