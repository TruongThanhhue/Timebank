package vn.edu.timebank.desktop.f14;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.qrcode.QRCodeWriter;
import java.awt.Component;
import java.awt.image.BufferedImage;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F14 · Check-in, check-out: người thuê tạo mã kèm QR, người làm nhập mã. */
public class CodeForm extends javax.swing.JDialog {
    private final Api api;
    private final String path;

    public CodeForm(Component owner, Api api, String contract, boolean checkIn, boolean create) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        String step = checkIn ? "check-in" : "check-out";
        path = "/contracts/" + contract + "/" + step + "/otp";
        initComponents();
        lblTitle.setText(checkIn ? "Check-in" : "Check-out");
        lblHint.setText(create ? "Đưa mã hoặc QR này cho người làm. Mã dùng một lần và sớm hết hạn." : "Nhập mã người thuê đưa cho bạn, hoặc dán nội dung mã QR.");
        lblQr.setVisible(create);
        btnSend.setVisible(!create);
        txtCode.setEditable(!create);
        pack();
        Ui.place(this, owner);
        if (create) Ui.run(this, () -> api.post(path, null), r -> {
            String code = r.get("code").asText();
            txtCode.setText(code);
            lblQr.setIcon(new javax.swing.ImageIcon(qr("TB1|" + contract + "|" + step + "|" + code)));
        });
    }

    private static BufferedImage qr(String text) {
        try {
            var dots = new QRCodeWriter().encode(text, BarcodeFormat.QR_CODE, 236, 236);
            var image = new BufferedImage(236, 236, BufferedImage.TYPE_INT_RGB);
            for (int x = 0; x < 236; x++) for (int y = 0; y < 236; y++) image.setRGB(x, y, dots.get(x, y) ? 0 : 0xffffff);
            return image;
        } catch (com.google.zxing.WriterException e) { throw new IllegalStateException(e); }
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        lblQr = new javax.swing.JLabel();
        lblCode = new javax.swing.JLabel();
        txtCode = new javax.swing.JTextField();
        btnClose = new javax.swing.JButton();
        btnSend = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Mã xác nhận");

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Mã xác nhận");

        lblHint.setText("…");

        lblQr.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(203, 213, 225)));
        lblQr.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        lblCode.setText("Mã");

        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSend.setBackground(new java.awt.Color(15, 118, 110));
        btnSend.setForeground(new java.awt.Color(255, 255, 255));
        btnSend.setText("Xác nhận");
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
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(lblQr, 0, 240, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblCode)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtCode, 0, 300, Short.MAX_VALUE))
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
                .addComponent(lblHint)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblQr, javax.swing.GroupLayout.PREFERRED_SIZE, 240, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCode)
                    .addComponent(txtCode, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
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
        String code = txtCode.getText().trim().replaceAll(".*\\|", ""); // dán cả nội dung QR cũng được
        Ui.run(this, () -> api.post(path + "/verify", Api.body("code", code)), r -> {
            if (r.get("accepted").asBoolean()) dispose();
            else Ui.info(this, "Mã không đúng hoặc đã hết hạn. Hãy xin mã mới.");
        });
    }//GEN-LAST:event_btnSendActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnSend;
    private javax.swing.JLabel lblCode;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblQr;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JTextField txtCode;
    // End of variables declaration//GEN-END:variables
}
