package vn.edu.timebank.desktop.f10;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.util.Date;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F10 · Khai giờ làm cho tin tôi đăng. */
public class SlotForm extends javax.swing.JDialog {
    private final Api api;

    public SlotForm(Component owner, Api api) {
        this(owner,api,null);
    }

    public SlotForm(Component owner, Api api, JsonNode selected) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        initComponents();
        Ui.dateTime(spnStart, Ui.soon(24 * 60));
        Ui.dateTime(spnEnd, Ui.soon(26 * 60));
        Ui.place(this, owner);
        if(selected!=null) {
            cboJob.addItem(new Ui.Item(selected.get("id").asText(),Ui.text(selected.at("/terms/title"))));
            cboJob.setEnabled(false); return;
        }
        Ui.run(this, () -> api.get("/jobs?mine=true&state=OPEN&size=50"), r -> {
            for (JsonNode j : r.get("items")) cboJob.addItem(new Ui.Item(j.get("id").asText(), j.at("/terms/title").asText()));
            if (r.get("items").isEmpty()) lblNow.setText("Bạn chưa có tin nào đang nhận đơn.");
        });
    }

    private String path() { return "/assistant/jobs/" + Ui.code(cboJob) + "/slot"; }
    private void load() {
        String path = path();
        Ui.run(this, () -> api.get(path), s -> {
            boolean has = s != null && !Ui.blank(s.get("start"));
            lblNow.setText(has ? "Đang khai: " + Ui.time(s.get("start")) + " đến " + Ui.time(s.get("end")) : "Tin này chưa khai giờ làm.");
            btnClear.setEnabled(has);
            if (!has) return;
            spnStart.setValue(Date.from(Ui.at(s.get("start"))));    // mở lại để sửa thì thấy giờ đang khai
            spnEnd.setValue(Date.from(Ui.at(s.get("end"))));
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        lblJob = new javax.swing.JLabel();
        cboJob = new javax.swing.JComboBox<>();
        lblStart = new javax.swing.JLabel();
        spnStart = new javax.swing.JSpinner();
        lblEnd = new javax.swing.JLabel();
        spnEnd = new javax.swing.JSpinner();
        lblNow = new javax.swing.JLabel();
        btnClear = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Giờ làm của tin");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Giờ làm của tin");

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Khai giờ làm để trợ lý lọc việc theo giờ rảnh của người tìm.");

        lblJob.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblJob.setForeground(new java.awt.Color(23, 47, 60));
        lblJob.setText("Tin của tôi");

        cboJob.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboJob.setForeground(new java.awt.Color(23, 47, 60));
        cboJob.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboJobActionPerformed(evt);
            }
        });

        lblStart.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblStart.setForeground(new java.awt.Color(23, 47, 60));
        lblStart.setText("Bắt đầu");

        spnStart.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnStart.setModel(new javax.swing.SpinnerDateModel(new java.util.Date(1799028000000L), null, null, java.util.Calendar.MINUTE));
        spnStart.setEditor(new javax.swing.JSpinner.DateEditor(spnStart, "HH:mm dd/MM/yyyy"));

        lblEnd.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblEnd.setForeground(new java.awt.Color(23, 47, 60));
        lblEnd.setText("Kết thúc");

        spnEnd.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnEnd.setModel(new javax.swing.SpinnerDateModel(new java.util.Date(1799028000000L), null, null, java.util.Calendar.MINUTE));
        spnEnd.setEditor(new javax.swing.JSpinner.DateEditor(spnEnd, "HH:mm dd/MM/yyyy"));

        lblNow.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblNow.setForeground(new java.awt.Color(23, 47, 60));
        lblNow.setText("Giờ làm đang khai của tin");

        btnClear.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClear.setForeground(new java.awt.Color(7, 111, 101));
        btnClear.setText("Bỏ giờ làm");
        btnClear.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnClearActionPerformed(evt);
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

        btnSave.setBackground(new java.awt.Color(8, 126, 115));
        btnSave.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Lưu giờ làm");
        btnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveActionPerformed(evt);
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
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblJob)
                            .addComponent(lblStart)
                            .addComponent(lblEnd))
                        .addGap(9, 9, 9)
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cboJob, 0, 360, Short.MAX_VALUE)
                            .addComponent(spnStart, javax.swing.GroupLayout.PREFERRED_SIZE, 210, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(spnEnd, javax.swing.GroupLayout.PREFERRED_SIZE, 210, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addComponent(lblNow, 0, 360, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnClear)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnClose)
                        .addGap(9, 9, 9)
                        .addComponent(btnSave)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(lblHint)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblJob)
                    .addComponent(cboJob, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblStart)
                    .addComponent(spnStart, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblEnd)
                    .addComponent(spnEnd, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(lblNow)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnClear, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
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

    private void cboJobActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboJobActionPerformed
        if (cboJob.getSelectedItem() != null) load();
    }//GEN-LAST:event_cboJobActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        String path = path();
        Ui.act(this, () -> api.delete(path), this::load);
    }//GEN-LAST:event_btnClearActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        String path = path();
        var body = Api.body("start", Ui.instant(spnStart).toString(), "end", Ui.instant(spnEnd).toString());
        if (cboJob.getSelectedItem() != null) Ui.act(this, () -> api.put(path, body), this::load);
    }//GEN-LAST:event_btnSaveActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSave;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboJob;
    private javax.swing.JLabel lblEnd;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblJob;
    private javax.swing.JLabel lblNow;
    private javax.swing.JLabel lblStart;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JSpinner spnEnd;
    private javax.swing.JSpinner spnStart;
    // End of variables declaration//GEN-END:variables
}
