package vn.edu.timebank.desktop.f10;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import javax.swing.DefaultComboBoxModel;
import javax.swing.event.HyperlinkEvent;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.Style;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.f04.ScheduleForm;
import vn.edu.timebank.desktop.f05.RewardForm;
import vn.edu.timebank.desktop.f06.StatementForm;
import vn.edu.timebank.desktop.f09.MemberForm;
import vn.edu.timebank.desktop.f12.JobDetailForm;
import vn.edu.timebank.desktop.f13.EscrowForm;

/** F10 · Trợ lý: hỏi bằng tiếng Việt, tìm việc, tìm người, tra hướng dẫn. */
public class AssistantForm extends javax.swing.JPanel {
    /** Một lượt: câu người dùng hỏi và phản hồi của máy chủ. */
    private record Turn(String question, JsonNode reply) {}
    private static final JsonNode WAIT = Api.parse("{\"answer\":\"Đang tra dữ liệu…\"}");
    private static final List<String> SAMPLES = List.of("Ký quỹ là gì?", "Tìm việc theo lịch rảnh", "Tìm người dạy Java", "Ví của tôi", "Quà nào đổi được?");
    private static final List<String> REFINE = List.of("Chỉ online", "Rẻ hơn", "Giá thấp");

    private final Api api;
    private final List<Turn> turns = new ArrayList<>();
    private String thread;      // mã cuộc trò chuyện, null là cuộc mới
    private int revision;       // số lượt máy chủ đã lưu, gửi kèm câu hỏi để biết cuộc này có bị hỏi ở nơi khác không

    public AssistantForm(Api api) {
        this.api = api;
        initComponents();
        txtQuestion.addActionListener(e -> btnAsk.doClick());
        txtChat.addHyperlinkListener(e -> { if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) ask(e.getDescription()); });
        Style.openOnDoubleClick(tblCards, btnOpen);
        draw();
        threads();
    }

    /** Nạp danh sách cuộc trò chuyện, giữ nguyên cuộc đang mở. Gắn cả danh sách một lần để không kích hoạt sự kiện đổi cuộc. */
    private void threads() {
        Ui.run(this, () -> api.get("/assistant/threads"), rows -> {
            var list = new DefaultComboBoxModel<Ui.Item>();
            list.addElement(new Ui.Item("", "Cuộc mới"));
            for (JsonNode t : rows) list.addElement(new Ui.Item(t.get("id").asText(), Ui.text(t.get("title"))));
            cboThread.setModel(list);
            Ui.choose(cboThread, thread);
        });
    }
    /** Hiện một cuộc đã lưu. Lượt hỏi ví, hợp đồng, quà đã bị máy chủ che nội dung khi lưu. */
    private void show(JsonNode saved) {
        revision = saved.get("revision").asInt();
        turns.clear();
        for (JsonNode t : saved.get("turns")) turns.add(new Turn(Ui.text(t.get("display")), t));
        draw();
    }

    /** Hỏi và hiện thẳng câu máy chủ vừa trả. Đừng đọc lại cuộc đã lưu để hiện, vì ở đó số dư ví, hợp đồng và quà đã bị che. */
    private void ask(String question) {
        if (question.isBlank() || !btnAsk.isEnabled()) return;
        var body = Api.body("question", question, "threadId", thread, "revision", thread == null ? null : revision);
        turns.add(new Turn(question, WAIT));
        txtQuestion.setText("");
        waiting(true);
        Ui.run(this, () -> api.post("/assistant", body), reply -> {
            boolean fresh = thread == null;
            thread = reply.get("threadId").asText();
            revision = reply.get("revision").asInt();
            turns.set(turns.size() - 1, new Turn(question, reply));
            waiting(false);
            if (fresh) threads();
        }, error -> {
            turns.removeLast();
            txtQuestion.setText(question);
            waiting(false);
            // Cuộc này vừa có câu mới ở nơi khác, hoặc mất mạng lúc nhận câu trả lời: đọc lại để lần hỏi sau không bị báo lệch
            if (thread != null) Ui.quiet(() -> api.get("/assistant/threads/" + thread), saved -> { if (saved.get("revision").asInt() > revision) show(saved); }, e -> {});
        });
    }
    /** Đang chờ thì khóa các nút, để không gửi hai lần hoặc đổi cuộc giữa chừng. */
    private void waiting(boolean on) {
        for (var c : List.of(btnAsk, btnNew, btnDelete, cboThread)) c.setEnabled(!on);
        draw();
        if (!on) txtQuestion.requestFocusInWindow();
    }

    /** Vẽ lại khung chat và bảng kết quả. Liên kết nào cũng là một câu soạn sẵn, bấm vào là hỏi câu đó. */
    private void draw() {
        var html = new StringBuilder("<html><head><style>p{margin-top:8px} small{color:" + hex(Style.MUTED) + "} a{color:" + hex(Style.ACCENT)
                + ";background-color:" + hex(Style.SOFT) + ";text-decoration:none}</style></head><body>");
        if (turns.isEmpty()) html.append("<p><b>Chào bạn!</b><br>Bạn muốn tìm việc, tìm người dạy hay hỏi về TimeCoin?</p>");
        for (Turn t : turns) {
            JsonNode r = t.reply();
            boolean last = t == turns.getLast();
            html.append("<p align=right>").append(last ? "<a name=cuoi><b>Bạn</b></a>" : "<b>Bạn</b>").append("<br>").append(Ui.html(t.question()))
                    .append("</p><p><b>Trợ lý</b><br>").append(Ui.html(Ui.text(r.get("answer"))));
            if (!r.path("filters").isEmpty()) html.append("<br>Đang lọc: ");
            for (JsonNode f : r.path("filters")) html.append(last ? link(unfilter(f.asText()), f.asText() + " ×") : Ui.html(f.asText()) + " &nbsp; ");
            if (!r.path("cards").isEmpty()) html.append("<br><small>").append(r.path("ai").asBoolean() ? "AI đoán ý câu hỏi, có thể nhầm" : "Nguồn: dữ liệu TimeBank").append("</small>");
        }
        JsonNode now = turns.isEmpty() ? WAIT : turns.getLast().reply(), cards = now.path("cards");
        if (btnAsk.isEnabled()) {
            var next = new ArrayList<String>();
            if (now.path("more").asBoolean()) next.add("Xem thêm");
            if (!now.path("filters").isEmpty()) next.add("Thử lại");
            next.addAll(cards.path(0).path("kind").asText().matches("JOBS|PERSON") ? REFINE : SAMPLES);
            html.append("<p>Hỏi nhanh: ");
            for (String q : next) html.append(link(q, q));
        }
        txtChat.setText(html.toString());
        txtChat.scrollToReference("cuoi");
        Ui.fill(tblCards, cards, c -> new Object[]{Ui.text(c.get("title")), Ui.text(c.get("note"))});
    }
    private static String link(String question, String text) { return "<a href=\"" + question + "\">&nbsp;" + Ui.html(text) + "&nbsp;</a> &nbsp;"; }
    private static String hex(Color c) { return "#%06x".formatted(c.getRGB() & 0xffffff); }
    /** Bấm × trên thẻ lọc là hỏi câu này, máy chủ sẽ bỏ điều kiện đó. */
    private static String unfilter(String label) {
        if (label.matches("(Từ|Tối đa) .*")) return "Bỏ lọc giá";
        if (label.matches("Trực tuyến|Tại chỗ")) return "Bỏ hình thức";
        if (label.startsWith("Rảnh ")) return "Bỏ lọc lịch";
        if (label.startsWith("Cấp ")) return "Bỏ lọc cấp";
        if (label.startsWith("Giá ")) return "Bỏ sắp xếp";
        return label.matches("\\d.*") ? "Bỏ lọc giờ" : "Bỏ lọc kỹ năng";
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

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Trợ lý");

        btnService.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnService.setForeground(new java.awt.Color(7, 111, 101));
        btnService.setText("Dịch vụ của tôi");
        btnService.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnServiceActionPerformed(evt);
            }
        });

        btnSlot.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSlot.setForeground(new java.awt.Color(7, 111, 101));
        btnSlot.setText("Giờ làm của tin");
        btnSlot.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSlotActionPerformed(evt);
            }
        });

        lblThread.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblThread.setForeground(new java.awt.Color(23, 47, 60));
        lblThread.setText("Cuộc trò chuyện");

        cboThread.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboThread.setForeground(new java.awt.Color(23, 47, 60));
        cboThread.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cboThreadActionPerformed(evt);
            }
        });

        btnNew.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNew.setForeground(new java.awt.Color(7, 111, 101));
        btnNew.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/plus-t.png"))); // NOI18N
        btnNew.setText("Cuộc mới");
        btnNew.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewActionPerformed(evt);
            }
        });

        btnDelete.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnDelete.setForeground(new java.awt.Color(166, 59, 50));
        btnDelete.setText("Xóa cuộc này");
        btnDelete.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteActionPerformed(evt);
            }
        });

        txtChat.setEditable(false);
        txtChat.setContentType("text/html"); // NOI18N
        txtChat.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtChat.setForeground(new java.awt.Color(23, 47, 60));
        txtChat.setText("Câu trả lời của trợ lý hiện ở đây.");
        txtChat.setBackground(new java.awt.Color(251, 253, 253));
        scrChat.setViewportView(txtChat);

        txtQuestion.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtQuestion.setForeground(new java.awt.Color(23, 47, 60));
        txtQuestion.setToolTipText("Tối đa 500 ký tự, Enter để gửi");

        btnAsk.setBackground(new java.awt.Color(8, 126, 115));
        btnAsk.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAsk.setForeground(new java.awt.Color(255, 255, 255));
        btnAsk.setText("Hỏi");
        btnAsk.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAskActionPerformed(evt);
            }
        });

        lblHint.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHint.setForeground(new java.awt.Color(83, 104, 118));
        lblHint.setText("Đừng nhập mật khẩu hay thông tin riêng. Câu khó có thể được gửi cho AI bên ngoài.");

        lblCards.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblCards.setForeground(new java.awt.Color(23, 47, 60));
        lblCards.setText("Kết quả của câu trả lời cuối");

        btnOpen.setBackground(new java.awt.Color(8, 126, 115));
        btnOpen.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnOpen.setForeground(new java.awt.Color(255, 255, 255));
        btnOpen.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/open-w.png"))); // NOI18N
        btnOpen.setText("Mở");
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
        turns.clear();
        if (thread == null) draw();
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
            case "PERSON" -> MemberForm.showDialog(this, api, id);
            case "WALLET" -> MainForm.of(this).open(new StatementForm(api));
            case "CONTRACTS" -> MainForm.of(this).open(new EscrowForm(api));
            case "GIFTS" -> MainForm.of(this).open(new RewardForm(api));
            case "CALENDAR" -> MainForm.of(this).open(new ScheduleForm(api));
            default -> Ui.info(this, Ui.text(card.get("title")) + "\n\n" + Ui.text(card.get("note")));
        }
    }//GEN-LAST:event_btnOpenActionPerformed

    private void btnAskActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAskActionPerformed
        ask(txtQuestion.getText().strip());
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
