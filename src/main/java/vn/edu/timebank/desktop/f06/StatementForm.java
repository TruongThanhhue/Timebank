package vn.edu.timebank.desktop.f06;

import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F06 · Ví và sao kê: số dư, giao dịch theo kỳ, tải CSV. */
public class StatementForm extends javax.swing.JPanel {
    private final Api api;
    private com.fasterxml.jackson.databind.node.ArrayNode entries;
    private String next, snapshot;

    public StatementForm(Api api) {
        this.api = api;
        initComponents();
        Ui.options(cboReason, "", "Tất cả", "WELCOME", "Quà chào mừng", "HOLD", "Ký quỹ", "PAYOUT", "Giải ngân", "REFUND", "Hoàn tiền",
                "PENALTY", "Phạt hủy kèo", "FINE", "Phạt vi phạm", "REDEEM", "Đổi quà");
        Ui.dateTime(spnFrom, Instant.now().minus(30, ChronoUnit.DAYS));
        Ui.dateTime(spnTo, Instant.now().plus(1, ChronoUnit.DAYS));
        load();
    }

    private String filter() {
        boolean range = chkRange.isSelected();
        return Api.query("from", range ? Ui.instant(spnFrom) : null, "to", range ? Ui.instant(spnTo) : null, "reason", Ui.code(cboReason).isEmpty() ? null : Ui.code(cboReason),
                "snapshotId", snapshot, "beforeId", next);
    }
    private void load() {
        next = snapshot = null;
        entries = null;
        more();
    }
    /** Tải 50 giao dịch tiếp theo. snapshot giữ nguyên danh sách dù vừa có giao dịch mới. */
    private void more() {
        String filter = filter();
        Ui.run(this, () -> new JsonNode[]{api.get("/me/wallet"), api.get("/me/statement" + filter)}, r -> {
            lblBalance.setText(r[0].get("balance").asText());
            lblCredit.setText(r[0].get("creditLimit").asText());
            var page = (com.fasterxml.jackson.databind.node.ArrayNode) r[1].get("entries");
            if (entries == null) {
                entries = page;
                lblOpening.setText(r[1].get("openingBalance").asText());
                lblClosing.setText(r[1].get("closingBalance").asText());
            } else entries.addAll(page);
            next = Ui.blank(r[1].get("nextBeforeId")) ? null : r[1].get("nextBeforeId").asText();
            snapshot = Ui.blank(r[1].get("snapshotId")) ? null : r[1].get("snapshotId").asText();
            btnMore.setEnabled(next != null);
            Ui.fill(tblEntries, entries, e -> new Object[]{Ui.time(e.get("postedAt")), Ui.vi(e.get("reason")), (e.get("delta").asLong() > 0 ? "+" : "") + e.get("delta").asLong(), e.get("balanceAfter").asLong(), Ui.text(e.get("contractId"))});
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        btnCsv = new javax.swing.JButton();
        pnlBalance = new javax.swing.JPanel();
        lblBalanceTitle = new javax.swing.JLabel();
        lblBalance = new javax.swing.JLabel();
        pnlCredit = new javax.swing.JPanel();
        lblCreditTitle = new javax.swing.JLabel();
        lblCredit = new javax.swing.JLabel();
        pnlOpening = new javax.swing.JPanel();
        lblOpeningTitle = new javax.swing.JLabel();
        lblOpening = new javax.swing.JLabel();
        pnlClosing = new javax.swing.JPanel();
        lblClosingTitle = new javax.swing.JLabel();
        lblClosing = new javax.swing.JLabel();
        chkRange = new javax.swing.JCheckBox();
        spnFrom = new javax.swing.JSpinner();
        lblTo = new javax.swing.JLabel();
        spnTo = new javax.swing.JSpinner();
        lblReason = new javax.swing.JLabel();
        cboReason = new javax.swing.JComboBox<>();
        btnLoad = new javax.swing.JButton();
        scrEntries = new javax.swing.JScrollPane();
        tblEntries = new javax.swing.JTable();
        btnMore = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Ví & sao kê");

        btnCsv.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCsv.setForeground(new java.awt.Color(7, 111, 101));
        btnCsv.setText("Tải CSV");
        btnCsv.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCsvActionPerformed(evt);
            }
        });

        pnlBalance.setBackground(new java.awt.Color(243, 247, 248));

        lblBalanceTitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblBalanceTitle.setForeground(new java.awt.Color(83, 104, 118));
        lblBalanceTitle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/coin-t.png"))); // NOI18N
        lblBalanceTitle.setText("Số dư");

        lblBalance.setFont(new java.awt.Font("Segoe UI", 1, 19)); // NOI18N
        lblBalance.setForeground(new java.awt.Color(7, 111, 101));
        lblBalance.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblBalance.setText("0");

        javax.swing.GroupLayout pnlBalanceLayout = new javax.swing.GroupLayout(pnlBalance);
        pnlBalance.setLayout(pnlBalanceLayout);
        pnlBalanceLayout.setHorizontalGroup(
            pnlBalanceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBalanceLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(pnlBalanceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblBalanceTitle, 0, 155, Short.MAX_VALUE)
                    .addComponent(lblBalance, 0, 155, Short.MAX_VALUE))
                .addGap(12, 12, 12))
        );
        pnlBalanceLayout.setVerticalGroup(
            pnlBalanceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBalanceLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblBalanceTitle)
                .addGap(6, 6, 6)
                .addComponent(lblBalance)
                .addGap(12, 12, 12))
        );

        pnlCredit.setBackground(new java.awt.Color(243, 247, 248));

        lblCreditTitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblCreditTitle.setForeground(new java.awt.Color(83, 104, 118));
        lblCreditTitle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/shield-t.png"))); // NOI18N
        lblCreditTitle.setText("Được âm tối đa");

        lblCredit.setFont(new java.awt.Font("Segoe UI", 1, 19)); // NOI18N
        lblCredit.setForeground(new java.awt.Color(7, 111, 101));
        lblCredit.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblCredit.setText("0");

        javax.swing.GroupLayout pnlCreditLayout = new javax.swing.GroupLayout(pnlCredit);
        pnlCredit.setLayout(pnlCreditLayout);
        pnlCreditLayout.setHorizontalGroup(
            pnlCreditLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCreditLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(pnlCreditLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblCreditTitle, 0, 155, Short.MAX_VALUE)
                    .addComponent(lblCredit, 0, 155, Short.MAX_VALUE))
                .addGap(12, 12, 12))
        );
        pnlCreditLayout.setVerticalGroup(
            pnlCreditLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCreditLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblCreditTitle)
                .addGap(6, 6, 6)
                .addComponent(lblCredit)
                .addGap(12, 12, 12))
        );

        pnlOpening.setBackground(new java.awt.Color(243, 247, 248));

        lblOpeningTitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblOpeningTitle.setForeground(new java.awt.Color(83, 104, 118));
        lblOpeningTitle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/time-t.png"))); // NOI18N
        lblOpeningTitle.setText("Đầu kỳ");

        lblOpening.setFont(new java.awt.Font("Segoe UI", 1, 19)); // NOI18N
        lblOpening.setForeground(new java.awt.Color(7, 111, 101));
        lblOpening.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblOpening.setText("0");

        javax.swing.GroupLayout pnlOpeningLayout = new javax.swing.GroupLayout(pnlOpening);
        pnlOpening.setLayout(pnlOpeningLayout);
        pnlOpeningLayout.setHorizontalGroup(
            pnlOpeningLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlOpeningLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(pnlOpeningLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblOpeningTitle, 0, 155, Short.MAX_VALUE)
                    .addComponent(lblOpening, 0, 155, Short.MAX_VALUE))
                .addGap(12, 12, 12))
        );
        pnlOpeningLayout.setVerticalGroup(
            pnlOpeningLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlOpeningLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblOpeningTitle)
                .addGap(6, 6, 6)
                .addComponent(lblOpening)
                .addGap(12, 12, 12))
        );

        pnlClosing.setBackground(new java.awt.Color(243, 247, 248));

        lblClosingTitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblClosingTitle.setForeground(new java.awt.Color(83, 104, 118));
        lblClosingTitle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/wallet-t.png"))); // NOI18N
        lblClosingTitle.setText("Cuối kỳ");

        lblClosing.setFont(new java.awt.Font("Segoe UI", 1, 19)); // NOI18N
        lblClosing.setForeground(new java.awt.Color(7, 111, 101));
        lblClosing.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblClosing.setText("0");

        javax.swing.GroupLayout pnlClosingLayout = new javax.swing.GroupLayout(pnlClosing);
        pnlClosing.setLayout(pnlClosingLayout);
        pnlClosingLayout.setHorizontalGroup(
            pnlClosingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlClosingLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(pnlClosingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblClosingTitle, 0, 155, Short.MAX_VALUE)
                    .addComponent(lblClosing, 0, 155, Short.MAX_VALUE))
                .addGap(12, 12, 12))
        );
        pnlClosingLayout.setVerticalGroup(
            pnlClosingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlClosingLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblClosingTitle)
                .addGap(6, 6, 6)
                .addComponent(lblClosing)
                .addGap(12, 12, 12))
        );

        chkRange.setBackground(new java.awt.Color(255, 255, 255));
        chkRange.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkRange.setForeground(new java.awt.Color(23, 47, 60));
        chkRange.setText("Từ");

        spnFrom.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnFrom.setModel(new javax.swing.SpinnerDateModel(new java.util.Date(1799028000000L), null, null, java.util.Calendar.MINUTE));
        spnFrom.setEditor(new javax.swing.JSpinner.DateEditor(spnFrom, "HH:mm dd/MM/yyyy"));

        lblTo.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblTo.setForeground(new java.awt.Color(23, 47, 60));
        lblTo.setText("đến");

        spnTo.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnTo.setModel(new javax.swing.SpinnerDateModel(new java.util.Date(1799028000000L), null, null, java.util.Calendar.MINUTE));
        spnTo.setEditor(new javax.swing.JSpinner.DateEditor(spnTo, "HH:mm dd/MM/yyyy"));

        lblReason.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblReason.setForeground(new java.awt.Color(23, 47, 60));
        lblReason.setText("Loại");

        cboReason.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboReason.setForeground(new java.awt.Color(23, 47, 60));

        btnLoad.setBackground(new java.awt.Color(8, 126, 115));
        btnLoad.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnLoad.setForeground(new java.awt.Color(255, 255, 255));
        btnLoad.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/reload-w.png"))); // NOI18N
        btnLoad.setText("Xem");
        btnLoad.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadActionPerformed(evt);
            }
        });

        tblEntries.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Thời gian", "Loại giao dịch", "Thay đổi", "Số dư sau", "Mã hợp đồng"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblEntries.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblEntries.setForeground(new java.awt.Color(23, 47, 60));
        tblEntries.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblEntries.setRowHeight(36);
        tblEntries.setFillsViewportHeight(true);
        tblEntries.setGridColor(new java.awt.Color(223, 232, 235));
        tblEntries.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblEntries.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrEntries.setViewportView(tblEntries);

        btnMore.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnMore.setForeground(new java.awt.Color(7, 111, 101));
        btnMore.setText("Xem giao dịch cũ hơn");
        btnMore.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMoreActionPerformed(evt);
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
                        .addComponent(lblTitle, 0, 380, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnCsv))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(pnlBalance, 123, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(pnlCredit, 123, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(pnlOpening, 123, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(pnlClosing, 123, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(chkRange)
                        .addGap(6, 6, 6)
                        .addComponent(spnFrom, javax.swing.GroupLayout.PREFERRED_SIZE, 169, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(6, 6, 6)
                        .addComponent(lblTo)
                        .addGap(6, 6, 6)
                        .addComponent(spnTo, javax.swing.GroupLayout.PREFERRED_SIZE, 169, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(6, 6, 6)
                        .addComponent(lblReason)
                        .addGap(6, 6, 6)
                        .addComponent(cboReason, 90, 170, Short.MAX_VALUE)
                        .addGap(6, 6, 6)
                        .addComponent(btnLoad))
                    .addComponent(scrEntries, 0, 841, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnMore)))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblTitle)
                    .addComponent(btnCsv, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(pnlBalance, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlCredit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlOpening, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlClosing, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(chkRange)
                    .addComponent(spnFrom, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblTo)
                    .addComponent(spnTo, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblReason)
                    .addComponent(cboReason, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnLoad, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addComponent(scrEntries, 100, 277, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(btnMore, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnLoadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLoadActionPerformed
        load();
    }//GEN-LAST:event_btnLoadActionPerformed

    private void btnCsvActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCsvActionPerformed
        String filter = filter().replaceAll("[?&]beforeId=\\d+", "");
        Ui.run(this, () -> api.bytes("/me/statement.csv" + filter), file -> Ui.saveFile(this, "sao-ke.csv", file));
    }//GEN-LAST:event_btnCsvActionPerformed

    private void btnMoreActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMoreActionPerformed
        more();
    }//GEN-LAST:event_btnMoreActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCsv;
    private javax.swing.JButton btnLoad;
    private javax.swing.JButton btnMore;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboReason;
    private javax.swing.JCheckBox chkRange;
    private javax.swing.JLabel lblBalance;
    private javax.swing.JLabel lblBalanceTitle;
    private javax.swing.JLabel lblClosing;
    private javax.swing.JLabel lblClosingTitle;
    private javax.swing.JLabel lblCredit;
    private javax.swing.JLabel lblCreditTitle;
    private javax.swing.JLabel lblOpening;
    private javax.swing.JLabel lblOpeningTitle;
    private javax.swing.JLabel lblReason;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblTo;
    private javax.swing.JPanel pnlBalance;
    private javax.swing.JPanel pnlClosing;
    private javax.swing.JPanel pnlCredit;
    private javax.swing.JPanel pnlOpening;
    private javax.swing.JScrollPane scrEntries;
    private javax.swing.JSpinner spnFrom;
    private javax.swing.JSpinner spnTo;
    private javax.swing.JTable tblEntries;
    // End of variables declaration//GEN-END:variables
}
