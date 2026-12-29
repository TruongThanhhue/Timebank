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

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Duyệt chứng chỉ");

        lblState.setText("…");

        lblSheet.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblSheet.setVerticalAlignment(javax.swing.SwingConstants.TOP);
        scrSheet.setViewportView(lblSheet);

        btnPrev.setText("Trang trước");
        btnPrev.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrevActionPerformed(evt);
            }
        });

        lblPage.setText("Trang 1");

        btnNext.setText("Trang sau");
        btnNext.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNextActionPerformed(evt);
            }
        });

        btnToggle.setText("Đối chiếu bản gốc");
        btnToggle.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnToggleActionPerformed(evt);
            }
        });

        pnlDecision.setBorder(javax.swing.BorderFactory.createTitledBorder("Quyết định, bật sau khi xem đủ trang bản che và bản gốc"));

        chkEvidence.setText("Minh chứng đạt");

        chkImage.setText("Ảnh che đạt");

        lblLevel.setText("Cấp");

        lblUntil.setText("Hiệu lực đến");

        txtUntil.setToolTipText("ngày/tháng/năm");

        lblIssuer.setText("Nơi cấp");

        lblFeedback.setText("Nhận xét");

        btnDecide.setBackground(new java.awt.Color(15, 118, 110));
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
                .addContainerGap()
                .addGroup(pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlDecisionLayout.createSequentialGroup()
                        .addComponent(chkEvidence)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(chkImage))
                    .addComponent(lblIssuer)
                    .addComponent(lblFeedback))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlDecisionLayout.createSequentialGroup()
                        .addComponent(lblLevel)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(cboLevel, javax.swing.GroupLayout.PREFERRED_SIZE, 160, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblUntil)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(txtUntil, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addComponent(txtIssuer, 0, 340, Short.MAX_VALUE)
                    .addGroup(pnlDecisionLayout.createSequentialGroup()
                        .addComponent(txtFeedback, 0, 340, Short.MAX_VALUE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnDecide)))
                .addContainerGap())
        );
        pnlDecisionLayout.setVerticalGroup(
            pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDecisionLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(chkEvidence)
                    .addComponent(chkImage)
                    .addComponent(lblLevel)
                    .addComponent(cboLevel, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblUntil)
                    .addComponent(txtUntil, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblIssuer)
                    .addComponent(txtIssuer, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlDecisionLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblFeedback)
                    .addComponent(txtFeedback, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnDecide))
                .addContainerGap())
        );

        btnClose.setText("Đóng");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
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
                    .addComponent(lblState, 0, 700, Short.MAX_VALUE)
                    .addComponent(scrSheet, 0, 760, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnPrev)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblPage)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnNext)
                        .addGap(18, 18, 18)
                        .addComponent(btnToggle))
                    .addComponent(pnlDecision, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnClose)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblState)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrSheet, 0, 460, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnPrev)
                    .addComponent(lblPage)
                    .addComponent(btnNext)
                    .addComponent(btnToggle))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(pnlDecision, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnClose)
                .addContainerGap())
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
    private javax.swing.JPanel pnlDecision;
    private javax.swing.JScrollPane scrSheet;
    private javax.swing.JTextField txtFeedback;
    private javax.swing.JTextField txtIssuer;
    private javax.swing.JTextField txtUntil;
    // End of variables declaration//GEN-END:variables
}
