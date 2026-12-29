package vn.edu.timebank.desktop.f13;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.Map;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f14.ContractForm;

/** F13 · Ký quỹ, giải ngân, hoàn tiền, hủy kèo. */
public class EscrowForm extends javax.swing.JPanel {
    private final Api api;
    private com.fasterxml.jackson.databind.node.ArrayNode rows;

    public EscrowForm(Api api) {
        this.api = api;
        initComponents();
        Ui.onSelect(tblEscrows, this::buttons);
        Ui.options(cboState, "", "Mọi trạng thái", "READY", "Chờ ký quỹ", "HELD", "Đã khóa TimeCoin", "STARTED", "Đang làm", "SUBMITTED", "Đã nộp, chờ duyệt", "FROZEN", "Đóng băng do tranh chấp",
                "RELEASED", "Đã giải ngân", "REFUNDED", "Đã hoàn tiền", "CANCELLED", "Đã hủy", "RESOLVED", "Đã phân xử");
    }

    private void load() {
        rows = null;
        more();
    }
    /** Mỗi lần tải 100 dòng, before là dòng cuối của trang trước. */
    private void more() {
        String state = Ui.code(cboState);
        String query = Api.query("state", state.isEmpty() ? null : state, "before", rows == null ? null : rows.get(rows.size() - 1).get("submissionId").asText());
        Ui.run(this, () -> api.get("/escrows" + query), page -> {
            if (rows == null) rows = (com.fasterxml.jackson.databind.node.ArrayNode) page;
            else rows.addAll((com.fasterxml.jackson.databind.node.ArrayNode) page);
            btnMore.setEnabled(page.size() == 100);
            Ui.fill(tblEscrows, rows, e -> new Object[]{Ui.text(e.get("jobTitle")), Ui.text(e.get("partnerName")), e.get("employer").asBoolean() ? "Người thuê" : "Người làm", e.get("amount").asLong(), state(e),
                Ui.time(e.get("startsAt")), Ui.time(e.get("endsAt")), Ui.time(e.get("autoReleaseAt"))});
            buttons(Ui.selected(tblEscrows));
        });
    }
    public static String state(JsonNode e) {
        String state = e.get("state").asText();
        return state.equals("SUBMITTED") ? "Đã nộp, chờ duyệt" : state.equals("RESOLVED") ? "Đã phân xử" : state.equals("CANCELLED") ? "Đã hủy, phạt " + e.get("penalty").asText() : Ui.vi(state);
    }

    /** Máy chủ gửi sẵn các việc được làm lúc này trong actions. */
    private void buttons(JsonNode e) {
        String actions = e == null ? "" : e.get("actions").toString();
        btnContract.setEnabled(e != null && !Ui.blank(e.get("contractId")));
        btnHold.setEnabled(actions.contains("\"HOLD\""));
        btnRelease.setEnabled(actions.contains("\"RELEASE\""));
        btnRefund.setEnabled(actions.contains("\"REFUND\""));
        btnCancel.setEnabled(actions.contains("\"CANCEL\""));
    }
    private void send(JsonNode e, String action, Map<String, ?> body, String question) {
        if (Ui.ask(this, question)) Ui.act(this, () -> api.post("/escrows/" + e.get("contractId").asText() + "/" + action, body), () -> {
            load();
            MainForm.of(this).refresh(); // cập nhật số dư trên thanh tiêu đề
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblState = new javax.swing.JLabel();
        cboState = new javax.swing.JComboBox<>();
        btnReload = new javax.swing.JButton();
        scrEscrows = new javax.swing.JScrollPane();
        tblEscrows = new javax.swing.JTable();
        btnContract = new javax.swing.JButton();
        btnHold = new javax.swing.JButton();
        btnRelease = new javax.swing.JButton();
        btnRefund = new javax.swing.JButton();
        btnCancel = new javax.swing.JButton();
        btnMore = new javax.swing.JButton();
        lblHint = new javax.swing.JLabel();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Ký quỹ & hợp đồng");

        lblState.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblState.setForeground(new java.awt.Color(23, 47, 60));
        lblState.setText("Trạng thái");

        cboState.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboState.setForeground(new java.awt.Color(23, 47, 60));
        cboState.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboStateActionPerformed(evt);
            }
        });

        btnReload.setBackground(new java.awt.Color(255, 255, 255));
        btnReload.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnReload.setForeground(new java.awt.Color(7, 111, 101));
        btnReload.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/reload-t.png"))); // NOI18N
        btnReload.setText("Tải lại");
        btnReload.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReloadActionPerformed(evt);
            }
        });

        tblEscrows.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Việc", "Đối tác", "Bạn là", "TimeCoin", "Trạng thái", "Bắt đầu", "Kết thúc", "Tự giải ngân lúc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblEscrows.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblEscrows.setForeground(new java.awt.Color(23, 47, 60));
        tblEscrows.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblEscrows.setRowHeight(36);
        tblEscrows.setShowVerticalLines(false);
        tblEscrows.setFillsViewportHeight(true);
        tblEscrows.setGridColor(new java.awt.Color(223, 232, 235));
        tblEscrows.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblEscrows.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrEscrows.setViewportView(tblEscrows);

        btnContract.setBackground(new java.awt.Color(8, 126, 115));
        btnContract.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnContract.setForeground(new java.awt.Color(255, 255, 255));
        btnContract.setText("Mở hợp đồng");
        btnContract.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnContractActionPerformed(evt);
            }
        });

        btnHold.setBackground(new java.awt.Color(8, 126, 115));
        btnHold.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnHold.setForeground(new java.awt.Color(255, 255, 255));
        btnHold.setText("Ký quỹ");
        btnHold.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHoldActionPerformed(evt);
            }
        });

        btnRelease.setBackground(new java.awt.Color(8, 126, 115));
        btnRelease.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnRelease.setForeground(new java.awt.Color(255, 255, 255));
        btnRelease.setText("Duyệt & giải ngân");
        btnRelease.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReleaseActionPerformed(evt);
            }
        });

        btnRefund.setBackground(new java.awt.Color(255, 255, 255));
        btnRefund.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnRefund.setForeground(new java.awt.Color(7, 111, 101));
        btnRefund.setText("Trả lại toàn bộ");
        btnRefund.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRefundActionPerformed(evt);
            }
        });

        btnCancel.setBackground(new java.awt.Color(255, 255, 255));
        btnCancel.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCancel.setForeground(new java.awt.Color(7, 111, 101));
        btnCancel.setText("Hủy kèo");
        btnCancel.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelActionPerformed(evt);
            }
        });

        btnMore.setBackground(new java.awt.Color(255, 255, 255));
        btnMore.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnMore.setForeground(new java.awt.Color(7, 111, 101));
        btnMore.setText("Xem cũ hơn");
        btnMore.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMoreActionPerformed(evt);
            }
        });

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Tiền được khóa khi ký quỹ, chỉ chuyển cho người làm khi người thuê duyệt hoặc sau 48 giờ kể từ lúc nộp.");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblState)
                        .addGap(9, 9, 9)
                        .addComponent(cboState, javax.swing.GroupLayout.PREFERRED_SIZE, 200, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(btnReload))
                    .addComponent(scrEscrows, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnContract)
                        .addGap(9, 9, 9)
                        .addComponent(btnHold)
                        .addGap(9, 9, 9)
                        .addComponent(btnRelease)
                        .addGap(9, 9, 9)
                        .addComponent(btnRefund)
                        .addGap(9, 9, 9)
                        .addComponent(btnCancel)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnMore))
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblState)
                    .addComponent(cboState, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnReload, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(scrEscrows, 0, 420, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnContract, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnHold, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnRelease, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnRefund, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCancel, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnMore, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(lblHint)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void cboStateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboStateActionPerformed
        load();
    }//GEN-LAST:event_cboStateActionPerformed

    private void btnReloadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReloadActionPerformed
        load();
    }//GEN-LAST:event_btnReloadActionPerformed

    private void btnContractActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnContractActionPerformed
        JsonNode e = Ui.need(tblEscrows);
        if (e == null) return;
        new ContractForm(this, api, e).setVisible(true);
        load();
    }//GEN-LAST:event_btnContractActionPerformed

    private void btnHoldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHoldActionPerformed
        JsonNode e = Ui.need(tblEscrows);
        if (e == null) return;
        new HoldForm(this, api, e).setVisible(true);
        load();
    }//GEN-LAST:event_btnHoldActionPerformed

    private void btnReleaseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReleaseActionPerformed
        JsonNode e = Ui.need(tblEscrows);
        if (e != null) send(e, "release", null, "Trả " + e.get("amount").asText() + " TimeCoin cho " + Ui.text(e.get("partnerName")) + "?");
    }//GEN-LAST:event_btnReleaseActionPerformed

    private void btnRefundActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRefundActionPerformed
        JsonNode e = Ui.need(tblEscrows);
        if (e != null) send(e, "refund", null, "Trả lại " + e.get("amount").asText() + " TimeCoin cho " + Ui.text(e.get("partnerName")) + "?");
    }//GEN-LAST:event_btnRefundActionPerformed

    private void btnCancelActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelActionPerformed
        JsonNode e = Ui.need(tblEscrows);
        if (e == null) return;
        long penalty = e.get("penalty").asLong(); // gửi lại đúng mức phạt đã thấy, máy chủ từ chối nếu đã đổi
        send(e, "cancel", Api.body("penalty", penalty), penalty == 0 ? "Hủy kèo? Hiện chưa bị phạt." : "Hủy kèo? Bạn chịu phạt " + penalty + " TimeCoin.");
    }//GEN-LAST:event_btnCancelActionPerformed

    private void btnMoreActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMoreActionPerformed
        more();
    }//GEN-LAST:event_btnMoreActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnCancel;
    private javax.swing.JButton btnContract;
    private javax.swing.JButton btnHold;
    private javax.swing.JButton btnMore;
    private javax.swing.JButton btnRefund;
    private javax.swing.JButton btnRelease;
    private javax.swing.JButton btnReload;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboState;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblState;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrEscrows;
    private javax.swing.JTable tblEscrows;
    // End of variables declaration//GEN-END:variables
}
