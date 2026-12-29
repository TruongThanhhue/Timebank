package vn.edu.timebank.desktop.f11;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Color;
import java.awt.Component;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F11 · Chủ chứng chỉ kéo chuột để che thông tin, xem lại rồi gửi duyệt. */
public class RedactForm extends javax.swing.JDialog {
    private final Api api;
    private final JsonNode item;
    private final String path;
    private final List<List<Rectangle>> boxes = new ArrayList<>(); // vùng che của từng trang, tính theo điểm ảnh
    private BufferedImage picture;
    private java.awt.Point start;
    private int page = 1, revision;
    private boolean editing;

    public RedactForm(Component owner, Api api, JsonNode item) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.item = item;
        path = "/credentials/" + item.get("id").asText();
        initComponents();
        lblTitle.setText(Ui.text(item.get("title")));
        var mouse = new java.awt.event.MouseAdapter() {
            @Override public void mousePressed(java.awt.event.MouseEvent e) { if (editing) start = e.getPoint(); }
            @Override public void mouseDragged(java.awt.event.MouseEvent e) { if (start != null) draw(area(e.getPoint())); }
            @Override public void mouseReleased(java.awt.event.MouseEvent e) {
                if (start == null) return;
                Rectangle box = area(e.getPoint());
                if (!box.isEmpty() && here().size() < 128) here().add(box);
                start = null;
                draw(null);
            }
        };
        lblSheet.addMouseListener(mouse);
        lblSheet.addMouseMotionListener(mouse);
        Ui.place(this, owner);
        load();
    }

    private void load() {
        Ui.run(this, () -> api.get(path + "/review"), r -> {
            String state = r.get("state").asText();
            present(r, state.equals("NEW") || state.equals("RETURNED"));
        });
    }
    private void present(JsonNode r, boolean edit) {
        editing = edit;
        revision = r.get("revision").asInt();
        String state = r.get("state").asText();
        boxes.clear();
        for (int i = 0; i < item.get("pages").asInt(); i++) boxes.add(new ArrayList<>());
        lblState.setText(edit ? "Kéo chuột trên ảnh để che từng vùng, xem đủ các trang rồi bấm Tạo bản đã che." + (Ui.blank(r.at("/decision/feedback")) ? "" : " Quản trị viên nhắn: " + Ui.text(r.at("/decision/feedback")))
                : state.equals("DRAFT") ? "Đây là bản đã che. Kiểm tra kỹ rồi gửi duyệt." : state.equals("PENDING") ? "Đang chờ quản trị viên duyệt." : "Đã duyệt.");
        for (var b : List.of(btnHints, btnUndo, btnSave)) b.setVisible(edit);
        for (var c : new java.awt.Component[]{chkChecked, btnSubmit, btnRedo}) c.setVisible(!edit && state.equals("DRAFT"));
        show(1);
    }
    private void show(int number) {
        page = number;
        String url = path + (editing ? "/preview?page=" + page : "/review/" + revision + "/pages/" + page);
        Ui.run(this, () -> ImageIO.read(new java.io.ByteArrayInputStream(api.bytes(url))), image -> {
            picture = image;
            lblPage.setText("Trang " + page + "/" + boxes.size());
            btnPrev.setEnabled(page > 1);
            btnNext.setEnabled(page < boxes.size());
            draw(null);
        });
    }

    private List<Rectangle> here() { return boxes.get(page - 1); }
    /** Vùng chữ nhật giữa điểm bắt đầu và điểm đang kéo, không vượt ra ngoài ảnh. */
    private Rectangle area(java.awt.Point p) {
        var box = new Rectangle(start);
        box.add(p);
        return box.intersection(new Rectangle(picture.getWidth(), picture.getHeight()));
    }
    private void draw(Rectangle extra) {
        var copy = new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_RGB);
        var g = copy.createGraphics();
        g.drawImage(picture, 0, 0, null);
        g.setColor(Color.BLACK);
        for (Rectangle b : here()) g.fill(b);
        if (extra != null) g.fill(extra);
        g.dispose();
        lblSheet.setIcon(new ImageIcon(copy));
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblState = new javax.swing.JLabel();
        scrSheet = new javax.swing.JScrollPane();
        lblSheet = new javax.swing.JLabel();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();
        btnHints = new javax.swing.JButton();
        btnUndo = new javax.swing.JButton();
        btnSave = new javax.swing.JButton();
        chkChecked = new javax.swing.JCheckBox();
        btnRedo = new javax.swing.JButton();
        btnSubmit = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Che thông tin cá nhân");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Che thông tin cá nhân");

        lblState.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblState.setForeground(new java.awt.Color(23, 47, 60));
        lblState.setText("…");

        lblSheet.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblSheet.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        lblSheet.setForeground(new java.awt.Color(23, 47, 60));
        lblSheet.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        scrSheet.setViewportView(lblSheet);

        btnPrev.setBackground(new java.awt.Color(255, 255, 255));
        btnPrev.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPrev.setForeground(new java.awt.Color(7, 111, 101));
        btnPrev.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/left-t.png"))); // NOI18N
        btnPrev.setText("Trang trước");
        btnPrev.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrevActionPerformed(evt);
            }
        });

        lblPage.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblPage.setForeground(new java.awt.Color(83, 104, 118));
        lblPage.setText("Trang 1");

        btnNext.setBackground(new java.awt.Color(255, 255, 255));
        btnNext.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNext.setForeground(new java.awt.Color(7, 111, 101));
        btnNext.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/right-t.png"))); // NOI18N
        btnNext.setText("Trang sau");
        btnNext.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNextActionPerformed(evt);
            }
        });

        btnHints.setBackground(new java.awt.Color(255, 255, 255));
        btnHints.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnHints.setForeground(new java.awt.Color(7, 111, 101));
        btnHints.setText("Tự tìm chữ và mã");
        btnHints.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHintsActionPerformed(evt);
            }
        });

        btnUndo.setBackground(new java.awt.Color(255, 255, 255));
        btnUndo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnUndo.setForeground(new java.awt.Color(7, 111, 101));
        btnUndo.setText("Bỏ vùng cuối");
        btnUndo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUndoActionPerformed(evt);
            }
        });

        btnSave.setBackground(new java.awt.Color(8, 126, 115));
        btnSave.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSave.setForeground(new java.awt.Color(255, 255, 255));
        btnSave.setText("Tạo bản đã che");
        btnSave.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveActionPerformed(evt);
            }
        });

        chkChecked.setBackground(new java.awt.Color(255, 255, 255));
        chkChecked.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkChecked.setForeground(new java.awt.Color(23, 47, 60));
        chkChecked.setText("Tôi đã xem đủ các trang và thông tin cá nhân đã được che");

        btnRedo.setBackground(new java.awt.Color(255, 255, 255));
        btnRedo.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnRedo.setForeground(new java.awt.Color(7, 111, 101));
        btnRedo.setText("Che lại từ đầu");
        btnRedo.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRedoActionPerformed(evt);
            }
        });

        btnSubmit.setBackground(new java.awt.Color(8, 126, 115));
        btnSubmit.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSubmit.setForeground(new java.awt.Color(255, 255, 255));
        btnSubmit.setText("Gửi duyệt");
        btnSubmit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSubmitActionPerformed(evt);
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

        javax.swing.GroupLayout pnlBodyLayout = new javax.swing.GroupLayout(pnlBody);
        pnlBody.setLayout(pnlBodyLayout);
        pnlBodyLayout.setHorizontalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblState, 0, 700, Short.MAX_VALUE)
                    .addComponent(scrSheet, 0, 760, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnPrev)
                        .addGap(9, 9, 9)
                        .addComponent(lblPage)
                        .addGap(9, 9, 9)
                        .addComponent(btnNext)
                        .addGap(9, 9, 9)
                        .addComponent(btnHints)
                        .addGap(9, 9, 9)
                        .addComponent(btnUndo)
                        .addGap(9, 9, 9)
                        .addComponent(btnSave))
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(chkChecked)
                        .addGap(9, 9, 9)
                        .addComponent(btnRedo)
                        .addGap(9, 9, 9)
                        .addComponent(btnSubmit)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnClose)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addComponent(lblState)
                .addGap(10, 10, 10)
                .addComponent(scrSheet, 0, 460, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnPrev, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPage)
                    .addComponent(btnNext, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnHints, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnUndo, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSave, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(chkChecked)
                    .addComponent(btnRedo, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnSubmit, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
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

    private void btnPrevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevActionPerformed
        show(page - 1);
    }//GEN-LAST:event_btnPrevActionPerformed

    private void btnNextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextActionPerformed
        show(page + 1);
    }//GEN-LAST:event_btnNextActionPerformed

    private void btnHintsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHintsActionPerformed
        Ui.run(this, () -> api.get(path + "/review/hints?page=" + page), r -> {
            for (JsonNode b : r.get("boxes")) {
                var box = new Rectangle(b.get("x").asInt(), b.get("y").asInt(), b.get("right").asInt() - b.get("x").asInt(), b.get("bottom").asInt() - b.get("y").asInt());
                if (here().size() < 128 && !here().contains(box)) here().add(box);
            }
            draw(null);
            Ui.info(this, r.get("ocrAvailable").asBoolean() ? "Đã quét chữ và mã. Hãy kiểm tra và che thêm bằng tay." : "Máy này chưa cài OCR nên chỉ tìm được mã vạch, mã QR. Hãy che phần còn lại bằng tay.");
        });
    }//GEN-LAST:event_btnHintsActionPerformed

    private void btnUndoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUndoActionPerformed
        if (!here().isEmpty()) here().remove(here().size() - 1);
        draw(null);
    }//GEN-LAST:event_btnUndoActionPerformed

    private void btnSaveActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveActionPerformed
        var pages = boxes.stream().map(list -> list.stream().map(b -> Api.body("x", b.x, "y", b.y, "right", b.x + b.width, "bottom", b.y + b.height)).toList()).toList();
        Ui.run(this, () -> api.post(path + "/review/draft", Api.body("revision", revision, "pages", pages)), r -> present(r, false));
    }//GEN-LAST:event_btnSaveActionPerformed

    private void btnRedoActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRedoActionPerformed
        Ui.run(this, () -> api.get(path + "/review"), r -> present(r, true));
    }//GEN-LAST:event_btnRedoActionPerformed

    private void btnSubmitActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSubmitActionPerformed
        var body = Api.body("revision", revision, "allPagesChecked", chkChecked.isSelected());
        Ui.run(this, () -> api.post(path + "/review/submit", body), r -> present(r, false));
    }//GEN-LAST:event_btnSubmitActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnHints;
    private javax.swing.JButton btnNext;
    private javax.swing.JButton btnPrev;
    private javax.swing.JButton btnRedo;
    private javax.swing.JButton btnSave;
    private javax.swing.JButton btnSubmit;
    private javax.swing.JButton btnUndo;
    private javax.swing.JCheckBox chkChecked;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblSheet;
    private javax.swing.JLabel lblState;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrSheet;
    // End of variables declaration//GEN-END:variables
}
