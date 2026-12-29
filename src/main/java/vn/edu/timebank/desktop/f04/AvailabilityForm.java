package vn.edu.timebank.desktop.f04;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F04 · Khai giờ rảnh và giờ bận để hệ thống tìm giờ chung. */
public class AvailabilityForm extends javax.swing.JDialog {
    private final Api api;

    public AvailabilityForm(Component owner, Api api) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        initComponents();
        Ui.dateTime(spnStart, Ui.soon(60));
        Ui.dateTime(spnEnd, Ui.soon(180));
        Ui.place(this, owner);
        load();
    }

    private void load() {
        Instant now = Instant.now();
        Ui.run(this, () -> api.get("/scheduling/availability" + Api.query("from", now, "to", now.plus(30, ChronoUnit.DAYS))),
                rows -> Ui.fill(tblTimes, rows, t -> new Object[]{Ui.time(t.get("startsAt")), Ui.time(t.get("endsAt")), t.get("busy").asBoolean() ? "Bận" : "Rảnh"}));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        scrTimes = new javax.swing.JScrollPane();
        tblTimes = new javax.swing.JTable();
        lblStart = new javax.swing.JLabel();
        spnStart = new javax.swing.JSpinner();
        lblEnd = new javax.swing.JLabel();
        spnEnd = new javax.swing.JSpinner();
        chkBusy = new javax.swing.JCheckBox();
        btnAdd = new javax.swing.JButton();
        lblHint = new javax.swing.JLabel();
        btnDelete = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Giờ rảnh của tôi");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Giờ rảnh của tôi");

        tblTimes.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Bắt đầu", "Kết thúc", "Loại"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblTimes.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblTimes.setForeground(new java.awt.Color(23, 47, 60));
        tblTimes.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblTimes.setRowHeight(36);
        tblTimes.setFillsViewportHeight(true);
        tblTimes.setGridColor(new java.awt.Color(223, 232, 235));
        tblTimes.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblTimes.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrTimes.setViewportView(tblTimes);

        lblStart.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblStart.setForeground(new java.awt.Color(23, 47, 60));
        lblStart.setText("Từ");

        spnStart.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnStart.setModel(new javax.swing.SpinnerDateModel(new java.util.Date(1799028000000L), null, null, java.util.Calendar.MINUTE));
        spnStart.setEditor(new javax.swing.JSpinner.DateEditor(spnStart, "HH:mm dd/MM/yyyy"));

        lblEnd.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblEnd.setForeground(new java.awt.Color(23, 47, 60));
        lblEnd.setText("đến");

        spnEnd.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnEnd.setModel(new javax.swing.SpinnerDateModel(new java.util.Date(1799028000000L), null, null, java.util.Calendar.MINUTE));
        spnEnd.setEditor(new javax.swing.JSpinner.DateEditor(spnEnd, "HH:mm dd/MM/yyyy"));

        chkBusy.setBackground(new java.awt.Color(255, 255, 255));
        chkBusy.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkBusy.setForeground(new java.awt.Color(23, 47, 60));
        chkBusy.setText("Giờ bận");

        btnAdd.setBackground(new java.awt.Color(8, 126, 115));
        btnAdd.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAdd.setForeground(new java.awt.Color(255, 255, 255));
        btnAdd.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/plus-w.png"))); // NOI18N
        btnAdd.setText("Thêm");
        btnAdd.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddActionPerformed(evt);
            }
        });

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Mỗi khung tối đa 24 giờ. Giờ bận được trừ khỏi giờ rảnh.");

        btnDelete.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnDelete.setForeground(new java.awt.Color(166, 59, 50));
        btnDelete.setText("Xóa dòng đang chọn");
        btnDelete.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteActionPerformed(evt);
            }
        });

        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlBodyLayout = new javax.swing.GroupLayout(pnlBody);
        pnlBody.setLayout(pnlBodyLayout);
        pnlBodyLayout.setHorizontalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(scrTimes, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(lblStart)
                        .addGap(9, 9, 9)
                        .addComponent(spnStart, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(lblEnd)
                        .addGap(9, 9, 9)
                        .addComponent(spnEnd, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(chkBusy)
                        .addGap(9, 9, 9)
                        .addComponent(btnAdd))
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnDelete)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnClose)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(scrTimes, 0, 260, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblStart)
                    .addComponent(spnStart, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblEnd)
                    .addComponent(spnEnd, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(chkBusy)
                    .addComponent(btnAdd, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(lblHint)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(20, 20, 20))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnAddActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddActionPerformed
        var body = Api.body("startsAt", Ui.instant(spnStart).toString(), "endsAt", Ui.instant(spnEnd).toString(), "busy", chkBusy.isSelected());
        Ui.act(this, () -> api.post("/scheduling/availability", body), this::load);
    }//GEN-LAST:event_btnAddActionPerformed

    private void btnDeleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteActionPerformed
        JsonNode time = Ui.need(tblTimes);
        if (time != null) Ui.act(this, () -> api.delete("/scheduling/availability/" + time.get("id").asText()), this::load);
    }//GEN-LAST:event_btnDeleteActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAdd;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnDelete;
    private javax.swing.JCheckBox chkBusy;
    private javax.swing.JLabel lblEnd;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblStart;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrTimes;
    private javax.swing.JSpinner spnEnd;
    private javax.swing.JSpinner spnStart;
    private javax.swing.JTable tblTimes;
    // End of variables declaration//GEN-END:variables
}
