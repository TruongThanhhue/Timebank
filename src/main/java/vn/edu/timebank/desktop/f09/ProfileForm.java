package vn.edu.timebank.desktop.f09;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.File;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F09 · Hồ sơ của tôi: thông tin, ảnh, CV, kỹ năng. */
public class ProfileForm extends javax.swing.JPanel {
    private final Api api;
    private JsonNode me;

    public ProfileForm(Api api) {
        this.api = api;
        initComponents();
        load();
    }

    private void load() {
        Ui.run(this, () -> {
            JsonNode profile = api.get("/profile/me");
            byte[] avatar = api.bytes("/members/" + api.memberId() + "/media/avatar");
            return new Object[]{profile, avatar};
        }, r -> {
            me = (JsonNode) r[0];
            lblName.setText(Ui.text(me.get("displayName")));
            lblMode.setText("Hình thức ưu tiên: " + Ui.vi(me.get("preferredMode")));
            txtBio.setText(Ui.text(me.get("bio")));
            Ui.image(lblAvatar, (byte[]) r[1], 140, 140);
            lblAvatar.setText(lblAvatar.getIcon() == null ? "Chưa có ảnh" : "");
            Ui.fill(tblSkills, me.get("skills"), ProfileForm::skill);
        });
    }
    static Object[] skill(JsonNode s) {
        return new Object[]{Ui.text(s.get("name")), Ui.text(s.get("category")), Ui.text(s.get("selfDeclaredLevel")), Ui.blank(s.get("verifiedLevel")) ? "Chưa có" : "Cấp " + s.get("verifiedLevel").asText()};
    }
    /** kind: avatar, cover hoặc cv. */
    private void send(String kind, String name, String... endings) {
        File file = Ui.chooseFile(this, name, endings);
        if (file != null) Ui.act(this, () -> api.sendFile("PUT", "/profile/me/media/" + kind, file), () -> {
            Ui.info(this, "Đã lưu " + file.getName() + ".");
            load();
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        btnPublic = new javax.swing.JButton();
        btnEdit = new javax.swing.JButton();
        lblAvatar = new javax.swing.JLabel();
        pnlBio = new javax.swing.JPanel();
        lblName = new javax.swing.JLabel();
        lblMode = new javax.swing.JLabel();
        scrBio = new javax.swing.JScrollPane();
        txtBio = new javax.swing.JTextArea();
        btnAvatar = new javax.swing.JButton();
        btnCover = new javax.swing.JButton();
        btnCv = new javax.swing.JButton();
        btnRemoveCv = new javax.swing.JButton();
        lblSkills = new javax.swing.JLabel();
        btnRemoveSkill = new javax.swing.JButton();
        btnAddSkill = new javax.swing.JButton();
        scrSkills = new javax.swing.JScrollPane();
        tblSkills = new javax.swing.JTable();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setText("Hồ sơ của tôi");
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N

        btnPublic.setText("Việc, đánh giá, chứng chỉ");
        btnPublic.setForeground(new java.awt.Color(7, 111, 101));
        btnPublic.setBackground(new java.awt.Color(255, 255, 255));
        btnPublic.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPublic.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPublicActionPerformed(evt);
            }
        });

        btnEdit.setText("Sửa hồ sơ");
        btnEdit.setForeground(new java.awt.Color(255, 255, 255));
        btnEdit.setBackground(new java.awt.Color(8, 126, 115));
        btnEdit.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnEdit.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/edit-w.png"))); // NOI18N
        btnEdit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEditActionPerformed(evt);
            }
        });

        lblAvatar.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblAvatar.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(203, 213, 225)));
        lblAvatar.setForeground(new java.awt.Color(23, 47, 60));
        lblAvatar.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        pnlBio.setBackground(new java.awt.Color(255, 255, 255));

        lblName.setText("…");
        lblName.setForeground(new java.awt.Color(7, 111, 101));
        lblName.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N

        lblMode.setText("…");
        lblMode.setForeground(new java.awt.Color(23, 47, 60));
        lblMode.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        txtBio.setColumns(20);
        txtBio.setEditable(false);
        txtBio.setLineWrap(true);
        txtBio.setRows(4);
        txtBio.setWrapStyleWord(true);
        txtBio.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtBio.setForeground(new java.awt.Color(23, 47, 60));
        scrBio.setViewportView(txtBio);

        javax.swing.GroupLayout pnlBioLayout = new javax.swing.GroupLayout(pnlBio);
        pnlBio.setLayout(pnlBioLayout);
        pnlBioLayout.setHorizontalGroup(
            pnlBioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblName, 0, 416, Short.MAX_VALUE)
            .addComponent(lblMode, 0, 416, Short.MAX_VALUE)
            .addComponent(scrBio, 0, 416, Short.MAX_VALUE)
        );
        pnlBioLayout.setVerticalGroup(
            pnlBioLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBioLayout.createSequentialGroup()
                .addComponent(lblName)
                .addGap(7, 7, 7)
                .addComponent(lblMode)
                .addGap(7, 7, 7)
                .addComponent(scrBio, 44, 86, Short.MAX_VALUE))
        );

        btnAvatar.setText("Đổi ảnh đại diện");
        btnAvatar.setForeground(new java.awt.Color(7, 111, 101));
        btnAvatar.setBackground(new java.awt.Color(255, 255, 255));
        btnAvatar.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAvatar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAvatarActionPerformed(evt);
            }
        });

        btnCover.setText("Đổi ảnh bìa");
        btnCover.setForeground(new java.awt.Color(7, 111, 101));
        btnCover.setBackground(new java.awt.Color(255, 255, 255));
        btnCover.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCover.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCoverActionPerformed(evt);
            }
        });

        btnCv.setText("Tải CV lên");
        btnCv.setForeground(new java.awt.Color(7, 111, 101));
        btnCv.setBackground(new java.awt.Color(255, 255, 255));
        btnCv.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCv.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCvActionPerformed(evt);
            }
        });

        btnRemoveCv.setText("Xóa CV");
        btnRemoveCv.setForeground(new java.awt.Color(166, 59, 50));
        btnRemoveCv.setBackground(new java.awt.Color(255, 255, 255));
        btnRemoveCv.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnRemoveCv.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRemoveCvActionPerformed(evt);
            }
        });

        lblSkills.setText("Kỹ năng");
        lblSkills.setForeground(new java.awt.Color(23, 47, 60));
        lblSkills.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        btnRemoveSkill.setText("Bỏ kỹ năng");
        btnRemoveSkill.setForeground(new java.awt.Color(166, 59, 50));
        btnRemoveSkill.setBackground(new java.awt.Color(255, 255, 255));
        btnRemoveSkill.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnRemoveSkill.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRemoveSkillActionPerformed(evt);
            }
        });

        btnAddSkill.setText("Thêm kỹ năng");
        btnAddSkill.setForeground(new java.awt.Color(255, 255, 255));
        btnAddSkill.setBackground(new java.awt.Color(8, 126, 115));
        btnAddSkill.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAddSkill.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddSkillActionPerformed(evt);
            }
        });

        tblSkills.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Kỹ năng", "Nhóm", "Tự khai (1–5)", "Chứng thực (1–3)"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblSkills.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblSkills.setForeground(new java.awt.Color(23, 47, 60));
        tblSkills.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblSkills.setRowHeight(36);
        tblSkills.setShowVerticalLines(false);
        tblSkills.setFillsViewportHeight(true);
        tblSkills.setGridColor(new java.awt.Color(223, 232, 235));
        tblSkills.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblSkills.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrSkills.setViewportView(tblSkills);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblTitle, 0, 325, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnPublic)
                        .addGap(9, 9, 9)
                        .addComponent(btnEdit))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblAvatar, javax.swing.GroupLayout.PREFERRED_SIZE, 146, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(16, 16, 16)
                        .addComponent(pnlBio, 236, 585, Short.MAX_VALUE))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnAvatar)
                        .addGap(9, 9, 9)
                        .addComponent(btnCover)
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnCv)
                        .addGap(9, 9, 9)
                        .addComponent(btnRemoveCv))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblSkills, 0, 312, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnRemoveSkill)
                        .addGap(9, 9, 9)
                        .addComponent(btnAddSkill))
                    .addComponent(scrSkills, 0, 821, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblTitle)
                    .addComponent(btnPublic, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnEdit, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblAvatar, 140, 146, Short.MAX_VALUE)
                    .addComponent(pnlBio, 140, 146, Short.MAX_VALUE))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnAvatar, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCover, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnCv, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnRemoveCv, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblSkills)
                    .addComponent(btnRemoveSkill, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnAddSkill, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(12, 12, 12)
                .addComponent(scrSkills, 82, 173, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnEditActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEditActionPerformed
        new ProfileEditForm(this, api, me).setVisible(true);
        load();
    }//GEN-LAST:event_btnEditActionPerformed

    private void btnAvatarActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAvatarActionPerformed
        send("avatar", "Ảnh PNG, JPG", "png", "jpg", "jpeg");
    }//GEN-LAST:event_btnAvatarActionPerformed

    private void btnCoverActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCoverActionPerformed
        send("cover", "Ảnh PNG, JPG", "png", "jpg", "jpeg");
    }//GEN-LAST:event_btnCoverActionPerformed

    private void btnCvActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCvActionPerformed
        send("cv", "Tệp PDF", "pdf");
    }//GEN-LAST:event_btnCvActionPerformed

    private void btnRemoveCvActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemoveCvActionPerformed
        if (Ui.ask(this, "Xóa CV đã tải lên?")) Ui.act(this, () -> api.delete("/profile/me/media/cv"), this::load);
    }//GEN-LAST:event_btnRemoveCvActionPerformed

    private void btnPublicActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPublicActionPerformed
        new MemberForm(this, api, api.memberId()).setVisible(true);
    }//GEN-LAST:event_btnPublicActionPerformed

    private void btnAddSkillActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddSkillActionPerformed
        new SkillForm(this, api).setVisible(true);
        load();
    }//GEN-LAST:event_btnAddSkillActionPerformed

    private void btnRemoveSkillActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRemoveSkillActionPerformed
        JsonNode skill = Ui.need(tblSkills);
        if (skill != null) Ui.act(this, () -> api.delete("/profile/me/skills/" + skill.get("skillCode").asText()), this::load);
    }//GEN-LAST:event_btnRemoveSkillActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAddSkill;
    private javax.swing.JButton btnAvatar;
    private javax.swing.JButton btnCover;
    private javax.swing.JButton btnCv;
    private javax.swing.JButton btnEdit;
    private javax.swing.JButton btnPublic;
    private javax.swing.JButton btnRemoveCv;
    private javax.swing.JButton btnRemoveSkill;
    private javax.swing.JLabel lblAvatar;
    private javax.swing.JLabel lblMode;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblSkills;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBio;
    private javax.swing.JScrollPane scrBio;
    private javax.swing.JScrollPane scrSkills;
    private javax.swing.JTable tblSkills;
    private javax.swing.JTextArea txtBio;
    // End of variables declaration//GEN-END:variables
}
