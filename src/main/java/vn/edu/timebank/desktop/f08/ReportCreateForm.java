package vn.edu.timebank.desktop.f08;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.io.File;
import java.util.Map;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F08 · Gửi tố cáo về một tin, lịch hẹn, hợp đồng hoặc thành viên. */
public class ReportCreateForm extends javax.swing.JDialog {
    private final Api api;
    private File image;

    /** member: tố cáo sẵn một thành viên, null thì tự tìm. */
    public ReportCreateForm(Component owner, Api api, String member) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        initComponents();
        Ui.options(cboCategory, "NO_SHOW", "Vắng mặt theo lịch hẹn", "HARASSMENT", "Quấy rối, xúc phạm", "FRAUD", "Gian lận", "PAYMENT_DISPUTE", "Vấn đề thanh toán",
                "MISREPRESENTATION", "Thông tin sai lệch", "OTHER", "Vi phạm khác");
        Ui.options(cboType, "jobId", "Tin việc làm", "bookingId", "Lịch hẹn", "contractId", "Hợp đồng", "targetId", "Thành viên");
        if (member != null) {
            Ui.choose(cboType, "targetId");
            txtFind.setText(member);
        }
        Ui.place(this, owner);
    }

    private void find() {
        String type = Ui.code(cboType), query = Api.query("type", type, "q", txtFind.getText().trim());
        if (type.isEmpty() || type.equals("targetId")) { Ui.fill(tblSubjects, Api.parse("[]"), r -> null); return; }
        Ui.run(this, () -> api.get("/disputes/subjects" + query), rows -> Ui.fill(tblSubjects, rows, r -> new Object[]{Ui.text(r.get("title")), Ui.text(r.get("name")), Ui.time(r.get("stamp"))}));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblType = new javax.swing.JLabel();
        cboType = new javax.swing.JComboBox<>();
        lblFind = new javax.swing.JLabel();
        txtFind = new javax.swing.JTextField();
        btnFind = new javax.swing.JButton();
        scrSubjects = new javax.swing.JScrollPane();
        tblSubjects = new javax.swing.JTable();
        lblCategory = new javax.swing.JLabel();
        cboCategory = new javax.swing.JComboBox<>();
        lblReason = new javax.swing.JLabel();
        scrReason = new javax.swing.JScrollPane();
        txtReason = new javax.swing.JTextArea();
        btnImage = new javax.swing.JButton();
        lblImage = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        btnClose = new javax.swing.JButton();
        btnSend = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Gửi tố cáo");

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Gửi tố cáo");

        lblType.setText("Tố cáo về");

        cboType.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboTypeActionPerformed(evt);
            }
        });

        lblFind.setText("Tìm hoặc dán mã thành viên");

        btnFind.setText("Tìm");
        btnFind.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFindActionPerformed(evt);
            }
        });

        tblSubjects.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Tiêu đề", "Thành viên", "Lúc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblSubjects.setRowHeight(26);
        tblSubjects.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrSubjects.setViewportView(tblSubjects);

        lblCategory.setText("Loại vi phạm");

        lblReason.setText("Nội dung sự việc (10–1000 ký tự)");

        txtReason.setColumns(20);
        txtReason.setLineWrap(true);
        txtReason.setRows(4);
        txtReason.setWrapStyleWord(true);
        scrReason.setViewportView(txtReason);

        btnImage.setText("Đính kèm ảnh");
        btnImage.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnImageActionPerformed(evt);
            }
        });

        lblImage.setText("Chưa có ảnh");

        lblHint.setForeground(new java.awt.Color(100, 116, 139));
        lblHint.setText("Người bị tố cáo không xem được đơn. Muốn giữ tiền thì mở tranh chấp trong hợp đồng.");

        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSend.setBackground(new java.awt.Color(15, 118, 110));
        btnSend.setForeground(new java.awt.Color(255, 255, 255));
        btnSend.setText("Gửi tố cáo");
        btnSend.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSendActionPerformed(evt);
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
                            .addComponent(lblType)
                            .addComponent(lblFind))
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cboType, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(layout.createSequentialGroup()
                                .addComponent(txtFind, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                                .addComponent(btnFind))))
                    .addComponent(scrSubjects, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblCategory)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboCategory, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addComponent(lblReason)
                    .addComponent(scrReason, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnImage)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblImage))
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnClose)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnSend)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblType)
                    .addComponent(cboType, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblFind)
                    .addComponent(txtFind, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnFind))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrSubjects, 0, 150, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCategory)
                    .addComponent(cboCategory, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblReason)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrReason, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnImage)
                    .addComponent(lblImage))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblHint)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnClose)
                    .addComponent(btnSend))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void cboTypeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboTypeActionPerformed
        find();
    }//GEN-LAST:event_cboTypeActionPerformed

    private void btnFindActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFindActionPerformed
        find();
    }//GEN-LAST:event_btnFindActionPerformed

    private void btnImageActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnImageActionPerformed
        image = Ui.chooseFile(this, "Ảnh PNG, JPG", "png", "jpg", "jpeg");
        lblImage.setText(image == null ? "Chưa có ảnh" : image.getName());
    }//GEN-LAST:event_btnImageActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSendActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSendActionPerformed
        String type = Ui.code(cboType), id = txtFind.getText().trim().replaceAll(".*#member=", ""); // dán cả liên kết hồ sơ cũng được
        if (!type.equals("targetId")) {
            JsonNode subject = Ui.need(tblSubjects);
            if (subject == null) return;
            id = subject.get("id").asText();
        }
        var entry = Api.body(type, id, "category", Ui.code(cboCategory), "reason", txtReason.getText());
        Ui.act(this, () -> {
            if (image == null) api.post("/disputes", entry);
            else api.upload("/disputes", Map.of("entry", entry), "image", image);
        }, () -> {
            Ui.info(this, "Đã gửi tố cáo.");
            dispose();
        });
    }//GEN-LAST:event_btnSendActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnFind;
    private javax.swing.JButton btnImage;
    private javax.swing.JButton btnSend;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboCategory;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboType;
    private javax.swing.JLabel lblCategory;
    private javax.swing.JLabel lblFind;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblImage;
    private javax.swing.JLabel lblReason;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblType;
    private javax.swing.JScrollPane scrReason;
    private javax.swing.JScrollPane scrSubjects;
    private javax.swing.JTable tblSubjects;
    private javax.swing.JTextField txtFind;
    private javax.swing.JTextArea txtReason;
    // End of variables declaration//GEN-END:variables
}
