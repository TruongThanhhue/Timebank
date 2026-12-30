package vn.edu.timebank.desktop.f03;

import com.fasterxml.jackson.databind.JsonNode;
import javax.swing.Timer;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f09.MemberForm;

/** F03 · Thành viên trao đổi về công việc. Quản trị viên nhắn riêng theo cặp tài khoản. */
public class ChatForm extends javax.swing.JPanel {
    private final Api api;
    private final Timer timer = new Timer(3000, e -> load());
    private String room, shown = "";
    private JsonNode current, messages;

    private static final String TEAM = "/admin/accounts/admins";
    private final java.util.TreeMap<Long,JsonNode> history = new java.util.TreeMap<>();
    private final java.util.Map<String,String> drafts = new java.util.HashMap<>();
    private int request;
    private boolean more, sending;

    /** room: phòng mở sẵn, null thì để người dùng tự chọn. */
    public ChatForm(Api api, String room) {
        this.api = api;
        this.room = room;
        initComponents();
        if (api.isAdmin()) {
            btnOffer.setVisible(false);
            btnAccept.setVisible(false);
            btnProfile.setVisible(false);
            btnCv.setVisible(false);
            this.room = null;
            ((javax.swing.table.DefaultTableModel)tblRooms.getModel()).setColumnIdentifiers(
                    new String[]{"Quản trị viên", "Trạng thái"});
            btnMember.setText("Tin cũ hơn");
            resetThread("Đang tải quản trị viên…");
        }
        Ui.onSelect(tblRooms, r -> {
            String next = r.get(api.isAdmin() ? "memberId" : "id").asText();
            if (next.equals(this.room)) return;
            if (api.isAdmin() && this.room != null) drafts.put(this.room, txtMessage.getText());
            this.room = next;
            if (api.isAdmin()) {
                resetThread("Đang tải tin nhắn…");
                txtMessage.setText(drafts.getOrDefault(next, ""));
            }
            load();
        });
        txtMessage.addActionListener(e -> btnSend.doClick());
        load();
        timer.start();
    }
    @Override public void removeNotify() { // chuyển sang form khác thì ngừng tự tải
        request++;
        timer.stop();
        super.removeNotify();
    }

    private void resetThread(String hint) {
        current = null;
        shown = "";
        history.clear();
        more = false;
        txtMessages.setText("");
        txtMessage.setText("");
        txtMessage.setEnabled(false);
        btnSend.setEnabled(false);
        btnMember.setVisible(false);
        lblRoom.setText(hint);
    }

    private void loadAdmins() {
        String id = room;
        int turn = ++request;
        Ui.quiet(() -> {
            var list = com.fasterxml.jackson.databind.node.JsonNodeFactory.instance.arrayNode();
            for (JsonNode a : api.get(TEAM)) if (!api.isMe(a.get("memberId"))) list.add(a);
            boolean found = false;
            for (JsonNode a : list) if (a.get("memberId").asText().equals(id)) found = true;
            return new JsonNode[]{list, found ? api.get(TEAM + "/" + id + "/messages") : null};
        }, result -> {
            if (turn != request) return;
            Ui.fill(tblRooms, result[0], a -> new Object[]{Ui.text(a.get("displayName")),
                    a.path("online").asBoolean() ? "Trực tuyến" : "Ngoại tuyến"});
            if (result[1] == null) {
                room = null;
                resetThread(result[0].isEmpty() ? "Chưa có quản trị viên khác để nhắn tin." : "Chọn một quản trị viên để nhắn tin.");
                return;
            }
            for (int i = 0; i < result[0].size(); i++) {
                JsonNode a = result[0].get(i);
                if (!a.get("memberId").asText().equals(id)) continue;
                current = a;
                tblRooms.setRowSelectionInterval(i, i);
                break;
            }
            lblRoom.setText(Ui.text(current.get("displayName")) + "   ·   " + Ui.text(current.get("email")));
            txtMessage.setEnabled(true);
            btnSend.setEnabled(!sending);
            merge(result[1],false);
        }, error -> {
            if (turn == request) {
                lblRoom.setText(error.getMessage());
                btnSend.setEnabled(false);
            }
        });
    }

    private void merge(JsonNode page, boolean older) {
        if (older || history.isEmpty()) more = page.size() == 100;
        for (JsonNode m : page) history.put(m.get("id").asLong(),m);
        btnMember.setVisible(more);
        var html = new StringBuilder("<html><body style='font-family:Segoe UI'>");
        if (history.isEmpty()) html.append("<p align='center'>Hãy gửi tin nhắn đầu tiên.</p>");
        for (JsonNode m : history.values()) {
            html.append(line(!api.isMe(m.get("senderId")),Ui.text(m.get("text")),Ui.time(m.get("sentAt"))));
        }
        if (shown.equals(html.toString())) return;
        shown = html.toString();
        txtMessages.setText(shown);
        txtMessages.setCaretPosition(older ? 0 : txtMessages.getDocument().getLength());
    }

    private void load() {
        if (api.isAdmin()) {
            loadAdmins();
            return;
        }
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
        return "<p align='" + (partner ? "left" : "right") + "'><b>" + (partner ? Ui.html(Ui.text(current.get(api.isAdmin() ? "displayName" : "partnerName"))) : "Bạn") + "</b><br>" + Ui.html(text) + "<br><font color='#64748b' size='2'>" + note + "</font></p>";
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

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Tin nhắn");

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

        lblRoom.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblRoom.setForeground(new java.awt.Color(23, 47, 60));
        lblRoom.setText("Chọn một cuộc trao đổi bên trái");

        btnMember.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnMember.setForeground(new java.awt.Color(7, 111, 101));
        btnMember.setText("Hồ sơ đối tác");
        btnMember.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMemberActionPerformed(evt);
            }
        });

        txtMessages.setEditable(false);
        txtMessages.setContentType("text/html"); // NOI18N
        txtMessages.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtMessages.setForeground(new java.awt.Color(23, 47, 60));
        txtMessages.setText("Tin nhắn hiện ở đây.");
        txtMessages.setBackground(new java.awt.Color(251, 253, 253));
        scrMessages.setViewportView(txtMessages);

        btnOffer.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOffer.setForeground(new java.awt.Color(7, 111, 101));
        btnOffer.setText("Đề xuất giá, giờ");
        btnOffer.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOfferActionPerformed(evt);
            }
        });

        btnAccept.setBackground(new java.awt.Color(8, 126, 115));
        btnAccept.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAccept.setForeground(new java.awt.Color(255, 255, 255));
        btnAccept.setText("Chấp nhận đề xuất");
        btnAccept.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAcceptActionPerformed(evt);
            }
        });

        btnProfile.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnProfile.setForeground(new java.awt.Color(7, 111, 101));
        btnProfile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/user-t.png"))); // NOI18N
        btnProfile.setText("Gửi CV, kỹ năng");
        btnProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProfileActionPerformed(evt);
            }
        });

        btnCv.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCv.setForeground(new java.awt.Color(7, 111, 101));
        btnCv.setText("Tải CV");
        btnCv.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCvActionPerformed(evt);
            }
        });

        txtMessage.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtMessage.setForeground(new java.awt.Color(23, 47, 60));
        txtMessage.setToolTipText("Tối đa 1000 ký tự, Enter để gửi");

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
                .addComponent(pnlRooms, 160, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(14, 14, 14)
                .addComponent(pnlThread, 560, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(pnlRooms, 269, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(pnlThread, 269, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnSendActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSendActionPerformed
        String text = txtMessage.getText().trim(), id = room;
        if (text.isEmpty()) return;
        if (api.isAdmin()) {
            if (id == null || current == null || sending) return;
            sending = true;
            btnSend.setEnabled(false);
            Ui.run(this, () -> api.post(TEAM + "/" + id + "/messages", Api.body("text",text)), ok -> {
                sending = false;
                if (id.equals(room) && text.equals(txtMessage.getText().trim())) txtMessage.setText("");
                if (text.equals(drafts.getOrDefault(id,"").trim())) drafts.remove(id);
                load();
                txtMessage.requestFocusInWindow();
            }, error -> { sending = false; btnSend.setEnabled(current != null); });
            return;
        }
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
        if (api.isAdmin()) {
            if (history.isEmpty()) return;
            String id = room;
            long before = history.firstKey();
            Ui.run(this, () -> api.get(TEAM + "/" + id + "/messages?before=" + before), rows -> {
                if (id.equals(room) && current != null) merge(rows,true);
            });
            return;
        }
        MemberForm.showDialog(this, api, current.get("partnerId").asText());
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
