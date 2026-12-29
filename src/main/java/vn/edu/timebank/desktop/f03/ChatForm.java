package vn.edu.timebank.desktop.f03;

import com.fasterxml.jackson.databind.JsonNode;
import javax.swing.Timer;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f09.MemberForm;

/** F03 · Đàm phán qua chat: nhắn tin, ra giá, chốt giá. Tự tải lại mỗi 3 giây. */
public class ChatForm extends javax.swing.JPanel {
    private final Api api;
    private final Timer timer = new Timer(3000, e -> load());
    private String room, shown = "";
    private JsonNode current, messages;

    /** room: phòng mở sẵn, null thì để người dùng tự chọn. */
    public ChatForm(Api api, String room) {
        this.api = api;
        this.room = room;
        initComponents();
        Ui.onSelect(tblRooms, r -> {
            if (r.get("id").asText().equals(this.room)) return;
            this.room = r.get("id").asText();
            load();
        });
        txtMessage.addActionListener(e -> btnSend.doClick());
        load();
        timer.start();
    }
    @Override public void removeNotify() { // chuyển sang form khác thì ngừng tự tải
        timer.stop();
        super.removeNotify();
    }

    private void load() {
        String id = room;
        Ui.quiet(() -> new JsonNode[]{api.get("/negotiations"), id == null ? null : api.get("/negotiations/" + id + "/messages")}, r -> {
            if (!java.util.Objects.equals(id, room)) return; // vừa đổi phòng, bỏ kết quả cũ
            Ui.fill(tblRooms, r[0], x -> new Object[]{Ui.text(x.get("partnerName")), Ui.text(x.get("jobTitle"))});
            current = null;
            for (int i = 0; i < r[0].size(); i++) if (r[0].get(i).get("id").asText().equals(id)) {
                current = r[0].get(i);
                tblRooms.setRowSelectionInterval(i, i);
            }
            messages = r[1];
            draw();
        }, error -> lblRoom.setText(error.getMessage()));
    }

    private void draw() {
        boolean open = current != null && current.get("open").asBoolean(), canOffer = current != null && current.get("canOffer").asBoolean();
        for (var c : new java.awt.Component[]{txtMessage, btnSend, btnProfile}) c.setEnabled(open);
        btnOffer.setEnabled(canOffer);
        btnMember.setEnabled(current != null);
        btnAccept.setEnabled(canOffer && offer() != null);
        btnCv.setEnabled(false);
        if (current == null) return;
        lblRoom.setText((current.get("employer").asBoolean() ? "Bạn thuê " : "Bạn làm cho ") + Ui.text(current.get("partnerName"))
                + (Ui.blank(current.get("agreedPrice")) ? " · giá đăng " + current.get("jobPrice").asText() + " TimeCoin" : " · đã chốt " + current.get("agreedHours").asText() + " giờ, " + current.get("agreedPrice").asText() + " TimeCoin, bắt đầu " + Ui.time(current.get("agreedStartsAt"))));
        var html = new StringBuilder("<html><body style='font-family:Segoe UI'>");
        html.append(line(current.get("employer").asBoolean(), Ui.text(current.get("letter")), "Lời ứng tuyển · " + Ui.time(current.get("appliedAt"))));
        for (JsonNode m : messages) {
            boolean partner = !api.isMe(m.get("senderId"));
            if (partner && m.get("cv").asBoolean()) btnCv.setEnabled(true);
            html.append(line(partner, Ui.text(m.get("text")), Ui.time(m.get("sentAt")) + (Ui.blank(m.get("status")) ? "" : " · " + Ui.vi(m.get("status")))));
        }
        if (html.toString().equals(shown)) return; // không có gì mới thì giữ nguyên chỗ đang cuộn
        shown = html.toString();
        txtMessages.setText(shown);
        txtMessages.setCaretPosition(txtMessages.getDocument().getLength());
    }
    private String line(boolean partner, String text, String note) {
        return "<p align='" + (partner ? "left" : "right") + "'><b>" + (partner ? Ui.html(Ui.text(current.get("partnerName"))) : "Bạn") + "</b><br>" + Ui.html(text) + "<br><font color='#64748b' size='2'>" + note + "</font></p>";
    }
    /** Đề xuất mới nhất của đối tác còn chờ trả lời, hoặc null. */
    private JsonNode offer() {
        JsonNode found = null;
        for (JsonNode m : messages) if (Ui.text(m.get("status")).equals("PENDING") && !api.isMe(m.get("senderId"))) found = m;
        return found;
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlRooms = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        scrRooms = new javax.swing.JScrollPane();
        tblRooms = new javax.swing.JTable();
        pnlThread = new javax.swing.JPanel();
        lblRoom = new javax.swing.JLabel();
        btnMember = new javax.swing.JButton();
        scrMessages = new javax.swing.JScrollPane();
        txtMessages = new javax.swing.JEditorPane();
        btnOffer = new javax.swing.JButton();
        btnAccept = new javax.swing.JButton();
        btnProfile = new javax.swing.JButton();
        btnCv = new javax.swing.JButton();
        txtMessage = new javax.swing.JTextField();
        btnSend = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        pnlRooms.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setText("Tin nhắn");
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N

        tblRooms.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Đối tác", "Công việc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblRooms.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblRooms.setForeground(new java.awt.Color(23, 47, 60));
        tblRooms.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblRooms.setRowHeight(36);
        tblRooms.setShowVerticalLines(false);
        tblRooms.setFillsViewportHeight(true);
        tblRooms.setGridColor(new java.awt.Color(223, 232, 235));
        tblRooms.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblRooms.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrRooms.setViewportView(tblRooms);

        javax.swing.GroupLayout pnlRoomsLayout = new javax.swing.GroupLayout(pnlRooms);
        pnlRooms.setLayout(pnlRoomsLayout);
        pnlRoomsLayout.setHorizontalGroup(
            pnlRoomsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblTitle, 0, 214, Short.MAX_VALUE)
            .addComponent(scrRooms, 0, 214, Short.MAX_VALUE)
        );
        pnlRoomsLayout.setVerticalGroup(
            pnlRoomsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlRoomsLayout.createSequentialGroup()
                .addComponent(lblTitle, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addComponent(scrRooms, 120, 360, Short.MAX_VALUE))
        );

        pnlThread.setBackground(new java.awt.Color(255, 255, 255));

        lblRoom.setText("Chọn một cuộc trao đổi bên trái");
        lblRoom.setForeground(new java.awt.Color(23, 47, 60));
        lblRoom.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        btnMember.setText("Hồ sơ đối tác");
        btnMember.setForeground(new java.awt.Color(7, 111, 101));
        btnMember.setBackground(new java.awt.Color(255, 255, 255));
        btnMember.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnMember.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMemberActionPerformed(evt);
            }
        });

        txtMessages.setEditable(false);
        txtMessages.setContentType("text/html"); // NOI18N
        txtMessages.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtMessages.setForeground(new java.awt.Color(23, 47, 60));
        scrMessages.setViewportView(txtMessages);

        btnOffer.setText("Đề xuất giá, giờ");
        btnOffer.setForeground(new java.awt.Color(7, 111, 101));
        btnOffer.setBackground(new java.awt.Color(255, 255, 255));
        btnOffer.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOffer.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOfferActionPerformed(evt);
            }
        });

        btnAccept.setText("Chấp nhận đề xuất");
        btnAccept.setForeground(new java.awt.Color(255, 255, 255));
        btnAccept.setBackground(new java.awt.Color(8, 126, 115));
        btnAccept.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAccept.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAcceptActionPerformed(evt);
            }
        });

        btnProfile.setText("Gửi CV, kỹ năng");
        btnProfile.setForeground(new java.awt.Color(7, 111, 101));
        btnProfile.setBackground(new java.awt.Color(255, 255, 255));
        btnProfile.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnProfile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/user-t.png"))); // NOI18N
        btnProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProfileActionPerformed(evt);
            }
        });

        btnCv.setText("Tải CV");
        btnCv.setForeground(new java.awt.Color(7, 111, 101));
        btnCv.setBackground(new java.awt.Color(255, 255, 255));
        btnCv.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCv.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCvActionPerformed(evt);
            }
        });

        txtMessage.setToolTipText("Tối đa 1000 ký tự, Enter để gửi");
        txtMessage.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtMessage.setForeground(new java.awt.Color(23, 47, 60));

        btnSend.setText("Gửi");
        btnSend.setForeground(new java.awt.Color(255, 255, 255));
        btnSend.setBackground(new java.awt.Color(8, 126, 115));
        btnSend.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSend.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/send-w.png"))); // NOI18N
        btnSend.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSendActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlThreadLayout = new javax.swing.GroupLayout(pnlThread);
        pnlThread.setLayout(pnlThreadLayout);
        pnlThreadLayout.setHorizontalGroup(
            pnlThreadLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlThreadLayout.createSequentialGroup()
                .addComponent(lblRoom, 202, 562, Short.MAX_VALUE)
                .addGap(9, 9, 9)
                .addComponent(btnMember))
            .addComponent(scrMessages, 0, 570, Short.MAX_VALUE)
            .addGroup(pnlThreadLayout.createSequentialGroup()
                .addComponent(btnOffer)
                .addGap(5, 5, 5)
                .addComponent(btnAccept)
                .addGap(5, 5, 5)
                .addComponent(btnProfile)
                .addGap(5, 5, 5)
                .addComponent(btnCv))
            .addGroup(pnlThreadLayout.createSequentialGroup()
                .addComponent(txtMessage, 0, 400, Short.MAX_VALUE)
                .addGap(9, 9, 9)
                .addComponent(btnSend))
        );
        pnlThreadLayout.setVerticalGroup(
            pnlThreadLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlThreadLayout.createSequentialGroup()
                .addGroup(pnlThreadLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblRoom)
                    .addComponent(btnMember, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(scrMessages, 100, 270, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlThreadLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnOffer, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnAccept, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnProfile, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCv, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlThreadLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(txtMessage, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSend, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(pnlRooms, 160, 218, Short.MAX_VALUE)
                        .addGap(14, 14, 14)
                        .addComponent(pnlThread, 560, 599, Short.MAX_VALUE)))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(pnlRooms, 269, 434, Short.MAX_VALUE)
                    .addComponent(pnlThread, 269, 434, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnSendActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSendActionPerformed
        String text = txtMessage.getText().trim(), id = room;
        if (text.isEmpty()) return;
        Ui.act(this, () -> api.post("/negotiations/" + id + "/messages", Api.body("text", text)), () -> {
            txtMessage.setText("");
            load();
        });
    }//GEN-LAST:event_btnSendActionPerformed

    private void btnOfferActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOfferActionPerformed
        new OfferForm(this, api, current).setVisible(true);
        load();
    }//GEN-LAST:event_btnOfferActionPerformed

    private void btnAcceptActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAcceptActionPerformed
        JsonNode offer = offer();
        String id = room;
        if (offer == null || !Ui.ask(this, "Chốt " + offer.get("hours").asText() + " giờ với giá " + offer.get("price").asText() + " TimeCoin, bắt đầu " + Ui.time(offer.get("startsAt")) + "?")) return;
        Ui.act(this, () -> api.post("/negotiations/" + id + "/offers/" + offer.get("id").asText() + "/accept", null), this::load);
    }//GEN-LAST:event_btnAcceptActionPerformed

    private void btnProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnProfileActionPerformed
        String id = room;
        Ui.act(this, () -> api.post("/negotiations/" + id + "/profile", null), this::load);
    }//GEN-LAST:event_btnProfileActionPerformed

    private void btnCvActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCvActionPerformed
        String path = "/negotiations/" + room + "/cv/" + current.get("partnerId").asText();
        Ui.run(this, () -> api.bytes(path), file -> Ui.saveFile(this, "cv.pdf", file));
    }//GEN-LAST:event_btnCvActionPerformed

    private void btnMemberActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMemberActionPerformed
        new MemberForm(this, api, current.get("partnerId").asText()).setVisible(true);
    }//GEN-LAST:event_btnMemberActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAccept;
    private javax.swing.JButton btnCv;
    private javax.swing.JButton btnMember;
    private javax.swing.JButton btnOffer;
    private javax.swing.JButton btnProfile;
    private javax.swing.JButton btnSend;
    private javax.swing.JLabel lblRoom;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlRooms;
    private javax.swing.JPanel pnlThread;
    private javax.swing.JScrollPane scrMessages;
    private javax.swing.JScrollPane scrRooms;
    private javax.swing.JTable tblRooms;
    private javax.swing.JTextField txtMessage;
    private javax.swing.JEditorPane txtMessages;
    // End of variables declaration//GEN-END:variables
}
