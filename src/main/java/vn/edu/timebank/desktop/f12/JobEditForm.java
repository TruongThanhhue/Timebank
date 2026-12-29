package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.math.BigDecimal;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F12 · Đăng tin mới hoặc sửa tin. */
public class JobEditForm extends javax.swing.JDialog {
    private final Api api;
    private final JsonNode job;

    /** job: tin cần sửa, null là đăng tin mới. */
    public JobEditForm(Component owner, Api api, JsonNode job) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.job = job;
        initComponents();
        Ui.options(cboPlace, "", "Không ghi vị trí", "21.028,105.852", "Hà Nội, Hồ Gươm", "20.981,105.788", "Hà Nội, Hà Đông", "10.772,106.698", "TP.HCM, chợ Bến Thành", "10.870,106.803", "TP.HCM, Thủ Đức", "16.068,108.221", "Đà Nẵng, cầu Rồng");
        cboPlace.addActionListener(e -> txtPlace.setText(Ui.code(cboPlace)));
        Ui.options(cboMode, "ONLINE", "Trực tuyến", "OFFLINE", "Trực tiếp");
        Ui.options(cboLevel, "0", "Không cần", "1", "Cấp 1", "2", "Cấp 2", "3", "Cấp 3");
        Ui.dateTime(spnDeadline, Ui.soon(7 * 24 * 60));
        Ui.place(this, owner);
        Ui.run(this, () -> api.get("/skills"), skills -> {
            Ui.options(cboSkill, skills, "code", "name");
            if (job != null) show(job.get("terms"));
        });
    }

    private void show(JsonNode t) {
        lblTitle.setText("Sửa tin");
        btnSave.setText("Lưu");
        txtTitle.setText(Ui.text(t.get("title")));
        txtDescription.setText(Ui.text(t.get("description")));
        Ui.choose(cboSkill, t.get("skillCode").asText());
        Ui.choose(cboMode, t.get("workMode").asText());
        Ui.choose(cboLevel, t.get("requiredLevel").asText());
        spnPrice.setValue(t.get("price").asInt());
        spnMax.setValue(t.get("maxApplicants").asInt());
        Ui.dateTime(spnDeadline, Ui.at(t.get("deadline")));
        if (!Ui.blank(t.get("latitude"))) txtPlace.setText(t.get("latitude").asText() + "," + t.get("longitude").asText());
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblName = new javax.swing.JLabel();
        txtTitle = new javax.swing.JTextField();
        lblSkill = new javax.swing.JLabel();
        cboSkill = new javax.swing.JComboBox<>();
        lblDescription = new javax.swing.JLabel();
        scrDescription = new javax.swing.JScrollPane();
        txtDescription = new javax.swing.JTextArea();
        lblMode = new javax.swing.JLabel();
        cboMode = new javax.swing.JComboBox<>();
        lblPlace = new javax.swing.JLabel();
        cboPlace = new javax.swing.JComboBox<>();
        txtPlace = new javax.swing.JTextField();
        lblLevel = new javax.swing.JLabel();
        cboLevel = new javax.swing.JComboBox<>();
        lblMax = new javax.swing.JLabel();
        spnMax = new javax.swing.JSpinner();
        lblPrice = new javax.swing.JLabel();
        spnPrice = new javax.swing.JSpinner();
        lblDeadline = new javax.swing.JLabel();
        spnDeadline = new javax.swing.JSpinner();
        lblHint = new javax.swing.JLabel();
        btnClose = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Đăng tin");

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Đăng tin");

        lblName.setText("Tên công việc");

        lblSkill.setText("Kỹ năng");

        lblDescription.setText("Mô tả (tối đa 3000 ký tự)");

        txtDescription.setColumns(20);
        txtDescription.setLineWrap(true);
        txtDescription.setRows(4);
        txtDescription.setWrapStyleWord(true);
        scrDescription.setViewportView(txtDescription);

        lblMode.setText("Hình thức");

        cboMode.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboModeActionPerformed(evt);
            }
        });

        lblPlace.setText("Vị trí");

        txtPlace.setToolTipText("vĩ độ,kinh độ");

        lblLevel.setText("Cấp chứng thực cần có");

        lblMax.setText("Số đơn chờ tối đa");

        spnMax.setModel(new javax.swing.SpinnerNumberModel(10, 1, 50, 1));

        lblPrice.setText("Giá trọn gói (TimeCoin)");

        spnPrice.setModel(new javax.swing.SpinnerNumberModel(30, 1, 1000000000, 5));

        lblDeadline.setText("Hạn nộp đơn");

        lblHint.setForeground(new java.awt.Color(100, 116, 139));
        lblHint.setText("Vị trí được làm tròn khoảng 100 m trước khi lưu, chỉ dùng cho việc trực tiếp.");

        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSave.setBackground(new java.awt.Color(15, 118, 110));
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Đăng tin");
        btnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblName)
                            .addComponent(lblSkill))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txtTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(cboSkill, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                    .addComponent(lblDescription)
                    .addComponent(scrDescription, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblMode)
                            .addComponent(lblLevel)
                            .addComponent(lblPrice))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(cboMode, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(lblPlace)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(cboPlace, javax.swing.GroupLayout.PREFERRED_SIZE, 190, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(txtPlace, javax.swing.GroupLayout.PREFERRED_SIZE, 130, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(cboLevel, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(lblMax)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(spnMax, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE))
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(spnPrice, javax.swing.GroupLayout.PREFERRED_SIZE, 150, javax.swing.GroupLayout.PREFERRED_SIZE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(lblDeadline)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(spnDeadline, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE))))
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnClose)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnSave)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblName)
                    .addComponent(txtTitle, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblSkill)
                    .addComponent(cboSkill, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblDescription)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrDescription, 0, 130, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMode)
                    .addComponent(cboMode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPlace)
                    .addComponent(cboPlace, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtPlace, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblLevel)
                    .addComponent(cboLevel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblMax)
                    .addComponent(spnMax, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPrice)
                    .addComponent(spnPrice, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblDeadline)
                    .addComponent(spnDeadline, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblHint)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnClose)
                    .addComponent(btnSave))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cboModeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboModeActionPerformed
        boolean offline = Ui.code(cboMode).equals("OFFLINE");
        for (var c : new java.awt.Component[]{lblPlace, cboPlace, txtPlace}) c.setVisible(offline);
    }//GEN-LAST:event_cboModeActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        String place = Ui.code(cboMode).equals("OFFLINE") ? txtPlace.getText().replace(" ", "") : "";
        if (!place.matches("|-?[\\d.]+,-?[\\d.]+")) { Ui.info(this, "Vị trí viết dạng 21.028,105.852 (vĩ độ,kinh độ)."); return; }
        String[] point = place.split(",");
        var body = Api.body("title", txtTitle.getText(), "description", txtDescription.getText(), "skillCode", Ui.code(cboSkill), "workMode", Ui.code(cboMode), "requiredLevel", Integer.valueOf(Ui.code(cboLevel)),
                "price", Ui.number(spnPrice), "maxApplicants", Ui.number(spnMax), "deadline", Ui.instant(spnDeadline).toString(),
                "latitude", place.isEmpty() ? null : new BigDecimal(point[0]), "longitude", place.isEmpty() ? null : new BigDecimal(point[1]));
        Ui.act(this, () -> {
            if (job == null) api.post("/jobs", body);
            else api.patch("/jobs/" + job.get("id").asText() + "?revision=" + job.get("revision").asText(), body);
        }, this::dispose);
    }//GEN-LAST:event_btnSaveActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSave;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboLevel;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboMode;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboPlace;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboSkill;
    private javax.swing.JLabel lblDeadline;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblLevel;
    private javax.swing.JLabel lblMax;
    private javax.swing.JLabel lblMode;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblPlace;
    private javax.swing.JLabel lblPrice;
    private javax.swing.JLabel lblSkill;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrDescription;
    private javax.swing.JSpinner spnDeadline;
    private javax.swing.JSpinner spnMax;
    private javax.swing.JSpinner spnPrice;
    private javax.swing.JTextArea txtDescription;
    private javax.swing.JTextField txtPlace;
    private javax.swing.JTextField txtTitle;
    // End of variables declaration//GEN-END:variables
}
