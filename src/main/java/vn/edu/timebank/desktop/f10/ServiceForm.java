package vn.edu.timebank.desktop.f10;

import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F10 · Khai dịch vụ để trợ lý giới thiệu tôi cho người khác. */
public class ServiceForm extends javax.swing.JDialog {
    private final Api api;

    public ServiceForm(Component owner, Api api) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        initComponents();
        Ui.options(cboMode, "ONLINE", "Trực tuyến", "OFFLINE", "Trực tiếp", "EITHER", "Cả hai");
        Ui.onSelect(tblOffers, o -> {
            Ui.choose(cboSkill, o.get("skill").asText());
            Ui.choose(cboMode, o.get("mode").asText());
            txtTitle.setText(Ui.text(o.get("title")));
            spnPrice.setValue(o.get("price").asInt());
            chkTeaching.setSelected(o.get("teaching").asBoolean());
            chkPublished.setSelected(o.get("published").asBoolean());
        });
        Ui.place(this, owner);
        Ui.run(this, () -> api.get("/profile/me").get("skills"), skills -> {
            Ui.options(cboSkill, skills, "skillCode", "name");
            load();
        });
    }

    private void load() {
        Ui.run(this, () -> api.get("/assistant/offers"), rows -> Ui.fill(tblOffers, rows, o -> new Object[]{Ui.text(o.get("skill")), Ui.text(o.get("title")), Ui.vi(o.get("mode")), o.get("price").asLong(),
            o.get("teaching").asBoolean() ? "Có" : "", o.get("published").asBoolean() ? "Đang bật" : "Đã tắt"}));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        scrOffers = new javax.swing.JScrollPane();
        tblOffers = new javax.swing.JTable();
        lblSkill = new javax.swing.JLabel();
        cboSkill = new javax.swing.JComboBox<>();
        lblName = new javax.swing.JLabel();
        txtTitle = new javax.swing.JTextField();
        lblMode = new javax.swing.JLabel();
        cboMode = new javax.swing.JComboBox<>();
        lblPrice = new javax.swing.JLabel();
        spnPrice = new javax.swing.JSpinner();
        chkTeaching = new javax.swing.JCheckBox();
        chkPublished = new javax.swing.JCheckBox();
        btnClose = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Dịch vụ của tôi");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Dịch vụ của tôi");

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Người khác hỏi trợ lý sẽ tìm thấy dịch vụ đang bật.");

        tblOffers.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Kỹ năng", "Tiêu đề", "Hình thức", "TimeCoin", "Dạy học", "Trạng thái"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblOffers.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblOffers.setForeground(new java.awt.Color(23, 47, 60));
        tblOffers.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblOffers.setRowHeight(36);
        tblOffers.setShowVerticalLines(false);
        tblOffers.setFillsViewportHeight(true);
        tblOffers.setGridColor(new java.awt.Color(223, 232, 235));
        tblOffers.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblOffers.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrOffers.setViewportView(tblOffers);

        lblSkill.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblSkill.setForeground(new java.awt.Color(23, 47, 60));
        lblSkill.setText("Kỹ năng");

        cboSkill.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboSkill.setForeground(new java.awt.Color(23, 47, 60));

        lblName.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblName.setForeground(new java.awt.Color(23, 47, 60));
        lblName.setText("Tiêu đề");

        txtTitle.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtTitle.setForeground(new java.awt.Color(23, 47, 60));

        lblMode.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblMode.setForeground(new java.awt.Color(23, 47, 60));
        lblMode.setText("Hình thức");

        cboMode.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboMode.setForeground(new java.awt.Color(23, 47, 60));

        lblPrice.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblPrice.setForeground(new java.awt.Color(23, 47, 60));
        lblPrice.setText("Giá (TimeCoin)");

        spnPrice.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnPrice.setModel(new javax.swing.SpinnerNumberModel(30, 1, 1000000, 5));

        chkTeaching.setBackground(new java.awt.Color(255, 255, 255));
        chkTeaching.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkTeaching.setForeground(new java.awt.Color(23, 47, 60));
        chkTeaching.setText("Có dạy kỹ năng này");

        chkPublished.setBackground(new java.awt.Color(255, 255, 255));
        chkPublished.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkPublished.setForeground(new java.awt.Color(23, 47, 60));
        chkPublished.setSelected(true);
        chkPublished.setText("Cho người khác tìm thấy");

        btnClose.setBackground(new java.awt.Color(255, 255, 255));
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
        btnSave.setText("Lưu dịch vụ");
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
                    .addComponent(scrOffers, 0, 640, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblSkill)
                            .addComponent(lblName)
                            .addComponent(lblMode)
                            .addComponent(lblPrice))
                        .addGap(9, 9, 9)
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cboSkill, 0, 360, Short.MAX_VALUE)
                            .addComponent(txtTitle, 0, 360, Short.MAX_VALUE)
                            .addComponent(cboMode, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(spnPrice, javax.swing.GroupLayout.PREFERRED_SIZE, 120, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(chkTeaching)
                        .addGap(9, 9, 9)
                        .addComponent(chkPublished))
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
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
                .addComponent(scrOffers, 0, 180, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblSkill)
                    .addComponent(cboSkill, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblName)
                    .addComponent(txtTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblMode)
                    .addComponent(cboMode, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblPrice)
                    .addComponent(spnPrice, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(chkTeaching)
                    .addComponent(chkPublished))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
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
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        var body = Api.body("skill", Ui.code(cboSkill), "title", txtTitle.getText(), "mode", Ui.code(cboMode), "price", Ui.number(spnPrice), "teaching", chkTeaching.isSelected(), "published", chkPublished.isSelected());
        Ui.act(this, () -> api.put("/assistant/offers", body), this::load);
    }//GEN-LAST:event_btnSaveActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSave;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboMode;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboSkill;
    private javax.swing.JCheckBox chkPublished;
    private javax.swing.JCheckBox chkTeaching;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblMode;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblPrice;
    private javax.swing.JLabel lblSkill;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrOffers;
    private javax.swing.JSpinner spnPrice;
    private javax.swing.JTable tblOffers;
    private javax.swing.JTextField txtTitle;
    // End of variables declaration//GEN-END:variables
}
