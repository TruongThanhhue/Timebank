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
        lblThread = new javax.swing.JLabel();
        cboThread = new javax.swing.JComboBox<>();
        btnNew = new javax.swing.JButton();
        btnDelete = new javax.swing.JButton();
        btnService = new javax.swing.JButton();
        btnSlot = new javax.swing.JButton();
        scrChat = new javax.swing.JScrollPane();
        txtChat = new javax.swing.JEditorPane();
        lblCards = new javax.swing.JLabel();
        scrCards = new javax.swing.JScrollPane();
        tblCards = new javax.swing.JTable();
        btnOpen = new javax.swing.JButton();
        txtQuestion = new javax.swing.JTextField();
        btnAsk = new javax.swing.JButton();
        lblHint = new javax.swing.JLabel();

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Trợ lý");

        lblThread.setText("Cuộc trò chuyện");

        cboThread.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboThreadActionPerformed(evt);
            }
        });

        btnNew.setText("Cuộc mới");
        btnNew.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewActionPerformed(evt);
            }
        });

        btnDelete.setText("Xóa cuộc này");
        btnDelete.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteActionPerformed(evt);
            }
        });

        btnService.setText("Dịch vụ của tôi");
        btnService.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnServiceActionPerformed(evt);
            }
        });

        btnSlot.setText("Giờ làm của tin");
        btnSlot.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSlotActionPerformed(evt);
            }
        });

        txtChat.setEditable(false);
        txtChat.setContentType("text/html"); // NOI18N
        scrChat.setViewportView(txtChat);

        lblCards.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblCards.setText("Kết quả của câu trả lời cuối");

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
        tblCards.setRowHeight(26);
        tblCards.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrCards.setViewportView(tblCards);

        btnOpen.setBackground(new java.awt.Color(15, 118, 110));
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setText("Mở");
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });

        txtQuestion.setToolTipText("Tối đa 500 ký tự, Enter để gửi");

        btnAsk.setBackground(new java.awt.Color(15, 118, 110));
        btnAsk.setForeground(new java.awt.Color(255, 255, 255));
        btnAsk.setText("Hỏi");
        btnAsk.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAskActionPerformed(evt);
            }
        });

        lblHint.setForeground(new java.awt.Color(100, 116, 139));
        lblHint.setText("Ví dụ: tìm người dạy tiếng Anh dưới 50 xu; làm sao mở tranh chấp; tôi còn bao nhiêu xu");

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblThread)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboThread, javax.swing.GroupLayout.PREFERRED_SIZE, 240, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnNew)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnDelete)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnService)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnSlot))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(scrChat, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblCards)
                            .addComponent(scrCards, javax.swing.GroupLayout.PREFERRED_SIZE, 300, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(btnOpen)))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(txtQuestion, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnAsk))
                    .addComponent(lblHint, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblThread)
                    .addComponent(cboThread, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnNew)
                    .addComponent(btnDelete)
                    .addComponent(btnService)
                    .addComponent(btnSlot))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrChat, 0, 400, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblCards)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(scrCards, 0, 330, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnOpen)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(txtQuestion, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnAsk))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblHint)
                .addContainerGap())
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
