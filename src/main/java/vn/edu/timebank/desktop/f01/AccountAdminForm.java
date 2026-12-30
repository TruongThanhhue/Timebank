package vn.edu.timebank.desktop.f01;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.f09.MemberForm;

/** F01 · Dùng chung bố cục NetBeans cho hai mục Trang quản trị và Tài khoản. */
public class AccountAdminForm extends javax.swing.JPanel {
    private static final String TEAM = "/admin/accounts/admins";
    private final Api api;
    private final boolean team;
    private String editing;
    private int page;

    public AccountAdminForm(Api api) { this(api, false); }

    public AccountAdminForm(Api api, boolean team) {
        this.api = api;
        this.team = team;
        initComponents();
        if (team) {
            putClientProperty("route", "AdminTeam");
            lblTitle.setText("Quản trị viên");
            btnProfile.setText("Xem chi tiết");
            ((javax.swing.table.DefaultTableModel)tblAccounts.getModel()).setColumnIdentifiers(
                    new String[]{"Họ và tên", "Email", "Xác minh", "Hoạt động", "Ngày tạo"});
            tblAccounts.getSelectionModel().addListSelectionListener(e -> updateActions());
        }
        btnPrev.setVisible(!team);
        btnNext.setVisible(!team);
        btnUnlock.setVisible(!team);
        btnEditAdmin.setVisible(team);
        btnDeleteAdmin.setVisible(team);
        closeEditor();
        load();
    }

    private void updateActions() {
        if (!team) return;
        JsonNode a = Ui.selected(tblAccounts);
        boolean ready = a != null && !pnlCreate.isVisible();
        btnProfile.setEnabled(ready);
        btnEditAdmin.setEnabled(ready);
        btnDeleteAdmin.setEnabled(ready && !api.isMe(a.get("memberId")));
        btnDeleteAdmin.setToolTipText(a != null && api.isMe(a.get("memberId")) ? "Không thể tự xóa" : null);
    }

    private void closeEditor() {
        editing = null;
        pnlCreate.setVisible(false);
        btnAddAdmin.setVisible(team);
        tblAccounts.setEnabled(true);
        txtAdminName.setText("");
        txtAdminEmail.setText("");
        txtBio.setText("");
        updateActions();
        revalidate();
        repaint();
    }

    private void editor(JsonNode a, boolean view) {
        boolean adding = a == null;
        editing = adding ? null : a.get("memberId").asText();
        lblCreate.setText(adding ? "Thêm quản trị viên" : view ? "Thông tin quản trị viên" : "Chỉnh sửa quản trị viên");
        lblAdminEmail.setText(adding ? "Email chưa đăng ký" : "Email đăng nhập");
        txtAdminName.setText(adding ? "" : a.path("displayName").asText());
        txtAdminName.setEditable(!view);
        txtAdminEmail.setText(adding ? "" : a.path("email").asText());
        txtAdminEmail.setEditable(adding);
        txtBio.setText(adding ? "" : a.path("bio").asText(""));
        txtBio.setCaretPosition(0);
        lblBio.setVisible(!adding);
        scrBio.setVisible(!adding);
        txtBio.setEditable(!view);
        lblHelp.setText(adding ? "Chủ email chọn Quên mật khẩu để nhận OTP và đặt mật khẩu đầu tiên."
                : view ? "Ngày tạo " + Ui.time(a.get("createdAt")) + "   ·   "
                    + (a.path("emailVerified").asBoolean() ? "Đã xác minh email" : "Chưa xác minh email")
                : "Giới thiệu tối đa 500 ký tự. Chủ tài khoản đổi email trong Cài đặt bằng OTP.");
        btnCancelAdmin.setText(view ? "Đóng" : "Hủy");
        btnCreateAdmin.setText(adding ? "Tạo tài khoản" : "Lưu thay đổi");
        btnCreateAdmin.setVisible(!view);
        btnAddAdmin.setVisible(false);
        tblAccounts.setEnabled(false);
        pnlCreate.setVisible(true);
        updateActions();
        revalidate();
        repaint();
        if (!view) txtAdminName.requestFocusInWindow();
    }

    private void openSelected(boolean view) {
        JsonNode a = Ui.need(tblAccounts);
        if (a != null) Ui.run(this, () -> api.get(TEAM + "/" + a.get("memberId").asText()), detail -> editor(detail,view));
    }

    private void load() {
        if (team) {
            Ui.run(this, () -> api.get(TEAM), rows -> {
                Ui.fill(tblAccounts, rows, a -> new Object[]{
                    Ui.text(a.get("displayName")) + (api.isMe(a.get("memberId")) ? " (bạn)" : ""),
                    Ui.text(a.get("email")), a.path("emailVerified").asBoolean() ? "Đã xác minh" : "Chưa xác minh",
                    a.path("online").asBoolean() ? "Trực tuyến" : Ui.blank(a.get("seenAt")) ? "Chưa đăng nhập" : Ui.time(a.get("seenAt")),
                    Ui.time(a.get("createdAt"))});
                MainForm main = MainForm.of(this);
                if (main != null) {
                    for (JsonNode a : rows) if (api.isMe(a.get("memberId"))) main.showAccountName(a.path("displayName").asText());
                }
                lblPage.setText(rows.size() + " quản trị viên");
                if (!rows.isEmpty() && tblAccounts.getSelectedRow() < 0) tblAccounts.setRowSelectionInterval(0,0);
                updateActions();
            });
            return;
        }
        Ui.run(this, () -> api.get("/admin/accounts" + Api.query("page", page, "size", 20)), rows -> {
            Ui.fill(tblAccounts, rows, a -> new Object[]{Ui.text(a.get("email")), a.get("role").asText().equals("ADMIN") ? "Quản trị viên" : "Thành viên",
                Ui.vi(a.get("accountStatus")), a.get("online").asBoolean() ? "Đang mở" : Ui.time(a.get("seenAt")), Ui.time(a.get("createdAt"))});
            lblPage.setText("Trang " + (page + 1));
            btnPrev.setEnabled(page > 0);
            btnNext.setEnabled(rows.size() == 20);
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        btnAddAdmin = new javax.swing.JButton();
        pnlCreate = new javax.swing.JPanel();
        lblCreate = new javax.swing.JLabel();
        lblAdminName = new javax.swing.JLabel();
        txtAdminName = new javax.swing.JTextField();
        lblAdminEmail = new javax.swing.JLabel();
        txtAdminEmail = new javax.swing.JTextField();
        lblBio = new javax.swing.JLabel();
        scrBio = new javax.swing.JScrollPane();
        txtBio = new javax.swing.JTextArea();
        lblHelp = new javax.swing.JLabel();
        btnCancelAdmin = new javax.swing.JButton();
        btnCreateAdmin = new javax.swing.JButton();
        lblTitle = new javax.swing.JLabel();
        scrAccounts = new javax.swing.JScrollPane();
        tblAccounts = new javax.swing.JTable();
        btnUnlock = new javax.swing.JButton();
        btnProfile = new javax.swing.JButton();
        btnEditAdmin = new javax.swing.JButton();
        btnDeleteAdmin = new javax.swing.JButton();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Quản lý tài khoản");

        btnAddAdmin.setBackground(new java.awt.Color(8, 126, 115));
        btnAddAdmin.setForeground(new java.awt.Color(255, 255, 255));
        btnAddAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAddAdmin.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/plus-w.png"))); // NOI18N
        btnAddAdmin.setText("Thêm quản trị viên");
        btnAddAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAddAdminActionPerformed(evt);
            }
        });

        pnlCreate.setBackground(new java.awt.Color(241, 248, 247));

        lblCreate.setForeground(new java.awt.Color(7, 111, 101));
        lblCreate.setFont(new java.awt.Font("Segoe UI", 1, 17)); // NOI18N
        lblCreate.setText("Thêm quản trị viên");

        lblAdminName.setForeground(new java.awt.Color(23, 47, 60));
        lblAdminName.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblAdminName.setText("Tên hiển thị");

        txtAdminName.setForeground(new java.awt.Color(23, 47, 60));
        txtAdminName.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        lblAdminEmail.setForeground(new java.awt.Color(23, 47, 60));
        lblAdminEmail.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblAdminEmail.setText("Email chưa đăng ký");

        txtAdminEmail.setForeground(new java.awt.Color(23, 47, 60));
        txtAdminEmail.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        lblBio.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        lblBio.setText("Giới thiệu");
        txtBio.setLineWrap(true);
        txtBio.setWrapStyleWord(true);
        txtBio.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        scrBio.setViewportView(txtBio);

        lblHelp.setForeground(new java.awt.Color(83, 104, 118));
        lblHelp.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHelp.setText("Người nhận chọn “Quên mật khẩu” ở màn hình đăng nhập để lấy OTP và đặt mật khẩu.");

        btnCancelAdmin.setBackground(new java.awt.Color(255, 255, 255));
        btnCancelAdmin.setForeground(new java.awt.Color(7, 111, 101));
        btnCancelAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCancelAdmin.setText("Hủy");
        btnCancelAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCancelAdminActionPerformed(evt);
            }
        });

        btnCreateAdmin.setBackground(new java.awt.Color(8, 126, 115));
        btnCreateAdmin.setForeground(new java.awt.Color(255, 255, 255));
        btnCreateAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCreateAdmin.setText("Tạo tài khoản");
        btnCreateAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCreateAdminActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlCreateLayout = new javax.swing.GroupLayout(pnlCreate);
        pnlCreate.setLayout(pnlCreateLayout);
        pnlCreateLayout.setHorizontalGroup(
            pnlCreateLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlCreateLayout.createSequentialGroup()
                    .addGap(16, 16, 16)
                    .addGroup(pnlCreateLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(lblCreate)
                        .addGroup(pnlCreateLayout.createSequentialGroup()
                            .addGroup(pnlCreateLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(lblAdminName)
                                .addComponent(txtAdminName, 120, 225, Short.MAX_VALUE))
                            .addGap(14, 14, 14)
                            .addGroup(pnlCreateLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                                .addComponent(lblAdminEmail)
                                .addComponent(txtAdminEmail, 120, 330, Short.MAX_VALUE)))
                        .addComponent(lblBio)
                        .addComponent(scrBio, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(lblHelp)
                        .addGroup(pnlCreateLayout.createSequentialGroup()
                            .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(btnCancelAdmin)
                            .addGap(8, 8, 8)
                            .addComponent(btnCreateAdmin)))
                    .addGap(16, 16, 16))
        );
        pnlCreateLayout.setVerticalGroup(
            pnlCreateLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pnlCreateLayout.createSequentialGroup()
                    .addGap(14, 14, 14)
                    .addComponent(lblCreate)
                    .addGap(12, 12, 12)
                    .addGroup(pnlCreateLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(lblAdminName)
                        .addComponent(lblAdminEmail))
                    .addGap(5, 5, 5)
                    .addGroup(pnlCreateLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(txtAdminName, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(txtAdminEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(8, 8, 8)
                    .addComponent(lblBio)
                    .addComponent(scrBio, javax.swing.GroupLayout.PREFERRED_SIZE, 62, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblHelp)
                    .addGap(9, 9, 9)
                    .addGroup(pnlCreateLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                        .addComponent(btnCancelAdmin, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addComponent(btnCreateAdmin, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                    .addGap(14, 14, 14))
        );

        tblAccounts.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Email", "Vai trò", "Trạng thái", "Trực tuyến", "Ngày tạo"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblAccounts.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblAccounts.setForeground(new java.awt.Color(23, 47, 60));
        tblAccounts.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblAccounts.setRowHeight(36);
        tblAccounts.setShowVerticalLines(false);
        tblAccounts.setFillsViewportHeight(true);
        tblAccounts.setGridColor(new java.awt.Color(223, 232, 235));
        tblAccounts.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblAccounts.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrAccounts.setViewportView(tblAccounts);

        btnUnlock.setBackground(new java.awt.Color(8, 126, 115));
        btnUnlock.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnUnlock.setForeground(new java.awt.Color(255, 255, 255));
        btnUnlock.setText("Mở khóa");
        btnUnlock.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUnlockActionPerformed(evt);
            }
        });

        btnProfile.setBackground(new java.awt.Color(255, 255, 255));
        btnProfile.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnProfile.setForeground(new java.awt.Color(7, 111, 101));
        btnProfile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/user-t.png"))); // NOI18N
        btnProfile.setText("Xem hồ sơ");
        btnProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProfileActionPerformed(evt);
            }
        });

        btnEditAdmin.setBackground(new java.awt.Color(255, 255, 255));
        btnEditAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnEditAdmin.setForeground(new java.awt.Color(7, 111, 101));
        btnEditAdmin.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/edit-t.png"))); // NOI18N
        btnEditAdmin.setText("Chỉnh sửa");
        btnEditAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEditAdminActionPerformed(evt);
            }
        });

        btnDeleteAdmin.setBackground(new java.awt.Color(255, 255, 255));
        btnDeleteAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnDeleteAdmin.setForeground(new java.awt.Color(177, 55, 59));
        btnDeleteAdmin.setText("Xóa");
        btnDeleteAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDeleteAdminActionPerformed(evt);
            }
        });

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

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblTitle)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnAddAdmin))
                    .addComponent(pnlCreate, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(scrAccounts, 0, 600, Short.MAX_VALUE)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(btnUnlock)
                        .addGap(9, 9, 9)
                        .addComponent(btnProfile)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnEditAdmin)
                        .addGap(9, 9, 9)
                        .addComponent(btnDeleteAdmin)
                        .addGap(9, 9, 9)
                        .addComponent(btnPrev)
                        .addGap(9, 9, 9)
                        .addComponent(lblPage)
                        .addGap(9, 9, 9)
                        .addComponent(btnNext)))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblTitle)
                    .addComponent(btnAddAdmin, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(8, 8, 8)
                .addComponent(pnlCreate, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(8, 8, 8)
                .addComponent(scrAccounts, 0, 440, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnUnlock, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnProfile, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnEditAdmin, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnDeleteAdmin, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnPrev, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPage)
                    .addComponent(btnNext, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnAddAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAddAdminActionPerformed
        editor(null, false);
    }//GEN-LAST:event_btnAddAdminActionPerformed

    private void btnCancelAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCancelAdminActionPerformed
        closeEditor();
    }//GEN-LAST:event_btnCancelAdminActionPerformed

    private void btnCreateAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCreateAdminActionPerformed
        String name = txtAdminName.getText().strip();
        String email = txtAdminEmail.getText().strip();
        if (name.codePointCount(0, name.length()) < 2 || name.codePointCount(0, name.length()) > 80) {
            Ui.info(this, "Nhập tên hiển thị từ 2 đến 80 ký tự.");
            txtAdminName.requestFocusInWindow();
            return;
        }
        if (editing != null) {
            String bio = txtBio.getText().strip();
            String id = editing;
            Ui.act(this, () -> api.put(TEAM + "/" + id, Api.body("displayName", name, "bio", bio)), () -> {
                closeEditor();
                load();
            });
            return;
        }
        if (email.length() > 254 || !email.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+")) {
            Ui.info(this, "Nhập địa chỉ email hợp lệ.");
            txtAdminEmail.requestFocusInWindow();
            return;
        }
        if (!Ui.ask(this, "Cấp toàn quyền quản trị cho " + name + "?\nKiểm tra kỹ địa chỉ " + email
                + "\nChủ hộp thư này sẽ tự đặt mật khẩu bằng OTP.")) return;
        btnCreateAdmin.setEnabled(false);
        Ui.run(this, () -> api.post(TEAM, Api.body("displayName", name, "email", email)), result -> {
            btnCreateAdmin.setEnabled(true);
            closeEditor();
            page = 0;
            load();
            Ui.info(this, "Đã tạo quản trị viên " + email + ".\nỞ màn hình đăng nhập, chủ email chọn Quên mật khẩu,"
                    + "\nnhấn Gửi mã OTP rồi nhập mã 6 số để đặt mật khẩu đầu tiên.");
        }, error -> btnCreateAdmin.setEnabled(true));
    }//GEN-LAST:event_btnCreateAdminActionPerformed

    private void btnUnlockActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUnlockActionPerformed
        JsonNode account = Ui.need(tblAccounts);
        if (account != null) Ui.act(this, () -> api.post("/admin/accounts/" + account.get("memberId").asText() + "/unlock", null), this::load);
    }//GEN-LAST:event_btnUnlockActionPerformed

    private void btnEditAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEditAdminActionPerformed
        openSelected(false);
    }//GEN-LAST:event_btnEditAdminActionPerformed

    private void btnDeleteAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDeleteAdminActionPerformed
        JsonNode account = Ui.need(tblAccounts);
        if (account == null || api.isMe(account.get("memberId"))) return;
        if (Ui.ask(this, "Xóa quản trị viên " + Ui.text(account.get("displayName")) + " (" + Ui.text(account.get("email"))
                + ")?\nTài khoản sẽ mất quyền đăng nhập. Lịch sử được giữ lại và email không thể dùng lại.")) {
            Ui.act(this, () -> api.delete(TEAM + "/" + account.get("memberId").asText()), this::load);
        }
    }//GEN-LAST:event_btnDeleteAdminActionPerformed

    private void btnProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnProfileActionPerformed
        if (team) { openSelected(true); return; }
        JsonNode account = Ui.need(tblAccounts);
        if (account != null) MemberForm.showDialog(this, api, account.get("memberId").asText());
    }//GEN-LAST:event_btnProfileActionPerformed

    private void btnPrevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevActionPerformed
        page--;
        load();
    }//GEN-LAST:event_btnPrevActionPerformed

    private void btnNextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextActionPerformed
        page++;
        load();
    }//GEN-LAST:event_btnNextActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAddAdmin;
    private javax.swing.JPanel pnlCreate;
    private javax.swing.JLabel lblCreate;
    private javax.swing.JLabel lblAdminName;
    private javax.swing.JTextField txtAdminName;
    private javax.swing.JLabel lblAdminEmail;
    private javax.swing.JTextField txtAdminEmail;
    private javax.swing.JLabel lblBio;
    private javax.swing.JScrollPane scrBio;
    private javax.swing.JTextArea txtBio;
    private javax.swing.JLabel lblHelp;
    private javax.swing.JButton btnCancelAdmin;
    private javax.swing.JButton btnCreateAdmin;
    private javax.swing.JButton btnNext;
    private javax.swing.JButton btnEditAdmin;
    private javax.swing.JButton btnDeleteAdmin;
    private javax.swing.JButton btnPrev;
    private javax.swing.JButton btnProfile;
    private javax.swing.JButton btnUnlock;
    private javax.swing.JLabel lblPage;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JScrollPane scrAccounts;
    private javax.swing.JTable tblAccounts;
    // End of variables declaration//GEN-END:variables
}
