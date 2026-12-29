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
    private final String prefix;
    private vn.edu.timebank.desktop.BrowserInput<String> reader;

    public CodeForm(Component owner, Api api, String contract, boolean checkIn, boolean create) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        String step = checkIn ? "check-in" : "check-out";
        path = "/contracts/" + contract + "/" + step + "/otp";
        prefix = "TB1|" + contract + "|" + step + "|";
        initComponents();
        btnScan.setVisible(!create);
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
            lblQr.setIcon(new javax.swing.ImageIcon(qr(prefix + code)));
        });
    }

    private void stopReader() {
        if(reader!=null) {
            var previous=reader;
            reader=null;
            previous.close();
        }
        btnScan.setText("Quét QR hoặc chọn ảnh");
    }

    @Override public void dispose(){
        if(reader!=null) stopReader();
        super.dispose();
    }

    private void scan() {
        if(reader!=null){stopReader();return;}
        try {
            var session=vn.edu.timebank.desktop.BrowserInput.qr(prefix);
            reader=session;
            btnScan.setText("Dừng quét");
            session.result().whenComplete((code,error)->javax.swing.SwingUtilities.invokeLater(()->{
                if(reader!=session)return;
                stopReader();
                if(error==null){
                    txtCode.setText(code);
                    lblHint.setText("Đã đọc QR. Kiểm tra thông tin rồi bấm Xác nhận.");
                } else lblHint.setText("Đã dừng quét. Hãy thử lại hoặc nhập mã.");
            }));
            Ui.quiet(()->{session.browse();return true;},ok->{},session.result()::completeExceptionally);
        } catch (java.io.IOException e) {Ui.info(this,"Không mở được trình quét. Bạn vẫn có thể nhập mã.");}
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

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblHint = new javax.swing.JLabel();
        lblQr = new javax.swing.JLabel();
        lblCode = new javax.swing.JLabel();
        txtCode = new javax.swing.JTextField();
        btnScan = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();
        btnSend = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Mã xác nhận");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setText("Xác nhận buổi hẹn");

        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setText("Quét mã QR hoặc nhập mã xác nhận gồm 6 chữ số.");

        lblQr.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblQr.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(203, 213, 225)));
        lblQr.setForeground(new java.awt.Color(23, 47, 60));
        lblQr.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        lblCode.setForeground(new java.awt.Color(23, 47, 60));
        lblCode.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblCode.setText("Mã xác nhận");

        txtCode.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtCode.setForeground(new java.awt.Color(23, 47, 60));

        btnScan.setText("Quét QR hoặc chọn ảnh");
        btnScan.setForeground(new java.awt.Color(7, 111, 101));
        btnScan.setBackground(new java.awt.Color(255, 255, 255));
        btnScan.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnScan.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/open-t.png"))); // NOI18N
        btnScan.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnScanActionPerformed(evt);
            }
        });

        btnClose.setText("Đóng");
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setBackground(new java.awt.Color(255, 255, 255));
        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnSend.setText("Xác nhận");
        btnSend.setForeground(new java.awt.Color(255, 255, 255));
        btnSend.setBackground(new java.awt.Color(8, 126, 115));
        btnSend.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSend.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/send-w.png"))); // NOI18N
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
                    .addComponent(lblTitle, 0, 490, Short.MAX_VALUE)
                    .addComponent(lblHint, 0, 490, Short.MAX_VALUE)
                    .addComponent(lblQr, 240, 490, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(lblCode)
                        .addGap(9, 9, 9)
                        .addComponent(txtCode, 115, 330, Short.MAX_VALUE))
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnScan)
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
                .addGap(12, 12, 12)
                .addComponent(lblHint)
                .addGap(12, 12, 12)
                .addComponent(lblQr, javax.swing.GroupLayout.PREFERRED_SIZE, 250, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblCode)
                    .addComponent(txtCode, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnScan, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSend, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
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
        String raw=txtCode.getText().trim();
        String code=raw.startsWith(prefix)?raw.substring(prefix.length()):raw;
        if(!code.matches("[0-9]{6}")){
            Ui.info(this,"Mã phải gồm 6 chữ số và thuộc đúng hợp đồng, đúng mốc xác nhận.");
            return;
        }
        stopReader();
        Ui.run(this, () -> api.post(path + "/verify", Api.body("code", code)), r -> {
            if (r.get("accepted").asBoolean()) dispose();
            else Ui.info(this, "Mã không đúng hoặc đã hết hạn. Hãy xin mã mới.");
        });
    }//GEN-LAST:event_btnSendActionPerformed

    private void btnScanActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnScanActionPerformed
        scan();
    }//GEN-LAST:event_btnScanActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnScan;
    private javax.swing.JButton btnSend;
    private javax.swing.JLabel lblCode;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblQr;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JTextField txtCode;
    // End of variables declaration//GEN-END:variables
}
