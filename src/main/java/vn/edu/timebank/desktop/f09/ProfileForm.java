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
        lblAvatar = new javax.swing.JLabel();
        lblName = new javax.swing.JLabel();
        lblMode = new javax.swing.JLabel();
        scrBio = new javax.swing.JScrollPane();
        txtBio = new javax.swing.JTextArea();
        btnEdit = new javax.swing.JButton();
        btnAvatar = new javax.swing.JButton();
        btnCover = new javax.swing.JButton();
        btnCv = new javax.swing.JButton();
        btnRemoveCv = new javax.swing.JButton();
        btnPublic = new javax.swing.JButton();
        lblSkills = new javax.swing.JLabel();
        scrSkills = new javax.swing.JScrollPane();
        tblSkills = new javax.swing.JTable();
        btnAddSkill = new javax.swing.JButton();
        btnRemoveSkill = new javax.swing.JButton();

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Hồ sơ của tôi");

        lblAvatar.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(203, 213, 225)));
        lblAvatar.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);

        lblName.setFont(new java.awt.Font("Segoe UI", 1, 16)); // NOI18N
        lblName.setText("…");

        lblMode.setText("…");

        txtBio.setColumns(20);
        txtBio.setEditable(false);
        txtBio.setLineWrap(true);
        txtBio.setRows(4);
        txtBio.setWrapStyleWord(true);
        scrBio.setViewportView(txtBio);

        btnEdit.setBackground(new java.awt.Color(15, 118, 110));
        btnEdit.setForeground(new java.awt.Color(255, 255, 255));
        btnEdit.setText("Sửa hồ sơ");
        btnEdit.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEditActionPerformed(evt);
            }
        });

        btnAvatar.setText("Đổi ảnh đại diện");
        btnAvatar.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAvatarActionPerformed(evt);
            }
        });

        btnCover.setText("Đổi ảnh bìa");
        btnCover.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCoverActionPerformed(evt);
            }
        });

        btnCv.setText("Tải CV lên");
        btnCv.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCvActionPerformed(evt);
            }
        });

        btnRemoveCv.setText("Xóa CV");
        btnRemoveCv.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRemoveCvActionPerformed(evt);
            }
        });

        btnPublic.setText("Việc, đánh giá, chứng chỉ");
        btnPublic.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPublicActionPerformed(evt);
            }
        });

        lblSkills.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        lblSkills.setText("Kỹ năng");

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
        tblSkills.setRowHeight(26);
        tblSkills.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrSkills.setViewportView(tblSkills);

        btnAddSkill.setBackground(new java.awt.Color(15, 118, 110));
        btnAddSkill.setForeground(new java.awt.Color(255, 255, 255));
        btnAddSkill.setText("Thêm kỹ năng");
        btnAddSkill.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddSkillActionPerformed(evt);
            }
        });

        btnRemoveSkill.setText("Bỏ kỹ năng");
        btnRemoveSkill.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRemoveSkillActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblAvatar, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblName, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(lblMode, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(scrBio, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnEdit)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnAvatar)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnCover)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnCv)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnRemoveCv)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnPublic))
                    .addComponent(lblSkills)
                    .addComponent(scrSkills, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnAddSkill)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnRemoveSkill)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblAvatar, javax.swing.GroupLayout.PREFERRED_SIZE, 140, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblName)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(lblMode)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(scrBio, javax.swing.GroupLayout.PREFERRED_SIZE, 86, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnEdit)
                    .addComponent(btnAvatar)
                    .addComponent(btnCover)
                    .addComponent(btnCv)
                    .addComponent(btnRemoveCv)
                    .addComponent(btnPublic))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblSkills)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(scrSkills, 0, 260, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnAddSkill)
                    .addComponent(btnRemoveSkill))
                .addContainerGap())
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
    private javax.swing.JScrollPane scrBio;
    private javax.swing.JScrollPane scrSkills;
    private javax.swing.JTable tblSkills;
    private javax.swing.JTextArea txtBio;
    // End of variables declaration//GEN-END:variables
}
