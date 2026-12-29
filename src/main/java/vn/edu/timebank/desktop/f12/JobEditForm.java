package vn.edu.timebank.desktop.f12;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.awt.BorderLayout;
import java.awt.GridLayout;
import javax.swing.*;
import static vn.edu.timebank.desktop.Style.*;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F12 · Đăng tin mới hoặc sửa tin. */
public class JobEditForm extends javax.swing.JDialog {
    private final Api api;
    private final JsonNode job;
    private final PlacePicker picker;
    private boolean saved;
    private JsonNode wallet;
    private void budget() {
        if(wallet==null)return;
        long balance=wallet.path("balance").asLong(),credit=wallet.path("creditLimit").asLong();
        long maximum=balance<0?0:balance+credit, price=Ui.number(spnPrice);
        boolean valid=price<=maximum || (job!=null && price<=job.at("/terms/price").asLong());
        btnSave.setEnabled(valid);
        budget.setForeground(valid?MUTED:new java.awt.Color(0xc34835));
        budget.setText(!valid?(maximum==0?"Chưa đủ Coin. Hãy kiểm tra ví và xác minh email.":"Giá tối đa "+maximum+" Coin. Hãy giảm giá đăng tin."):
                price>balance?"Ký quỹ xong, ví sẽ âm "+(price-balance)+" Coin.":"Số dư "+balance+" Coin · Hạn mức thêm "+credit+" Coin");
    }
    public boolean saved(){return saved;}

    public JobEditForm(Component owner, Api api, JsonNode job) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.job = job;
        initComponents();
        picker=new PlacePicker(pnlLocation,txtPlace,btnGps,lblHint,lblMap,true,null);
        spnPrice.addChangeListener(e->budget());
        btnSave.setEnabled(false);
        pnlLocation.setVisible(false);
        if(job!=null)setTitle("Sửa tin");
        pack();
        Ui.options(cboMode, "ONLINE", "Trực tuyến", "OFFLINE", "Trực tiếp");
        Ui.options(cboLevel, "0", "Không cần", "1", "Cấp 1", "2", "Cấp 2", "3", "Cấp 3");
        Ui.dateTime(spnDeadline, Ui.soon(7 * 24 * 60));
        Ui.place(this, owner);
        Ui.run(this, () -> new JsonNode[]{api.get("/skills"),api.get("/me/wallet")}, data -> {
            Ui.options(cboSkill,data[0],"code","name");
            wallet=data[1];
            if (job != null) show(job.get("terms"));
            budget();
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
        if (!Ui.blank(t.get("latitude"))) picker.select(new LocationPoint(t.get("latitude").asDouble(),t.get("longitude").asDouble()),"Nơi làm việc đã lưu");
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        pnlDetails = new javax.swing.JPanel();
        lblName = new javax.swing.JLabel();
        txtTitle = new javax.swing.JTextField();
        lblDescription = new javax.swing.JLabel();
        scrDescription = new javax.swing.JScrollPane();
        txtDescription = new javax.swing.JTextArea();
        lblSkill = new javax.swing.JLabel();
        lblMode = new javax.swing.JLabel();
        cboSkill = new javax.swing.JComboBox<>();
        cboMode = new javax.swing.JComboBox<>();
        lblLevel = new javax.swing.JLabel();
        lblPrice = new javax.swing.JLabel();
        cboLevel = new javax.swing.JComboBox<>();
        spnPrice = new javax.swing.JSpinner();
        lblMax = new javax.swing.JLabel();
        lblDeadline = new javax.swing.JLabel();
        spnMax = new javax.swing.JSpinner();
        spnDeadline = new javax.swing.JSpinner();
        pnlLocation = new javax.swing.JPanel();
        btnGps = new javax.swing.JButton();
        txtPlace = new javax.swing.JTextField();
        btnClear = new javax.swing.JButton();
        lblMap = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        btnZoomOut = new javax.swing.JButton();
        btnZoomIn = new javax.swing.JButton();
        budget = new javax.swing.JLabel();
        btnClose = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Đăng nhu cầu");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setText("Đăng nhu cầu");

        pnlDetails.setBackground(new java.awt.Color(255, 255, 255));

        lblName.setText("Tên công việc");
        lblName.setForeground(new java.awt.Color(23, 47, 60));
        lblName.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        txtTitle.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtTitle.setForeground(new java.awt.Color(23, 47, 60));

        lblDescription.setText("Mô tả (tối đa 3000 ký tự)");
        lblDescription.setForeground(new java.awt.Color(23, 47, 60));
        lblDescription.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        txtDescription.setColumns(20);
        txtDescription.setLineWrap(true);
        txtDescription.setRows(4);
        txtDescription.setWrapStyleWord(true);
        txtDescription.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtDescription.setForeground(new java.awt.Color(23, 47, 60));
        scrDescription.setViewportView(txtDescription);

        lblSkill.setText("Kỹ năng");
        lblSkill.setForeground(new java.awt.Color(23, 47, 60));
        lblSkill.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        lblMode.setText("Hình thức");
        lblMode.setForeground(new java.awt.Color(23, 47, 60));
        lblMode.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        cboSkill.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboSkill.setForeground(new java.awt.Color(23, 47, 60));
        cboSkill.setMaximumRowCount(12);

        cboMode.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboMode.setForeground(new java.awt.Color(23, 47, 60));
        cboMode.setMaximumRowCount(12);
        cboMode.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboModeActionPerformed(evt);
            }
        });

        lblLevel.setText("Cấp chứng thực cần có");
        lblLevel.setForeground(new java.awt.Color(23, 47, 60));
        lblLevel.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        lblPrice.setText("Giá trọn gói (TimeCoin)");
        lblPrice.setForeground(new java.awt.Color(23, 47, 60));
        lblPrice.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        cboLevel.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboLevel.setForeground(new java.awt.Color(23, 47, 60));
        cboLevel.setMaximumRowCount(12);

        spnPrice.setModel(new javax.swing.SpinnerNumberModel(30, 1, 1000000000, 5));
        spnPrice.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnPrice.setForeground(new java.awt.Color(23, 47, 60));

        lblMax.setText("Số đơn chờ tối đa");
        lblMax.setForeground(new java.awt.Color(23, 47, 60));
        lblMax.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        lblDeadline.setText("Hạn nộp đơn");
        lblDeadline.setForeground(new java.awt.Color(23, 47, 60));
        lblDeadline.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        spnMax.setModel(new javax.swing.SpinnerNumberModel(10, 1, 50, 1));
        spnMax.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnMax.setForeground(new java.awt.Color(23, 47, 60));

        spnDeadline.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        spnDeadline.setForeground(new java.awt.Color(23, 47, 60));

        javax.swing.GroupLayout pnlDetailsLayout = new javax.swing.GroupLayout(pnlDetails);
        pnlDetails.setLayout(pnlDetailsLayout);
        pnlDetailsLayout.setHorizontalGroup(
            pnlDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblName)
            .addComponent(txtTitle, 0, 494, Short.MAX_VALUE)
            .addComponent(lblDescription)
            .addComponent(scrDescription, 0, 494, Short.MAX_VALUE)
            .addGroup(pnlDetailsLayout.createSequentialGroup()
                .addComponent(lblSkill, 0, 241, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(lblMode, 0, 241, Short.MAX_VALUE))
            .addGroup(pnlDetailsLayout.createSequentialGroup()
                .addComponent(cboSkill, 140, 241, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(cboMode, 152, 241, Short.MAX_VALUE))
            .addGroup(pnlDetailsLayout.createSequentialGroup()
                .addComponent(lblLevel, 0, 241, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(lblPrice, 0, 241, Short.MAX_VALUE))
            .addGroup(pnlDetailsLayout.createSequentialGroup()
                .addComponent(cboLevel, 140, 241, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(spnPrice, 152, 241, Short.MAX_VALUE))
            .addGroup(pnlDetailsLayout.createSequentialGroup()
                .addComponent(lblMax, 0, 241, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(lblDeadline, 0, 241, Short.MAX_VALUE))
            .addGroup(pnlDetailsLayout.createSequentialGroup()
                .addComponent(spnMax, 140, 241, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(spnDeadline, 152, 241, Short.MAX_VALUE))
        );
        pnlDetailsLayout.setVerticalGroup(
            pnlDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDetailsLayout.createSequentialGroup()
                .addComponent(lblName)
                .addGap(5, 5, 5)
                .addComponent(txtTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(9, 9, 9)
                .addComponent(lblDescription)
                .addGap(5, 5, 5)
                .addComponent(scrDescription, 78, 118, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblSkill)
                    .addComponent(lblMode))
                .addGap(5, 5, 5)
                .addGroup(pnlDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(cboSkill, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(cboMode, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblLevel)
                    .addComponent(lblPrice))
                .addGap(5, 5, 5)
                .addGroup(pnlDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(cboLevel, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(spnPrice, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblMax)
                    .addComponent(lblDeadline))
                .addGap(5, 5, 5)
                .addGroup(pnlDetailsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(spnMax, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(spnDeadline, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)))
        );

        pnlLocation.setBackground(new java.awt.Color(255, 255, 255));

        btnGps.setText("Vị trí của tôi");
        btnGps.setForeground(new java.awt.Color(7, 111, 101));
        btnGps.setBackground(new java.awt.Color(255, 255, 255));
        btnGps.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnGps.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/gps-t.png"))); // NOI18N
        btnGps.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnGpsActionPerformed(evt);
            }
        });

        txtPlace.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtPlace.setForeground(new java.awt.Color(23, 47, 60));
        txtPlace.setToolTipText("Dán tọa độ, ví dụ 21.028, 105.852 rồi nhấn Enter");

        btnClear.setText("Bỏ chọn");
        btnClear.setForeground(new java.awt.Color(7, 111, 101));
        btnClear.setBackground(new java.awt.Color(255, 255, 255));
        btnClear.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClear.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnClearActionPerformed(evt);
            }
        });

        lblMap.setText("Bản đồ vị trí");
        lblMap.setForeground(new java.awt.Color(7, 111, 101));
        lblMap.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N
        lblMap.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/pin-t.png"))); // NOI18N
        lblMap.setOpaque(true);
        lblMap.setBackground(new java.awt.Color(231, 240, 239));
        lblMap.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblMap.setToolTipText("Bấm chọn vị trí, kéo để di chuyển, lăn chuột để thu phóng");

        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setText("Bấm bản đồ để chọn nơi làm việc. Vị trí sẽ được làm tròn khoảng 100 m.");

        btnZoomOut.setText("−");
        btnZoomOut.setForeground(new java.awt.Color(7, 111, 101));
        btnZoomOut.setBackground(new java.awt.Color(255, 255, 255));
        btnZoomOut.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnZoomOut.setToolTipText("Thu nhỏ");
        btnZoomOut.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnZoomOutActionPerformed(evt);
            }
        });

        btnZoomIn.setText("+");
        btnZoomIn.setForeground(new java.awt.Color(7, 111, 101));
        btnZoomIn.setBackground(new java.awt.Color(255, 255, 255));
        btnZoomIn.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnZoomIn.setToolTipText("Phóng to");
        btnZoomIn.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnZoomInActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlLocationLayout = new javax.swing.GroupLayout(pnlLocation);
        pnlLocation.setLayout(pnlLocationLayout);
        pnlLocationLayout.setHorizontalGroup(
            pnlLocationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlLocationLayout.createSequentialGroup()
                .addComponent(btnGps)
                .addGap(6, 6, 6)
                .addComponent(txtPlace, 80, 170, Short.MAX_VALUE)
                .addGap(6, 6, 6)
                .addComponent(btnClear))
            .addComponent(lblMap, 260, 465, Short.MAX_VALUE)
            .addGroup(pnlLocationLayout.createSequentialGroup()
                .addComponent(lblHint, 0, 355, Short.MAX_VALUE)
                .addGap(5, 5, 5)
                .addComponent(btnZoomOut, javax.swing.GroupLayout.PREFERRED_SIZE, 57, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(5, 5, 5)
                .addComponent(btnZoomIn, javax.swing.GroupLayout.PREFERRED_SIZE, 57, javax.swing.GroupLayout.PREFERRED_SIZE))
        );
        pnlLocationLayout.setVerticalGroup(
            pnlLocationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlLocationLayout.createSequentialGroup()
                .addGroup(pnlLocationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnGps, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(txtPlace, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClear, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6, 6, 6)
                .addComponent(lblMap, 115, 310, Short.MAX_VALUE)
                .addGap(6, 6, 6)
                .addGroup(pnlLocationLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblHint)
                    .addComponent(btnZoomOut, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnZoomIn, javax.swing.GroupLayout.PREFERRED_SIZE, 32, javax.swing.GroupLayout.PREFERRED_SIZE)))
        );

        budget.setText("Đang kiểm tra số dư…");
        budget.setForeground(new java.awt.Color(83, 104, 118));
        budget.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setBackground(new java.awt.Color(255, 255, 255));
        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.setText("Hủy");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setBackground(new java.awt.Color(8, 126, 115));
        btnSave.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSave.setText("Đăng nhu cầu");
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
                    .addComponent(lblTitle)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(pnlDetails, 380, 510, Short.MAX_VALUE)
                        .addGap(12, 12, 12)
                        .addComponent(pnlLocation, 372, 490, Short.MAX_VALUE))
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(budget, 180, 345, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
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
                .addGap(12, 12, 12)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(pnlDetails, 380, 432, Short.MAX_VALUE)
                    .addComponent(pnlLocation, 380, 432, Short.MAX_VALUE))
                .addGap(12, 12, 12)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(budget)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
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

    private void cboModeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboModeActionPerformed
        boolean offline = Ui.code(cboMode).equals("OFFLINE");
        pnlLocation.setVisible(offline);
        pack();
        Ui.place(this,getOwner());
    }//GEN-LAST:event_cboModeActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        LocationPoint point;
        try {
            point=Ui.code(cboMode).equals("OFFLINE")?picker.value():null;
            spnPrice.commitEdit(); spnMax.commitEdit(); spnDeadline.commitEdit();
        } catch (IllegalArgumentException ex) { Ui.info(this,ex.getMessage());return; }
        catch (java.text.ParseException ex) { Ui.info(this,"Kiểm tra lại giá, số đơn và hạn nộp.");return; }
        budget();
        if(!btnSave.isEnabled())return;
        var body = Api.body("title", txtTitle.getText(), "description", txtDescription.getText(), "skillCode", Ui.code(cboSkill), "workMode", Ui.code(cboMode), "requiredLevel", Integer.valueOf(Ui.code(cboLevel)),
                "price", Ui.number(spnPrice), "maxApplicants", Ui.number(spnMax), "deadline", Ui.instant(spnDeadline).toString(),
                "latitude",point==null?null:point.publicLat(), "longitude",point==null?null:point.publicLng());
        Ui.act(this, () -> {
            if (job == null) api.post("/jobs", body);
            else api.patch("/jobs/" + job.get("id").asText() + "?revision=" + job.get("revision").asText(), body);
        }, () -> {saved=true;dispose();});
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnGpsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnGpsActionPerformed
        picker.locate();
    }//GEN-LAST:event_btnGpsActionPerformed

    private void btnClearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnClearActionPerformed
        picker.select(null,"");
    }//GEN-LAST:event_btnClearActionPerformed

    private void btnZoomInActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnZoomInActionPerformed
        picker.map.zoom(1);
    }//GEN-LAST:event_btnZoomInActionPerformed

    private void btnZoomOutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnZoomOutActionPerformed
        picker.map.zoom(-1);
    }//GEN-LAST:event_btnZoomOutActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClear;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnGps;
    private javax.swing.JButton btnSave;
    private javax.swing.JButton btnZoomIn;
    private javax.swing.JButton btnZoomOut;
    private javax.swing.JLabel budget;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboLevel;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboMode;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboSkill;
    private javax.swing.JLabel lblDeadline;
    private javax.swing.JLabel lblDescription;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblLevel;
    private javax.swing.JLabel lblMap;
    private javax.swing.JLabel lblMax;
    private javax.swing.JLabel lblMode;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblPrice;
    private javax.swing.JLabel lblSkill;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JPanel pnlDetails;
    private javax.swing.JPanel pnlLocation;
    private javax.swing.JScrollPane scrDescription;
    private javax.swing.JSpinner spnDeadline;
    private javax.swing.JSpinner spnMax;
    private javax.swing.JSpinner spnPrice;
    private javax.swing.JTextArea txtDescription;
    private javax.swing.JTextField txtPlace;
    private javax.swing.JTextField txtTitle;
    // End of variables declaration//GEN-END:variables
}
