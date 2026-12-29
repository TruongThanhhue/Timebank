package vn.edu.timebank.desktop.f13;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f03.ChatForm;

/** F13 · Người thuê đọc điều khoản rồi khóa TimeCoin. */
public class HoldForm extends javax.swing.JDialog {
    private final Api api;
    private final JsonNode escrow;

    public HoldForm(Component owner, Api api, JsonNode escrow) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.escrow = escrow;
        initComponents();
        lblTitle.setText("Ký quỹ " + escrow.get("amount").asText() + " TimeCoin");
        boolean ready = Api.parse(Ui.text(escrow.get("terms"))).has("Bắt đầu"); // chưa chốt giờ thì chưa ký quỹ được
        txtTerms.setText(Ui.terms(escrow.get("terms")) + (ready ? "" : "\nHai bên chưa chốt giờ làm. Hãy gửi và chấp nhận một đề xuất trong Tin nhắn trước."));
        btnHold.setEnabled(ready);
        btnChat.setVisible(!ready);
        Ui.place(this, owner);
        Ui.run(this, () -> api.get("/me/wallet"), w -> lblWallet.setText("Số dư " + w.get("balance").asText() + " TimeCoin, được âm tối đa " + w.get("creditLimit").asText()));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        scrTerms = new javax.swing.JScrollPane();
        txtTerms = new javax.swing.JTextArea();
        lblWallet = new javax.swing.JLabel();
        btnChat = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();
        btnHold = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Ký quỹ");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Ký quỹ");

        txtTerms.setColumns(20);
        txtTerms.setEditable(false);
        txtTerms.setLineWrap(true);
        txtTerms.setRows(4);
        txtTerms.setWrapStyleWord(true);
        txtTerms.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtTerms.setForeground(new java.awt.Color(23, 47, 60));
        scrTerms.setViewportView(txtTerms);

        lblWallet.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblWallet.setForeground(new java.awt.Color(23, 47, 60));
        lblWallet.setText("…");

        btnChat.setBackground(new java.awt.Color(255, 255, 255));
        btnChat.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnChat.setForeground(new java.awt.Color(7, 111, 101));
        btnChat.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/chat-t.png"))); // NOI18N
        btnChat.setText("Chốt giờ trong Tin nhắn");
        btnChat.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnChatActionPerformed(evt);
            }
        });

        btnClose.setBackground(new java.awt.Color(255, 255, 255));
        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        btnHold.setBackground(new java.awt.Color(8, 126, 115));
        btnHold.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnHold.setForeground(new java.awt.Color(255, 255, 255));
        btnHold.setText("Khóa TimeCoin");
        btnHold.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHoldActionPerformed(evt);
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
                    .addComponent(scrTerms, 0, 460, Short.MAX_VALUE)
                    .addComponent(lblWallet, 0, 460, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnChat)
                        .addGap(9, 9, 9)
                        .addComponent(btnClose)
                        .addGap(9, 9, 9)
                        .addComponent(btnHold)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(scrTerms, 0, 200, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addComponent(lblWallet)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnChat, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnHold, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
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

    private void btnChatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnChatActionPerformed
        MainForm.of(this).open(new ChatForm(api, escrow.get("submissionId").asText()));
    }//GEN-LAST:event_btnChatActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnHoldActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHoldActionPerformed
        // Gửi kèm mã băm của điều khoản đang hiện: điều khoản vừa đổi thì máy chủ từ chối.
        var body = Api.body("submissionId", escrow.get("submissionId").asText(), "termsHash", escrow.get("termsHash").asText());
        Ui.act(this, () -> api.post("/escrows", body), () -> {
            MainForm.of(this).refresh();
            dispose();
        });
    }//GEN-LAST:event_btnHoldActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnChat;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnHold;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblWallet;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrTerms;
    private javax.swing.JTextArea txtTerms;
    // End of variables declaration//GEN-END:variables
}
