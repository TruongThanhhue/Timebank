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
    private String fixedJob;
    public ReportCreateForm forJob(String id,String title) {
        fixedJob=id;
        Ui.choose(cboType,"jobId");
        cboType.setEnabled(false);txtFind.setText(title);txtFind.setEditable(false);
        btnFind.setEnabled(false);tblSubjects.setEnabled(false);
        tblSubjects.getParent().getParent().setVisible(false);
        return this;
    }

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

        pnlBody = new javax.swing.JPanel();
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

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Gửi tố cáo");

        lblType.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblType.setForeground(new java.awt.Color(23, 47, 60));
        lblType.setText("Tố cáo về");

        cboType.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboType.setForeground(new java.awt.Color(23, 47, 60));
        cboType.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboTypeActionPerformed(evt);
            }
        });

        lblFind.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblFind.setForeground(new java.awt.Color(23, 47, 60));
        lblFind.setText("Tìm hoặc dán mã thành viên");

        txtFind.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtFind.setForeground(new java.awt.Color(23, 47, 60));

        btnFind.setBackground(new java.awt.Color(255, 255, 255));
        btnFind.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnFind.setForeground(new java.awt.Color(7, 111, 101));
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
        tblSubjects.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblSubjects.setForeground(new java.awt.Color(23, 47, 60));
        tblSubjects.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblSubjects.setRowHeight(36);
        tblSubjects.setShowVerticalLines(false);
        tblSubjects.setFillsViewportHeight(true);
        tblSubjects.setGridColor(new java.awt.Color(223, 232, 235));
        tblSubjects.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblSubjects.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrSubjects.setViewportView(tblSubjects);

        lblCategory.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblCategory.setForeground(new java.awt.Color(23, 47, 60));
        lblCategory.setText("Loại vi phạm");

        cboCategory.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboCategory.setForeground(new java.awt.Color(23, 47, 60));

        lblReason.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblReason.setForeground(new java.awt.Color(23, 47, 60));
        lblReason.setText("Nội dung sự việc (10–1000 ký tự)");

        txtReason.setColumns(20);
        txtReason.setLineWrap(true);
        txtReason.setRows(4);
        txtReason.setWrapStyleWord(true);
        txtReason.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtReason.setForeground(new java.awt.Color(23, 47, 60));
        scrReason.setViewportView(txtReason);

        btnImage.setBackground(new java.awt.Color(255, 255, 255));
        btnImage.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnImage.setForeground(new java.awt.Color(7, 111, 101));
        btnImage.setText("Đính kèm ảnh");
        btnImage.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnImageActionPerformed(evt);
            }
        });

        lblImage.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblImage.setForeground(new java.awt.Color(23, 47, 60));
        lblImage.setText("Chưa có ảnh");

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Người bị tố cáo không xem được đơn. Muốn giữ tiền thì mở tranh chấp trong hợp đồng.");

        btnClose.setBackground(new java.awt.Color(255, 255, 255));
        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSend.setBackground(new java.awt.Color(8, 126, 115));
        btnSend.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSend.setForeground(new java.awt.Color(255, 255, 255));
        btnSend.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/send-w.png"))); // NOI18N
        btnSend.setText("Gửi tố cáo");
        btnSend.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSendActionPerformed(evt);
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
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblType)
                            .addComponent(lblFind))
                        .addGap(9, 9, 9)
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(cboType, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addGroup(pnlBodyLayout.createSequentialGroup()
                                .addComponent(txtFind, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                                .addGap(9, 9, 9)
                                .addComponent(btnFind))))
                    .addComponent(scrSubjects, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(lblCategory)
                        .addGap(9, 9, 9)
                        .addComponent(cboCategory, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addComponent(lblReason)
                    .addComponent(scrReason, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnImage)
                        .addGap(9, 9, 9)
                        .addComponent(lblImage))
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnClose)
                        .addGap(9, 9, 9)
                        .addComponent(btnSend)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblType)
                    .addComponent(cboType, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblFind)
                    .addComponent(txtFind, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnFind, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(scrSubjects, 0, 150, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCategory)
                    .addComponent(cboCategory, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(lblReason)
                .addGap(10, 10, 10)
                .addComponent(scrReason, javax.swing.GroupLayout.PREFERRED_SIZE, 90, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnImage, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblImage))
                .addGap(10, 10, 10)
                .addComponent(lblHint)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSend, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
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
        if (fixedJob!=null) {type="jobId";id=fixedJob;}
        else if (!type.equals("targetId")) {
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
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrReason;
    private javax.swing.JScrollPane scrSubjects;
    private javax.swing.JTable tblSubjects;
    private javax.swing.JTextField txtFind;
    private javax.swing.JTextArea txtReason;
    // End of variables declaration//GEN-END:variables
}
