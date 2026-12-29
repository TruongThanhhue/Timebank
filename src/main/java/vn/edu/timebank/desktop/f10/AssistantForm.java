package vn.edu.timebank.desktop.f10;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f04.ScheduleForm;
import vn.edu.timebank.desktop.f05.RewardForm;
import vn.edu.timebank.desktop.f06.StatementForm;
import vn.edu.timebank.desktop.f09.MemberForm;
import vn.edu.timebank.desktop.f12.JobDetailForm;
import vn.edu.timebank.desktop.f13.EscrowForm;

/** F10 · Trợ lý: hỏi bằng tiếng Việt, tìm việc, tìm người, tra hướng dẫn. */
public class AssistantForm extends javax.swing.JPanel {
    private final Api api;
    private String thread;
    private Integer revision;

    public AssistantForm(Api api) {
        this.api = api;
        initComponents();
        txtQuestion.addActionListener(e -> btnAsk.doClick());
        threads();
    }

    /** Nạp danh sách cuộc trò chuyện, giữ nguyên cuộc đang mở. */
    private void threads() {
        String open = thread == null ? "" : thread;
        Ui.run(this, () -> api.get("/assistant/threads"), rows -> {
            Ui.options(cboThread, "", "Cuộc mới");
            for (JsonNode t : rows) cboThread.addItem(new Ui.Item(t.get("id").asText(), Ui.text(t.get("title"))));
            Ui.choose(cboThread, open);
        });
    }
    private void show(JsonNode conversation) {
        revision = conversation.get("revision").asInt();
        var html = new StringBuilder("<html><body style='font-family:Segoe UI'>");
        JsonNode cards = Api.parse("[]");
        for (JsonNode t : conversation.get("turns")) {
            html.append("<p align='right'><b>Bạn</b><br>").append(Ui.html(Ui.text(t.get("display")))).append("</p><p><b>Trợ lý</b><br>").append(Ui.html(Ui.text(t.get("answer")))).append("</p>");
            cards = t.get("cards");
        }
        txtChat.setText(html.toString());
        txtChat.setCaretPosition(txtChat.getDocument().getLength());
        Ui.fill(tblCards, cards, c -> new Object[]{Ui.text(c.get("title")), Ui.text(c.get("note"))});
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        btnService = new javax.swing.JButton();
        btnSlot = new javax.swing.JButton();
        lblThread = new javax.swing.JLabel();
        cboThread = new javax.swing.JComboBox<>();
        btnNew = new javax.swing.JButton();
        btnDelete = new javax.swing.JButton();
        scrChat = new javax.swing.JScrollPane();
        txtChat = new javax.swing.JEditorPane();
        txtQuestion = new javax.swing.JTextField();
        btnAsk = new javax.swing.JButton();
        lblHint = new javax.swing.JLabel();
        lblCards = new javax.swing.JLabel();
        btnOpen = new javax.swing.JButton();
        scrCards = new javax.swing.JScrollPane();
        tblCards = new javax.swing.JTable();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setText("Trợ lý");
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N

        btnService.setText("Dịch vụ của tôi");
        btnService.setForeground(new java.awt.Color(7, 111, 101));
        btnService.setBackground(new java.awt.Color(255, 255, 255));
        btnService.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnService.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnServiceActionPerformed(evt);
            }
        });

        btnSlot.setText("Giờ làm của tin");
        btnSlot.setForeground(new java.awt.Color(7, 111, 101));
        btnSlot.setBackground(new java.awt.Color(255, 255, 255));
        btnSlot.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSlot.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSlotActionPerformed(evt);
            }
        });

        lblThread.setText("Cuộc trò chuyện");
        lblThread.setForeground(new java.awt.Color(23, 47, 60));
        lblThread.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        cboThread.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboThread.setForeground(new java.awt.Color(23, 47, 60));
        cboThread.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboThreadActionPerformed(evt);
            }
        });

        btnNew.setText("Cuộc mới");
        btnNew.setForeground(new java.awt.Color(7, 111, 101));
        btnNew.setBackground(new java.awt.Color(255, 255, 255));
        btnNew.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNew.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/plus-t.png"))); // NOI18N
        btnNew.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewActionPerformed(evt);
            }
        });

        btnDelete.setText("Xóa cuộc này");
        btnDelete.setForeground(new java.awt.Color(166, 59, 50));
        btnDelete.setBackground(new java.awt.Color(255, 255, 255));
        btnDelete.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnDelete.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteActionPerformed(evt);
            }
        });

        txtChat.setEditable(false);
        txtChat.setContentType("text/html"); // NOI18N
        txtChat.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtChat.setForeground(new java.awt.Color(23, 47, 60));
        scrChat.setViewportView(txtChat);

        txtQuestion.setToolTipText("Tối đa 500 ký tự, Enter để gửi");
        txtQuestion.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtQuestion.setForeground(new java.awt.Color(23, 47, 60));

        btnAsk.setText("Hỏi");
        btnAsk.setForeground(new java.awt.Color(255, 255, 255));
        btnAsk.setBackground(new java.awt.Color(8, 126, 115));
        btnAsk.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAsk.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAskActionPerformed(evt);
            }
        });

        lblHint.setText("Ví dụ: tìm người dạy tiếng Anh dưới 50 xu; làm sao mở tranh chấp; tôi còn bao nhiêu xu");
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N

        lblCards.setText("Kết quả của câu trả lời cuối");
        lblCards.setForeground(new java.awt.Color(23, 47, 60));
        lblCards.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        btnOpen.setText("Mở");
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setBackground(new java.awt.Color(8, 126, 115));
        btnOpen.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOpen.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/open-w.png"))); // NOI18N
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });

        tblCards.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Tiêu đề", "Ghi chú"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblCards.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblCards.setForeground(new java.awt.Color(23, 47, 60));
        tblCards.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblCards.setRowHeight(36);
        tblCards.setShowVerticalLines(false);
        tblCards.setFillsViewportHeight(true);
        tblCards.setGridColor(new java.awt.Color(223, 232, 235));
        tblCards.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblCards.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrCards.setViewportView(tblCards);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblTitle, 0, 350, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnService)
                        .addGap(9, 9, 9)
                        .addComponent(btnSlot))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblThread)
                        .addGap(9, 9, 9)
                        .addComponent(cboThread, 100, 384, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnNew)
                        .addGap(9, 9, 9)
                        .addComponent(btnDelete))
                    .addComponent(scrChat, 0, 812, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(txtQuestion, 220, 700, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnAsk))
                    .addComponent(lblHint, 0, 812, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblCards, 0, 420, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnOpen))
                    .addComponent(scrCards, 0, 812, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblTitle)
                    .addComponent(btnService, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSlot, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(8, 8, 8)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblThread)
                    .addComponent(cboThread, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnNew, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnDelete, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(8, 8, 8)
                .addComponent(scrChat, 90, 180, Short.MAX_VALUE)
                .addGap(8, 8, 8)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(txtQuestion, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnAsk, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(8, 8, 8)
                .addComponent(lblHint)
                .addGap(8, 8, 8)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblCards)
                    .addComponent(btnOpen, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(8, 8, 8)
                .addComponent(scrCards, 70, 123, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void cboThreadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_cboThreadActionPerformed
        String id = Ui.code(cboThread);
        if (id.equals(thread == null ? "" : thread)) return;
        thread = id.isEmpty() ? null : id;
        if (thread == null) show(Api.parse("{\"revision\":0,\"turns\":[]}"));
        else Ui.run(this, () -> api.get("/assistant/threads/" + id), this::show);
    }//GEN-LAST:event_cboThreadActionPerformed

    private void btnNewActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewActionPerformed
        cboThread.setSelectedIndex(0);
    }//GEN-LAST:event_btnNewActionPerformed

    private void btnDeleteActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteActionPerformed
        if (thread == null || !Ui.ask(this, "Xóa cuộc trò chuyện này?")) return;
        String id = thread;
        Ui.act(this, () -> api.delete("/assistant/threads/" + id), () -> {
            cboThread.setSelectedIndex(0);
            threads();
        });
    }//GEN-LAST:event_btnDeleteActionPerformed

    private void btnServiceActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnServiceActionPerformed
        new ServiceForm(this, api).setVisible(true);
    }//GEN-LAST:event_btnServiceActionPerformed

    private void btnSlotActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSlotActionPerformed
        new SlotForm(this, api).setVisible(true);
    }//GEN-LAST:event_btnSlotActionPerformed

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        JsonNode card = Ui.need(tblCards);
        if (card == null) return;
        String kind = card.get("kind").asText(), id = Ui.text(card.get("id"));
        switch (kind) {
            case "JOBS" -> new JobDetailForm(this, api, id).setVisible(true);
            case "PERSON" -> new MemberForm(this, api, id).setVisible(true);
            case "WALLET" -> MainForm.of(this).open(new StatementForm(api));
            case "CONTRACTS" -> MainForm.of(this).open(new EscrowForm(api));
            case "GIFTS" -> MainForm.of(this).open(new RewardForm(api));
            case "CALENDAR" -> MainForm.of(this).open(new ScheduleForm(api));
            default -> Ui.info(this, Ui.text(card.get("title")) + "\n\n" + Ui.text(card.get("note")));
        }
    }//GEN-LAST:event_btnOpenActionPerformed

    private void btnAskActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAskActionPerformed
        String question = txtQuestion.getText().trim();
        if (question.isEmpty()) return;
        var body = Api.body("question", question, "threadId", thread, "revision", thread == null ? null : revision);
        Ui.run(this, () -> {
            String id = api.post("/assistant", body).get("threadId").asText();
            return api.get("/assistant/threads/" + id);
        }, conversation -> {
            boolean fresh = thread == null;
            thread = conversation.get("id").asText();
            txtQuestion.setText("");
            show(conversation);
            if (fresh) threads();
        });
    }//GEN-LAST:event_btnAskActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAsk;
    private javax.swing.JButton btnDelete;
    private javax.swing.JButton btnNew;
    private javax.swing.JButton btnOpen;
    private javax.swing.JButton btnService;
    private javax.swing.JButton btnSlot;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboThread;
    private javax.swing.JLabel lblCards;
    private javax.swing.JLabel lblHint;
    private javax.swing.JLabel lblThread;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrCards;
    private javax.swing.JScrollPane scrChat;
    private javax.swing.JTable tblCards;
    private javax.swing.JEditorPane txtChat;
    private javax.swing.JTextField txtQuestion;
    // End of variables declaration//GEN-END:variables
}
