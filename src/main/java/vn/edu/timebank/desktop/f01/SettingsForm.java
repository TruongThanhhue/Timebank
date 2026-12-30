package vn.edu.timebank.desktop.f01;

import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.Ui;
import java.awt.BorderLayout;
import javax.swing.*;
import static vn.edu.timebank.desktop.Style.*;

/** F01 · Cài đặt: email, mật khẩu, hủy tài khoản. */
public class SettingsForm extends javax.swing.JPanel {
    private final Api api;
    private String address, pending;

    public SettingsForm(Api api) {this(api,"SettingsForm");}

    public SettingsForm(Api api,String page) {
        this.api=api;
        initComponents();
        String[] pages={"SettingsForm","password","DisplaySettings","preferences","close"};
        if (api.isAdmin()) {
            tabs.remove(pnlClose);
            tabs.remove(pnlPreferences);
            lblStart.setVisible(false);
            start.setVisible(false);
            lblRadius.setVisible(false);
            radius.setVisible(false);
        }
        int index=Math.max(0,java.util.Arrays.asList(pages).indexOf(page));
        if (index >= tabs.getTabCount()) index=0;
        putClientProperty("route",api.isAdmin() ? "SettingsForm" : pages[index]);
        tabs.setSelectedIndex(index);
        tabs.addChangeListener(e -> {
            putClientProperty("route",api.isAdmin() ? "SettingsForm" : pages[tabs.getSelectedIndex()]);
            var main=MainForm.of(this);
            if(main!=null)main.syncMenu(this);
        });
        Ui.options(theme,"light","Sáng","dark","Tối");
        Ui.choose(theme,PREF.getBoolean("dark",false)?"dark":"light");
        Ui.options(size,"90","Nhỏ","100","Vừa","112","Lớn","125","Rất lớn");
        Ui.choose(size,PREF.get("size","100"));
        if (api.isAdmin()) {
            load();
            return;
        }
        Ui.options(start,"home","Trang chủ","profile","Hồ sơ","jobs","Việc làm","chat","Tin nhắn","schedule","Đặt lịch");
        Ui.choose(start,PREF.get("start","home"));
        Ui.options(radius,"3","3 km","8","8 km","15","15 km","30","30 km","50","50 km");
        Ui.choose(radius,PREF.get("radius","8"));
        Ui.options(skill,"","Không ưu tiên");
        btnSavePreferences.setEnabled(false);
        Ui.run(this,()->api.get("/profile/me"),me->{
            for(var s:me.path("skills"))skill.addItem(new Ui.Item(s.path("skillCode").asText(),Ui.text(s.get("name"))));
            Ui.choose(skill,Ui.text(me.get("preferredSkill")));
            employer.setSelected(me.path("showEmployer").asBoolean());btnSavePreferences.setEnabled(true);
        });
        load();
    }

    private void load() {
        btnVerify.setEnabled(false);
        btnChangeOtp.setEnabled(false);
        btnSend.setEnabled(false);
        Ui.run(this, () -> api.get("/account"), a -> {
            address = Ui.text(a.get("email"));
            pending = Ui.text(a.get("newEmail"));
            boolean verified = a.get("emailVerified").asBoolean();
            lblEmail.setText(Ui.text(a.get("email")) + (verified ? " · đã xác minh" : " · chưa xác minh")
                    + (Ui.blank(a.get("newEmail")) ? "" : " · đang chờ xác nhận " + Ui.text(a.get("newEmail"))));
            btnSend.setEnabled(!verified);
            btnVerify.setEnabled(!verified);
            btnChangeOtp.setEnabled(!pending.isBlank());
            lblEmail.setToolTipText(lblEmail.getText());
        });
    }

    private void loginAgain(String message) {
        Ui.info(this, message);
        new LoginForm().setVisible(true);
        MainForm.of(this).dispose();
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        tabs = new javax.swing.JTabbedPane();
        pnlEmail = new javax.swing.JPanel();
        lblEmail = new javax.swing.JLabel();
        btnSend = new javax.swing.JButton();
        btnVerify = new javax.swing.JButton();
        btnChangeOtp = new javax.swing.JButton();
        lblNewEmail = new javax.swing.JLabel();
        txtNewEmail = new javax.swing.JTextField();
        lblCheck = new javax.swing.JLabel();
        txtCheck = new javax.swing.JPasswordField();
        btnEmail = new javax.swing.JButton();
        pnlPassword = new javax.swing.JPanel();
        lblOld = new javax.swing.JLabel();
        txtOld = new javax.swing.JPasswordField();
        lblNew = new javax.swing.JLabel();
        txtNew = new javax.swing.JPasswordField();
        btnPassword = new javax.swing.JButton();
        pnlDisplay = new javax.swing.JPanel();
        lblTheme = new javax.swing.JLabel();
        theme = new javax.swing.JComboBox<>();
        lblSize = new javax.swing.JLabel();
        size = new javax.swing.JComboBox<>();
        lblStart = new javax.swing.JLabel();
        start = new javax.swing.JComboBox<>();
        lblRadius = new javax.swing.JLabel();
        radius = new javax.swing.JComboBox<>();
        btnSaveDisplay = new javax.swing.JButton();
        pnlPreferences = new javax.swing.JPanel();
        lblPreferred = new javax.swing.JLabel();
        skill = new javax.swing.JComboBox<>();
        employer = new javax.swing.JCheckBox();
        btnSavePreferences = new javax.swing.JButton();
        pnlClose = new javax.swing.JPanel();
        lblClose = new javax.swing.JLabel();
        btnClose = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Cài đặt");

        tabs.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N

        pnlEmail.setBackground(new java.awt.Color(255, 255, 255));

        lblEmail.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblEmail.setForeground(new java.awt.Color(23, 47, 60));
        lblEmail.setText("Địa chỉ email · Trạng thái xác minh");

        btnSend.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSend.setForeground(new java.awt.Color(7, 111, 101));
        btnSend.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/send-t.png"))); // NOI18N
        btnSend.setText("Gửi OTP xác minh");
        btnSend.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSendActionPerformed(evt);
            }
        });

        btnVerify.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnVerify.setForeground(new java.awt.Color(7, 111, 101));
        btnVerify.setText("Nhập OTP xác minh");
        btnVerify.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnVerifyActionPerformed(evt);
            }
        });

        btnChangeOtp.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnChangeOtp.setForeground(new java.awt.Color(7, 111, 101));
        btnChangeOtp.setText("Nhập OTP đổi email");
        btnChangeOtp.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnChangeOtpActionPerformed(evt);
            }
        });

        lblNewEmail.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblNewEmail.setForeground(new java.awt.Color(23, 47, 60));
        lblNewEmail.setText("Email mới");

        txtNewEmail.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtNewEmail.setForeground(new java.awt.Color(23, 47, 60));

        lblCheck.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblCheck.setForeground(new java.awt.Color(23, 47, 60));
        lblCheck.setText("Mật khẩu hiện tại");

        txtCheck.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtCheck.setForeground(new java.awt.Color(23, 47, 60));

        btnEmail.setBackground(new java.awt.Color(8, 126, 115));
        btnEmail.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnEmail.setForeground(new java.awt.Color(255, 255, 255));
        btnEmail.setText("Gửi OTP đổi email");
        btnEmail.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEmailActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlEmailLayout = new javax.swing.GroupLayout(pnlEmail);
        pnlEmail.setLayout(pnlEmailLayout);
        pnlEmailLayout.setHorizontalGroup(
            pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlEmailLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblEmail, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlEmailLayout.createSequentialGroup()
                        .addComponent(btnSend)
                        .addGap(9, 9, 9)
                        .addComponent(btnVerify))
                    .addGroup(pnlEmailLayout.createSequentialGroup()
                        .addGroup(pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblNewEmail)
                            .addComponent(lblCheck))
                        .addGap(9, 9, 9)
                        .addGroup(pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txtNewEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 260, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txtCheck, javax.swing.GroupLayout.PREFERRED_SIZE, 260, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addGroup(pnlEmailLayout.createSequentialGroup()
                        .addComponent(btnEmail)
                        .addGap(9, 9, 9)
                        .addComponent(btnChangeOtp)))
                .addGap(16, 16, 16))
        );
        pnlEmailLayout.setVerticalGroup(
            pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlEmailLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblEmail)
                .addGap(10, 10, 10)
                .addGroup(pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnSend, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnVerify, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblNewEmail)
                    .addComponent(txtNewEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblCheck)
                    .addComponent(txtCheck, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlEmailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnEmail, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnChangeOtp, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16))
        );

        tabs.addTab("Email", pnlEmail);

        pnlPassword.setBackground(new java.awt.Color(255, 255, 255));

        lblOld.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblOld.setForeground(new java.awt.Color(23, 47, 60));
        lblOld.setText("Mật khẩu hiện tại");

        txtOld.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtOld.setForeground(new java.awt.Color(23, 47, 60));

        lblNew.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblNew.setForeground(new java.awt.Color(23, 47, 60));
        lblNew.setText("Mật khẩu mới");

        txtNew.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtNew.setForeground(new java.awt.Color(23, 47, 60));

        btnPassword.setBackground(new java.awt.Color(8, 126, 115));
        btnPassword.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPassword.setForeground(new java.awt.Color(255, 255, 255));
        btnPassword.setText("Đổi mật khẩu");
        btnPassword.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPasswordActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlPasswordLayout = new javax.swing.GroupLayout(pnlPassword);
        pnlPassword.setLayout(pnlPasswordLayout);
        pnlPasswordLayout.setHorizontalGroup(
            pnlPasswordLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPasswordLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlPasswordLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlPasswordLayout.createSequentialGroup()
                        .addGroup(pnlPasswordLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblOld)
                            .addComponent(lblNew))
                        .addGap(9, 9, 9)
                        .addGroup(pnlPasswordLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(txtOld, javax.swing.GroupLayout.PREFERRED_SIZE, 260, javax.swing.GroupLayout.PREFERRED_SIZE)
                            .addComponent(txtNew, javax.swing.GroupLayout.PREFERRED_SIZE, 260, javax.swing.GroupLayout.PREFERRED_SIZE)))
                    .addComponent(btnPassword))
                .addGap(16, 16, 16))
        );
        pnlPasswordLayout.setVerticalGroup(
            pnlPasswordLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPasswordLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlPasswordLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblOld)
                    .addComponent(txtOld, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addGroup(pnlPasswordLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblNew)
                    .addComponent(txtNew, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10)
                .addComponent(btnPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(16, 16, 16))
        );

        tabs.addTab("Mật khẩu", pnlPassword);

        pnlDisplay.setBackground(new java.awt.Color(255, 255, 255));

        lblTheme.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblTheme.setForeground(new java.awt.Color(23, 47, 60));
        lblTheme.setText("Giao diện");

        theme.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        lblSize.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblSize.setForeground(new java.awt.Color(23, 47, 60));
        lblSize.setText("Cỡ chữ");

        size.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        lblStart.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblStart.setForeground(new java.awt.Color(23, 47, 60));
        lblStart.setText("Trang mở sau khi đăng nhập");

        start.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        lblRadius.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblRadius.setForeground(new java.awt.Color(23, 47, 60));
        lblRadius.setText("Bán kính tìm việc ở gần");

        radius.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        btnSaveDisplay.setBackground(new java.awt.Color(8, 126, 115));
        btnSaveDisplay.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSaveDisplay.setForeground(new java.awt.Color(255, 255, 255));
        btnSaveDisplay.setText("Lưu tùy chọn");
        btnSaveDisplay.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSaveDisplayActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlDisplayLayout = new javax.swing.GroupLayout(pnlDisplay);
        pnlDisplay.setLayout(pnlDisplayLayout);
        pnlDisplayLayout.setHorizontalGroup(
            pnlDisplayLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDisplayLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlDisplayLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlDisplayLayout.createSequentialGroup()
                        .addComponent(lblTheme, javax.swing.GroupLayout.PREFERRED_SIZE, 248, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(theme, 150, 300, Short.MAX_VALUE))
                    .addGroup(pnlDisplayLayout.createSequentialGroup()
                        .addComponent(lblSize, javax.swing.GroupLayout.PREFERRED_SIZE, 248, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(size, 150, 300, Short.MAX_VALUE))
                    .addGroup(pnlDisplayLayout.createSequentialGroup()
                        .addComponent(lblStart, javax.swing.GroupLayout.PREFERRED_SIZE, 248, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(start, 150, 300, Short.MAX_VALUE))
                    .addGroup(pnlDisplayLayout.createSequentialGroup()
                        .addComponent(lblRadius, javax.swing.GroupLayout.PREFERRED_SIZE, 248, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(radius, 150, 300, Short.MAX_VALUE))
                    .addGroup(pnlDisplayLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnSaveDisplay)))
                .addGap(20, 20, 20))
        );
        pnlDisplayLayout.setVerticalGroup(
            pnlDisplayLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDisplayLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlDisplayLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblTheme)
                    .addComponent(theme, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16)
                .addGroup(pnlDisplayLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblSize)
                    .addComponent(size, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16)
                .addGroup(pnlDisplayLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblStart)
                    .addComponent(start, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16)
                .addGroup(pnlDisplayLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblRadius)
                    .addComponent(radius, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16)
                .addComponent(btnSaveDisplay, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 20, Short.MAX_VALUE))
        );

        tabs.addTab("Hiển thị", pnlDisplay);

        pnlPreferences.setBackground(new java.awt.Color(255, 255, 255));

        lblPreferred.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblPreferred.setForeground(new java.awt.Color(23, 47, 60));
        lblPreferred.setText("Kỹ năng ưu tiên");

        skill.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N

        employer.setBackground(new java.awt.Color(255, 255, 255));
        employer.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        employer.setForeground(new java.awt.Color(23, 47, 60));
        employer.setText("Hiện tên tôi khi tin của tôi được gợi ý cho người khác");

        btnSavePreferences.setBackground(new java.awt.Color(8, 126, 115));
        btnSavePreferences.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnSavePreferences.setForeground(new java.awt.Color(255, 255, 255));
        btnSavePreferences.setText("Lưu tùy chọn");
        btnSavePreferences.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSavePreferencesActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlPreferencesLayout = new javax.swing.GroupLayout(pnlPreferences);
        pnlPreferences.setLayout(pnlPreferencesLayout);
        pnlPreferencesLayout.setHorizontalGroup(
            pnlPreferencesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPreferencesLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlPreferencesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlPreferencesLayout.createSequentialGroup()
                        .addComponent(lblPreferred, javax.swing.GroupLayout.PREFERRED_SIZE, 220, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addComponent(skill, 0, 330, Short.MAX_VALUE))
                    .addComponent(employer)
                    .addGroup(pnlPreferencesLayout.createSequentialGroup()
                        .addGap(0, 0, Short.MAX_VALUE)
                        .addComponent(btnSavePreferences)))
                .addGap(20, 20, 20))
        );
        pnlPreferencesLayout.setVerticalGroup(
            pnlPreferencesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPreferencesLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlPreferencesLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblPreferred)
                    .addComponent(skill, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(16, 16, 16)
                .addComponent(employer)
                .addGap(16, 16, 16)
                .addComponent(btnSavePreferences, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 20, Short.MAX_VALUE))
        );

        tabs.addTab("Mở rộng", pnlPreferences);

        pnlClose.setBackground(new java.awt.Color(255, 255, 255));

        lblClose.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblClose.setForeground(new java.awt.Color(23, 47, 60));
        lblClose.setText("Còn nợ, còn ký quỹ hoặc hợp đồng đang làm thì chưa hủy được. Muốn mở lại, dùng Quên mật khẩu.");

        btnClose.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnClose.setForeground(new java.awt.Color(7, 111, 101));
        btnClose.setText("Hủy tài khoản");
        btnClose.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlCloseLayout = new javax.swing.GroupLayout(pnlClose);
        pnlClose.setLayout(pnlCloseLayout);
        pnlCloseLayout.setHorizontalGroup(
            pnlCloseLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCloseLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlCloseLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblClose, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnClose))
                .addGap(16, 16, 16))
        );
        pnlCloseLayout.setVerticalGroup(
            pnlCloseLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCloseLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblClose)
                .addGap(10, 10, 10)
                .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(16, 16, 16))
        );

        tabs.addTab("Hủy tài khoản", pnlClose);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addComponent(tabs, 580, 800, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblTitle)
                .addGap(16, 16, 16)
                .addComponent(tabs, 280, 405, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnSendActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSendActionPerformed
        Ui.act(this, () -> api.post("/account/verification", null), () -> enterOtp(address, false, true));
    }//GEN-LAST:event_btnSendActionPerformed

    private void btnVerifyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnVerifyActionPerformed
        enterOtp(address, false, false);
    }//GEN-LAST:event_btnVerifyActionPerformed

    private void btnChangeOtpActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnChangeOtpActionPerformed
        enterOtp(pending, true, false);
    }//GEN-LAST:event_btnChangeOtpActionPerformed

    private void enterOtp(String email, boolean change, boolean sent) {
        var dialog = new VerifyEmailForm(this, api, email, change, sent);
        dialog.setVisible(true);
        if (dialog.verified()) {
            if (change) Ui.info(this, "Đã đổi email đăng nhập thành " + email + ".");
            MainForm.of(this).refresh();
        }
        load();
    }

    private void btnEmailActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEmailActionPerformed
        String email = txtNewEmail.getText().trim(), password = new String(txtCheck.getPassword());
        Ui.act(this, () -> api.post("/account/email", Api.body("password", password, "newEmail", email)), () -> {
            txtCheck.setText("");
            txtNewEmail.setText("");
            enterOtp(email, true, true);
        });
    }//GEN-LAST:event_btnEmailActionPerformed

    private void btnPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPasswordActionPerformed
        String old = new String(txtOld.getPassword()), fresh = new String(txtNew.getPassword());
        Ui.act(this, () -> api.post("/account/password", Api.body("oldPassword", old, "newPassword", fresh)), () -> loginAgain("Đã đổi mật khẩu. Hãy đăng nhập lại."));
    }//GEN-LAST:event_btnPasswordActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        if (Ui.ask(this, "Hủy tài khoản " + api.name() + "?"))
            Ui.act(this, () -> api.post("/account/close", null), () -> loginAgain("Đã hủy tài khoản."));
    }//GEN-LAST:event_btnCloseActionPerformed

    private void btnSaveDisplayActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSaveDisplayActionPerformed
        PREF.putBoolean("dark", Ui.code(theme).equals("dark"));
        PREF.put("size",Ui.code(size));
        if (!api.isAdmin()) {
            PREF.put("start",Ui.code(start));
            PREF.put("radius",Ui.code(radius));
        }
        Ui.info(this,"Đã lưu trên máy này. Mở lại ứng dụng để đổi giao diện và cỡ chữ.");
    }//GEN-LAST:event_btnSaveDisplayActionPerformed

    private void btnSavePreferencesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSavePreferencesActionPerformed
        String code=Ui.code(skill);
        var prefs=Api.body("preferredSkill",code.isEmpty()?null:code,"showEmployer",employer.isSelected());
        Ui.run(this,()->api.put("/profile/me/preferences",prefs),r->Ui.info(this,"Đã lưu tùy chọn."));
    }//GEN-LAST:event_btnSavePreferencesActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnEmail;
    private javax.swing.JButton btnPassword;
    private javax.swing.JButton btnSaveDisplay;
    private javax.swing.JButton btnSavePreferences;
    private javax.swing.JButton btnSend;
    private javax.swing.JButton btnChangeOtp;
    private javax.swing.JButton btnVerify;
    private javax.swing.JCheckBox employer;
    private javax.swing.JLabel lblCheck;
    private javax.swing.JLabel lblClose;
    private javax.swing.JLabel lblEmail;
    private javax.swing.JLabel lblNew;
    private javax.swing.JLabel lblNewEmail;
    private javax.swing.JLabel lblOld;
    private javax.swing.JLabel lblPreferred;
    private javax.swing.JLabel lblRadius;
    private javax.swing.JLabel lblSize;
    private javax.swing.JLabel lblStart;
    private javax.swing.JLabel lblTheme;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlClose;
    private javax.swing.JPanel pnlDisplay;
    private javax.swing.JPanel pnlEmail;
    private javax.swing.JPanel pnlPassword;
    private javax.swing.JPanel pnlPreferences;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> radius;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> size;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> skill;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> start;
    private javax.swing.JTabbedPane tabs;
    private javax.swing.JComboBox<vn.edu.timebank.desktop.Ui.Item> theme;
    private javax.swing.JPasswordField txtCheck;
    private javax.swing.JPasswordField txtNew;
    private javax.swing.JTextField txtNewEmail;
    private javax.swing.JPasswordField txtOld;
    // End of variables declaration//GEN-END:variables
}
