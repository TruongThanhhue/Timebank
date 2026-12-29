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
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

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

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Gửi đánh giá");

        lblStars.setText("Số sao");

        chkOnTime.setText("Đúng giờ");

        chkQuality.setText("Chất lượng tốt");

        chkKeen.setText("Nhiệt tình");

        chkClear.setText("Giao tiếp rõ ràng");

        chkTrust.setText("Đáng tin cậy");

        lblComment.setText("Nhận xét (10–500 ký tự)");

        txtComment.setColumns(20);
        txtComment.setLineWrap(true);
        txtComment.setRows(4);
        txtComment.setWrapStyleWord(true);
        scrComment.setViewportView(txtComment);

        lblHint.setForeground(new java.awt.Color(100, 116, 139));
        lblHint.setText("Gửi rồi không sửa được. Đối tác chỉ thấy khi họ cũng đánh giá hoặc hết hạn.");

        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSend.setBackground(new java.awt.Color(15, 118, 110));
        btnSend.setForeground(new java.awt.Color(255, 255, 255));
        btnSend.setText("Gửi");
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
                        .addComponent(lblStars)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboStars, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(chkOnTime)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(chkQuality)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(chkKeen)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(chkClear)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(chkTrust))
                    .addComponent(lblComment)
                    .addComponent(scrComment, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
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
                    .addComponent(lblStars)
                    .addComponent(cboStars, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(chkOnTime)
                    .addComponent(chkQuality)
                    .addComponent(chkKeen)
                    .addComponent(chkClear)
                    .addComponent(chkTrust))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblComment)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrComment, 0, 120, Short.MAX_VALUE)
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
    private javax.swing.JScrollPane scrComment;
    private javax.swing.JTextArea txtComment;
    // End of variables declaration//GEN-END:variables
}
