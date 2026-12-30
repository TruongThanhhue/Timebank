package vn.edu.timebank.desktop.f07;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F07 · Chấm sao, chọn nhãn và viết nhận xét. */
public class RateForm extends javax.swing.JDialog {
    private final Api api;
    private final String contract;

    public RateForm(Component owner, Api api, JsonNode contract) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.contract = contract.get("contractId").asText();
        initComponents();
        lblTitle.setText("Đánh giá " + Ui.text(contract.get("partnerName")));
        Ui.options(cboStars, "5", "★★★★★ Rất hài lòng", "4", "★★★★ Tốt", "3", "★★★ Bình thường", "2", "★★ Chưa đạt yêu cầu", "1", "★ Rất tệ");
        Ui.place(this, owner);
        if (!cboStars.getFont().canDisplay('★'))
            cboStars.setFont(new java.awt.Font(java.awt.Font.DIALOG, java.awt.Font.PLAIN, cboStars.getFont().getSize()));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblStars = new javax.swing.JLabel();
        cboStars = new javax.swing.JComboBox<>();
        chkOnTime = new javax.swing.JCheckBox();
        chkQuality = new javax.swing.JCheckBox();
        chkKeen = new javax.swing.JCheckBox();
        chkClear = new javax.swing.JCheckBox();
        chkTrust = new javax.swing.JCheckBox();
        lblComment = new javax.swing.JLabel();
        scrComment = new javax.swing.JScrollPane();
        txtComment = new javax.swing.JTextArea();
        lblHint = new javax.swing.JLabel();
        btnClose = new javax.swing.JButton();
        btnSend = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Gửi đánh giá");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Gửi đánh giá");

        lblStars.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblStars.setForeground(new java.awt.Color(23, 47, 60));
        lblStars.setText("Số sao");

        cboStars.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboStars.setForeground(new java.awt.Color(23, 47, 60));

        chkOnTime.setBackground(new java.awt.Color(255, 255, 255));
        chkOnTime.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkOnTime.setForeground(new java.awt.Color(23, 47, 60));
        chkOnTime.setText("Đúng giờ");

        chkQuality.setBackground(new java.awt.Color(255, 255, 255));
        chkQuality.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkQuality.setForeground(new java.awt.Color(23, 47, 60));
        chkQuality.setText("Chất lượng tốt");

        chkKeen.setBackground(new java.awt.Color(255, 255, 255));
        chkKeen.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkKeen.setForeground(new java.awt.Color(23, 47, 60));
        chkKeen.setText("Nhiệt tình");

        chkClear.setBackground(new java.awt.Color(255, 255, 255));
        chkClear.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkClear.setForeground(new java.awt.Color(23, 47, 60));
        chkClear.setText("Giao tiếp rõ ràng");

        chkTrust.setBackground(new java.awt.Color(255, 255, 255));
        chkTrust.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkTrust.setForeground(new java.awt.Color(23, 47, 60));
        chkTrust.setText("Đáng tin cậy");

        lblComment.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblComment.setForeground(new java.awt.Color(23, 47, 60));
        lblComment.setText("Nhận xét (10–500 ký tự)");

        txtComment.setColumns(20);
        txtComment.setLineWrap(true);
        txtComment.setRows(4);
        txtComment.setWrapStyleWord(true);
        txtComment.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtComment.setForeground(new java.awt.Color(23, 47, 60));
        scrComment.setViewportView(txtComment);

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Gửi rồi không sửa được. Đối tác chỉ thấy khi họ cũng đánh giá hoặc hết hạn.");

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
        btnSend.setText("Gửi");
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
                        .addComponent(lblStars)
                        .addGap(9, 9, 9)
                        .addComponent(cboStars, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(chkOnTime)
                        .addGap(9, 9, 9)
                        .addComponent(chkQuality)
                        .addGap(9, 9, 9)
                        .addComponent(chkKeen)
                        .addGap(9, 9, 9)
                        .addComponent(chkClear)
                        .addGap(9, 9, 9)
                        .addComponent(chkTrust))
                    .addComponent(lblComment)
                    .addComponent(scrComment, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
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
                    .addComponent(lblStars)
                    .addComponent(cboStars, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(chkOnTime)
                    .addComponent(chkQuality)
                    .addComponent(chkKeen)
                    .addComponent(chkClear)
                    .addComponent(chkTrust))
                .addGap(10, 10, 10)
                .addComponent(lblComment)
                .addGap(10, 10, 10)
                .addComponent(scrComment, 0, 120, Short.MAX_VALUE)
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

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSendActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSendActionPerformed
        var tags = new ArrayList<String>();
        for (var box : List.of(chkOnTime, chkQuality, chkKeen, chkClear, chkTrust)) if (box.isSelected()) tags.add(box.getText());
        var body = Api.body("stars", Integer.parseInt(Ui.code(cboStars)), "tags", tags, "comment", txtComment.getText());
        Ui.act(this, () -> api.post("/contracts/" + contract + "/rating", body), this::dispose);
    }//GEN-LAST:event_btnSendActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSend;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboStars;
    private javax.swing.JCheckBox chkClear;
    private javax.swing.JCheckBox chkKeen;
    private javax.swing.JCheckBox chkOnTime;
    private javax.swing.JCheckBox chkQuality;
    private javax.swing.JCheckBox chkTrust;
    private javax.swing.JLabel lblComment;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblStars;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrComment;
    private javax.swing.JTextArea txtComment;
    // End of variables declaration//GEN-END:variables
}
