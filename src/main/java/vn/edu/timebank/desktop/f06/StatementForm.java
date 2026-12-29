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
        pnlBalance = new javax.swing.JPanel();
        lblBalance = new javax.swing.JLabel();
        pnlCredit = new javax.swing.JPanel();
        lblCredit = new javax.swing.JLabel();
        pnlOpening = new javax.swing.JPanel();
        lblOpening = new javax.swing.JLabel();
        pnlClosing = new javax.swing.JPanel();
        lblClosing = new javax.swing.JLabel();
        chkRange = new javax.swing.JCheckBox();
        spnFrom = new javax.swing.JSpinner();
        lblTo = new javax.swing.JLabel();
        spnTo = new javax.swing.JSpinner();
        lblReason = new javax.swing.JLabel();
        cboReason = new javax.swing.JComboBox<>();
        btnLoad = new javax.swing.JButton();
        btnCsv = new javax.swing.JButton();
        scrEntries = new javax.swing.JScrollPane();
        tblEntries = new javax.swing.JTable();
        btnMore = new javax.swing.JButton();

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Ví & sao kê");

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
                .addComponent(lblBalance, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        pnlBalanceLayout.setVerticalGroup(
            pnlBalanceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBalanceLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblBalance)
                .addContainerGap())
        );

        pnlCredit.setBorder(javax.swing.BorderFactory.createTitledBorder("Được âm tối đa"));

        lblCredit.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblCredit.setForeground(new java.awt.Color(15, 118, 110));
        lblCredit.setText("…");

        javax.swing.GroupLayout pnlCreditLayout = new javax.swing.GroupLayout(pnlCredit);
        pnlCredit.setLayout(pnlCreditLayout);
        pnlCreditLayout.setHorizontalGroup(
            pnlCreditLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCreditLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblCredit, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        pnlCreditLayout.setVerticalGroup(
            pnlCreditLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCreditLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblCredit)
                .addContainerGap())
        );

        pnlOpening.setBorder(javax.swing.BorderFactory.createTitledBorder("Đầu kỳ"));

        lblOpening.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblOpening.setForeground(new java.awt.Color(15, 118, 110));
        lblOpening.setText("…");

        javax.swing.GroupLayout pnlOpeningLayout = new javax.swing.GroupLayout(pnlOpening);
        pnlOpening.setLayout(pnlOpeningLayout);
        pnlOpeningLayout.setHorizontalGroup(
            pnlOpeningLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlOpeningLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblOpening, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        pnlOpeningLayout.setVerticalGroup(
            pnlOpeningLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlOpeningLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblOpening)
                .addContainerGap())
        );

        pnlClosing.setBorder(javax.swing.BorderFactory.createTitledBorder("Cuối kỳ"));

        lblClosing.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblClosing.setForeground(new java.awt.Color(15, 118, 110));
        lblClosing.setText("…");

        javax.swing.GroupLayout pnlClosingLayout = new javax.swing.GroupLayout(pnlClosing);
        pnlClosing.setLayout(pnlClosingLayout);
        pnlClosingLayout.setHorizontalGroup(
            pnlClosingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlClosingLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblClosing, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addContainerGap())
        );
        pnlClosingLayout.setVerticalGroup(
            pnlClosingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlClosingLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblClosing)
                .addContainerGap())
        );

        chkRange.setText("Từ");

        lblTo.setText("đến");

        lblReason.setText("Loại");

        btnLoad.setBackground(new java.awt.Color(15, 118, 110));
        btnLoad.setForeground(new java.awt.Color(255, 255, 255));
        btnLoad.setText("Xem");
        btnLoad.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLoadActionPerformed(evt);
            }
        });

        btnCsv.setText("Tải CSV");
        btnCsv.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCsvActionPerformed(evt);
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
        tblEntries.setRowHeight(26);
        tblEntries.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrEntries.setViewportView(tblEntries);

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
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(pnlBalance, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pnlCredit, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pnlOpening, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pnlClosing, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(chkRange)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(spnFrom, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblTo)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(spnTo, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblReason)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboReason, javax.swing.GroupLayout.PREFERRED_SIZE, 180, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnLoad)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnCsv))
                    .addComponent(scrEntries, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnMore))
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
                    .addComponent(pnlCredit, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlOpening, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlClosing, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(chkRange)
                    .addComponent(spnFrom, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblTo)
                    .addComponent(spnTo, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblReason)
                    .addComponent(cboReason, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnLoad)
                    .addComponent(btnCsv))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrEntries, 0, 400, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnMore)
                .addContainerGap())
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
    private javax.swing.JLabel lblClosing;
    private javax.swing.JLabel lblCredit;
    private javax.swing.JLabel lblOpening;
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
