package vn.edu.timebank.desktop.f11;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.time.LocalDate;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F11 · Quản trị viên đối chiếu bản gốc với ảnh đã che rồi quyết định. */
public class CredentialReviewForm extends javax.swing.JDialog {
    private final Api api;
    private final JsonNode item;
    private final String path;
    private final java.util.Set<String> seen = new java.util.HashSet<>(); // trang đã xem, cả bản che lẫn bản gốc
    private int page = 1, revision;
    private boolean original, canReview;

    public CredentialReviewForm(Component owner, Api api, JsonNode item) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.item = item;
        path = "/credentials/" + item.get("id").asText();
        initComponents();
        lblTitle.setText(Ui.text(item.get("ownerName")) + " · " + Ui.text(item.get("title")));
        Ui.options(cboLevel, "1", "1 · Cơ bản", "2", "2 · Thành thạo", "3", "3 · Chuyên sâu");
        txtUntil.setText(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy").format(LocalDate.now().plusYears(2)));
        Ui.place(this, owner);
        load();
    }

    private void load() {
        Ui.run(this, () -> api.get(path + "/review"), r -> {
            revision = r.get("revision").asInt();
            canReview = r.get("canReview").asBoolean();
            seen.clear();
            JsonNode d = r.get("decision");
            lblState.setText(CredentialForm.state(item).equals("Chưa gửi duyệt") ? "Chủ hồ sơ chưa gửi duyệt." : canReview ? "Xem cả bản gốc lẫn ảnh đã che, rồi đánh dấu từng mục."
                    : Ui.blank(d) && !d.isObject() ? "Chưa có quyết định." : "Đã quyết định. " + Ui.text(d.get("issuer")) + " " + Ui.text(d.get("feedback")));
            pnlDecision.setVisible(canReview);
            btnToggle.setVisible(canReview);
            show(1, false);
        });
    }
    private void show(int number, boolean source) {
        page = number;
        original = source;
        String url = path + (revision == 0 ? "/preview?page=" + page : "/review/" + revision + "/pages/" + page + "?original=" + original);
        Ui.run(this, () -> api.bytes(url), picture -> {
            lblSheet.setIcon(new javax.swing.ImageIcon(picture));
            seen.add(page + (original ? " gốc" : " che"));
            int pages = item.get("pages").asInt();
            lblPage.setText("Trang " + page + "/" + pages + (original ? " bản gốc" : ""));
            btnToggle.setText(original ? "Quay lại ảnh đã che" : "Đối chiếu bản gốc");
            btnPrev.setEnabled(page > 1);
            btnNext.setEnabled(page < pages);
            btnDecide.setEnabled(seen.size() == pages * 2);
        });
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
        btnToggle = new javax.swing.JButton();
        pnlDecision = new javax.swing.JPanel();
        chkEvidence = new javax.swing.JCheckBox();
        chkImage = new javax.swing.JCheckBox();
        lblLevel = new javax.swing.JLabel();
        cboLevel = new javax.swing.JComboBox<>();
        lblUntil = new javax.swing.JLabel();
        txtUntil = new javax.swing.JTextField();
        lblIssuer = new javax.swing.JLabel();
        txtIssuer = new javax.swing.JTextField();
        lblFeedback = new javax.swing.JLabel();
        txtFeedback = new javax.swing.JTextField();
        btnDecide = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Duyệt chứng chỉ");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Duyệt chứng chỉ");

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

        btnToggle.setBackground(new java.awt.Color(255, 255, 255));
        btnToggle.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnToggle.setForeground(new java.awt.Color(7, 111, 101));
        btnToggle.setText("Đối chiếu bản gốc");
        btnToggle.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnToggleActionPerformed(evt);
            }
        });

        pnlDecision.setBackground(new java.awt.Color(255, 255, 255));
        pnlDecision.setBorder(javax.swing.BorderFactory.createTitledBorder("Quyết định, bật sau khi xem đủ trang bản che và bản gốc"));

        chkEvidence.setBackground(new java.awt.Color(255, 255, 255));
        chkEvidence.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkEvidence.setForeground(new java.awt.Color(23, 47, 60));
        chkEvidence.setText("Minh chứng đạt");

        chkImage.setBackground(new java.awt.Color(255, 255, 255));
        chkImage.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        chkImage.setForeground(new java.awt.Color(23, 47, 60));
        chkImage.setText("Ảnh che đạt");

        lblLevel.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblLevel.setForeground(new java.awt.Color(23, 47, 60));
        lblLevel.setText("Cấp");

        cboLevel.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        cboLevel.setForeground(new java.awt.Color(23, 47, 60));

        lblUntil.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblUntil.setForeground(new java.awt.Color(23, 47, 60));
        lblUntil.setText("Hiệu lực đến");

        txtUntil.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtUntil.setForeground(new java.awt.Color(23, 47, 60));
        txtUntil.setToolTipText("ngày/tháng/năm");

        lblIssuer.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblIssuer.setForeground(new java.awt.Color(23, 47, 60));
        lblIssuer.setText("Nơi cấp");

        txtIssuer.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtIssuer.setForeground(new java.awt.Color(23, 47, 60));

        lblFeedback.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblFeedback.setForeground(new java.awt.Color(23, 47, 60));
        lblFeedback.setText("Nhận xét");

        txtFeedback.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtFeedback.setForeground(new java.awt.Color(23, 47, 60));

        btnDecide.setBackground(new java.awt.Color(8, 126, 115));
        btnDecide.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnDecide.setForeground(new java.awt.Color(255, 255, 255));
        btnDecide.setText("Lưu quyết định");
        btnDecide.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDecideActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlDecisionLayout = new javax.swing.GroupLayout(pnlDecision);
        pnlDecision.setLayout(pnlDecisionLayout);
        pnlDecisionLayout.setHorizontalGroup(
            pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDecisionLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlDecisionLayout.createSequentialGroup()
                        .addComponent(chkEvidence)
                        .addGap(9, 9, 9)
                        .addComponent(chkImage))
                    .addComponent(lblIssuer)
                    .addComponent(lblFeedback))
                .addGap(9, 9, 9)
                .addGroup(pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlDecisionLayout.createSequentialGroup()
                        .addComponent(lblLevel)
                        .addGap(9, 9, 9)
                        .addComponent(cboLevel, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(lblUntil)
                        .addGap(9, 9, 9)
                        .addComponent(txtUntil, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(txtIssuer, 0, 340, Short.MAX_VALUE)
                    .addGroup(pnlDecisionLayout.createSequentialGroup()
                        .addComponent(txtFeedback, 0, 340, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnDecide)))
                .addGap(16, 16, 16))
        );
        pnlDecisionLayout.setVerticalGroup(
            pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDecisionLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(chkEvidence)
                    .addComponent(chkImage)
                    .addComponent(lblLevel)
                    .addComponent(cboLevel, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblUntil)
                    .addComponent(txtUntil, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblIssuer)
                    .addComponent(txtIssuer, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblFeedback)
                    .addComponent(txtFeedback, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnDecide, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );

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
                        .addComponent(btnToggle))
                    .addComponent(pnlDecision, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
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
                    .addComponent(btnToggle, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(pnlDecision, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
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
        show(page - 1, original);
    }//GEN-LAST:event_btnPrevActionPerformed

    private void btnNextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextActionPerformed
        show(page + 1, original);
    }//GEN-LAST:event_btnNextActionPerformed

    private void btnToggleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnToggleActionPerformed
        show(page, !original);
    }//GEN-LAST:event_btnToggleActionPerformed

    private void btnDecideActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDecideActionPerformed
        LocalDate until;
        try { until = LocalDate.parse(txtUntil.getText().trim(), java.time.format.DateTimeFormatter.ofPattern("d/M/yyyy")); }
        catch (java.time.DateTimeException e) { Ui.info(this, "Ngày hiệu lực viết dạng 31/12/2027."); return; }
        boolean accept = chkEvidence.isSelected() && chkImage.isSelected();
        var body = Api.body("revision", revision, "evidenceOk", chkEvidence.isSelected(), "imageOk", chkImage.isSelected(), "level", accept ? Integer.valueOf(Ui.code(cboLevel)) : null,
                "issuer", txtIssuer.getText(), "validUntil", until.toString(), "feedback", txtFeedback.getText());
        if (!Ui.ask(this, accept ? "Duyệt chứng chỉ này?" : "Trả lại để chủ hồ sơ chỉnh sửa?")) return;
        Ui.act(this, () -> api.post(path + "/review/decision", body), () -> {
            if (accept) new ProofForm(this, api, item).setVisible(true); // duyệt xong thì cấp chứng thực luôn
            dispose();
        });
    }//GEN-LAST:event_btnDecideActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnDecide;
    private javax.swing.JButton btnNext;
    private javax.swing.JButton btnPrev;
    private javax.swing.JButton btnToggle;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> cboLevel;
    private javax.swing.JCheckBox chkEvidence;
    private javax.swing.JCheckBox chkImage;
    private javax.swing.JLabel lblFeedback;
    private javax.swing.JLabel lblIssuer;
    private javax.swing.JLabel lblLevel;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblSheet;
    private javax.swing.JLabel lblState;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblUntil;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JPanel pnlDecision;
    private javax.swing.JScrollPane scrSheet;
    private javax.swing.JTextField txtFeedback;
    private javax.swing.JTextField txtIssuer;
    private javax.swing.JTextField txtUntil;
    // End of variables declaration//GEN-END:variables
}
