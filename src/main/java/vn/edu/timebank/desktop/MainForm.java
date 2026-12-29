package vn.edu.timebank.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import javax.swing.JPanel;
import javax.swing.Timer;
import vn.edu.timebank.desktop.f01.AccountAdminForm;
import vn.edu.timebank.desktop.f01.LoginForm;
import vn.edu.timebank.desktop.f01.SettingsForm;
import vn.edu.timebank.desktop.f02.MatchJobForm;
import vn.edu.timebank.desktop.f03.ChatForm;
import vn.edu.timebank.desktop.f04.ScheduleForm;
import vn.edu.timebank.desktop.f05.RewardAdminForm;
import vn.edu.timebank.desktop.f05.RewardForm;
import vn.edu.timebank.desktop.f06.StatementForm;
import vn.edu.timebank.desktop.f07.RatingForm;
import vn.edu.timebank.desktop.f08.ReportAdminForm;
import vn.edu.timebank.desktop.f08.ReportForm;
import vn.edu.timebank.desktop.f09.ProfileForm;
import vn.edu.timebank.desktop.f10.AssistantForm;
import vn.edu.timebank.desktop.f11.CredentialAdminForm;
import vn.edu.timebank.desktop.f11.CredentialForm;
import vn.edu.timebank.desktop.f12.JobForm;
import vn.edu.timebank.desktop.f12.MyApplicationForm;
import vn.edu.timebank.desktop.f12.MyJobForm;
import vn.edu.timebank.desktop.f12.NearbyForm;
import vn.edu.timebank.desktop.f13.EscrowForm;
import vn.edu.timebank.desktop.f15.NotificationForm;
import vn.edu.timebank.desktop.f15.RiskForm;

/** Cửa sổ chính: thanh trên, menu bên trái, form đang mở nằm trong pnlContent. */
public class MainForm extends javax.swing.JFrame {
    private final Api api;
    private final Timer timer = new Timer(20000, e -> refresh());

    public MainForm(Api api) {
        this.api = api;
        initComponents();
        setTitle("TimeBank · " + api.name());
        lblName.setText(api.name());
        for (var c : new java.awt.Component[]{lblAdmin, btnAccountAdmin, btnCredentialAdmin, btnReportAdmin, btnRiskAdmin, btnRewardAdmin}) c.setVisible(api.isAdmin());
        scrMenu.getVerticalScrollBar().setUnitIncrement(16);
        setLocationRelativeTo(null);
        Ui.exitWhenLastClosed(this);
        open(new HomeForm(api));
        refresh();
        timer.start();
    }

    /** Cửa sổ chính đang chứa thành phần này, hoặc null nếu form đã đóng. */
    public static MainForm of(Component c) {
        var w = Ui.window(c);
        while (w != null && !(w instanceof MainForm)) w = w.getOwner();
        return (MainForm) w;
    }

    /** Thay form đang mở. Hộp thoại còn mở thì đóng hết. */
    public void open(JPanel form) {
        for (var dialog : getOwnedWindows()) dialog.dispose();
        pnlContent.removeAll();
        pnlContent.add(form);
        pnlContent.revalidate();
        pnlContent.repaint();
    }

    /** Số dư, số thông báo mới và báo đang trực tuyến. Tự chạy mỗi 20 giây, lỗi thì lần sau thử lại. */
    public final void refresh() {
        Ui.quiet(() -> {
            api.post("/account/presence", Api.body("online", true));
            return new JsonNode[]{api.get("/me/wallet"), api.get("/me/notifications/status")};
        }, r -> {
            lblCoin.setText(r[0].get("balance").asText() + " TimeCoin");
            int unread = r[1].get("unread").asInt();
            btnNotification.setText(unread == 0 ? "Thông báo" : "Thông báo (" + unread + ")");
        }, error -> {});
    }

    @Override public void dispose() {
        timer.stop();
        Ui.quiet(() -> api.post("/account/presence", Api.body("online", false)), r -> {}, error -> {});
        super.dispose();
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblLogo = new javax.swing.JLabel();
        lblName = new javax.swing.JLabel();
        lblCoin = new javax.swing.JLabel();
        btnWindow = new javax.swing.JButton();
        btnLogout = new javax.swing.JButton();
        scrMenu = new javax.swing.JScrollPane();
        pnlMenu = new javax.swing.JPanel();
        btnHome = new javax.swing.JButton();
        btnJobs = new javax.swing.JButton();
        btnMatch = new javax.swing.JButton();
        btnNearby = new javax.swing.JButton();
        btnMyJobs = new javax.swing.JButton();
        btnApplications = new javax.swing.JButton();
        btnChat = new javax.swing.JButton();
        btnSchedule = new javax.swing.JButton();
        btnEscrow = new javax.swing.JButton();
        btnStatement = new javax.swing.JButton();
        btnRating = new javax.swing.JButton();
        btnReward = new javax.swing.JButton();
        btnReport = new javax.swing.JButton();
        btnCredential = new javax.swing.JButton();
        btnProfile = new javax.swing.JButton();
        btnAssistant = new javax.swing.JButton();
        btnNotification = new javax.swing.JButton();
        btnSettings = new javax.swing.JButton();
        lblAdmin = new javax.swing.JLabel();
        btnAccountAdmin = new javax.swing.JButton();
        btnCredentialAdmin = new javax.swing.JButton();
        btnReportAdmin = new javax.swing.JButton();
        btnRiskAdmin = new javax.swing.JButton();
        btnRewardAdmin = new javax.swing.JButton();
        pnlContent = new javax.swing.JPanel();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("TimeBank");

        lblLogo.setFont(new java.awt.Font("Segoe UI", 1, 18)); // NOI18N
        lblLogo.setForeground(new java.awt.Color(15, 118, 110));
        lblLogo.setText("TimeBank");

        lblName.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblName.setText("…");

        lblCoin.setForeground(new java.awt.Color(180, 83, 9));
        lblCoin.setText("…");

        btnWindow.setText("Mở thêm cửa sổ");
        btnWindow.setToolTipText("Đăng nhập tài khoản thứ hai để thử cả người thuê và người làm");
        btnWindow.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnWindowActionPerformed(evt);
            }
        });

        btnLogout.setText("Đăng xuất");
        btnLogout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnLogoutActionPerformed(evt);
            }
        });

        btnHome.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnHome.setText("Trang chủ");
        btnHome.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHomeActionPerformed(evt);
            }
        });

        btnJobs.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnJobs.setText("Tìm việc");
        btnJobs.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnJobsActionPerformed(evt);
            }
        });

        btnMatch.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnMatch.setText("Việc hợp với tôi");
        btnMatch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMatchActionPerformed(evt);
            }
        });

        btnNearby.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNearby.setText("Việc ở gần");
        btnNearby.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNearbyActionPerformed(evt);
            }
        });

        btnMyJobs.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnMyJobs.setText("Tin tôi đăng");
        btnMyJobs.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMyJobsActionPerformed(evt);
            }
        });

        btnApplications.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnApplications.setText("Đơn tôi gửi");
        btnApplications.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnApplicationsActionPerformed(evt);
            }
        });

        btnChat.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnChat.setText("Tin nhắn");
        btnChat.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnChatActionPerformed(evt);
            }
        });

        btnSchedule.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnSchedule.setText("Đặt lịch");
        btnSchedule.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnScheduleActionPerformed(evt);
            }
        });

        btnEscrow.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnEscrow.setText("Ký quỹ & hợp đồng");
        btnEscrow.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEscrowActionPerformed(evt);
            }
        });

        btnStatement.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnStatement.setText("Ví & sao kê");
        btnStatement.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnStatementActionPerformed(evt);
            }
        });

        btnRating.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnRating.setText("Đánh giá");
        btnRating.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRatingActionPerformed(evt);
            }
        });

        btnReward.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnReward.setText("Ưu đãi");
        btnReward.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRewardActionPerformed(evt);
            }
        });

        btnReport.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnReport.setText("Tố cáo");
        btnReport.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReportActionPerformed(evt);
            }
        });

        btnCredential.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnCredential.setText("Chứng chỉ");
        btnCredential.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCredentialActionPerformed(evt);
            }
        });

        btnProfile.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnProfile.setText("Hồ sơ của tôi");
        btnProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProfileActionPerformed(evt);
            }
        });

        btnAssistant.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnAssistant.setText("Trợ lý");
        btnAssistant.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAssistantActionPerformed(evt);
            }
        });

        btnNotification.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNotification.setText("Thông báo");
        btnNotification.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNotificationActionPerformed(evt);
            }
        });

        btnSettings.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnSettings.setText("Cài đặt");
        btnSettings.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSettingsActionPerformed(evt);
            }
        });

        lblAdmin.setFont(new java.awt.Font("Segoe UI", 1, 12)); // NOI18N
        lblAdmin.setForeground(new java.awt.Color(100, 116, 139));
        lblAdmin.setText("Quản trị viên");

        btnAccountAdmin.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnAccountAdmin.setText("Tài khoản");
        btnAccountAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAccountAdminActionPerformed(evt);
            }
        });

        btnCredentialAdmin.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnCredentialAdmin.setText("Duyệt chứng chỉ");
        btnCredentialAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCredentialAdminActionPerformed(evt);
            }
        });

        btnReportAdmin.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnReportAdmin.setText("Xử lý tố cáo");
        btnReportAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReportAdminActionPerformed(evt);
            }
        });

        btnRiskAdmin.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnRiskAdmin.setText("Giám sát gian lận");
        btnRiskAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRiskAdminActionPerformed(evt);
            }
        });

        btnRewardAdmin.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnRewardAdmin.setText("Quản lý quà tặng");
        btnRewardAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRewardAdminActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlMenuLayout = new javax.swing.GroupLayout(pnlMenu);
        pnlMenu.setLayout(pnlMenuLayout);
        pnlMenuLayout.setHorizontalGroup(
            pnlMenuLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlMenuLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlMenuLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnHome, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnJobs, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnMatch, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnNearby, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnMyJobs, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnApplications, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnChat, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnSchedule, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnEscrow, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnStatement, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnRating, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnReward, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnReport, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnCredential, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnProfile, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnAssistant, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnNotification, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnSettings, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(lblAdmin)
                    .addComponent(btnAccountAdmin, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnCredentialAdmin, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnReportAdmin, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnRiskAdmin, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addComponent(btnRewardAdmin, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
                .addContainerGap())
        );
        pnlMenuLayout.setVerticalGroup(
            pnlMenuLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlMenuLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(btnHome)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnJobs)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnMatch)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnNearby)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnMyJobs)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnApplications)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnChat)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnSchedule)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnEscrow)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnStatement)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnRating)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnReward)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnReport)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnCredential)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnProfile)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnAssistant)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnNotification)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnSettings)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(lblAdmin)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnAccountAdmin)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnCredentialAdmin)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnReportAdmin)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnRiskAdmin)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnRewardAdmin)
                .addContainerGap())
        );

        scrMenu.setViewportView(pnlMenu);

        pnlContent.setLayout(new java.awt.BorderLayout());

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(lblLogo)
                        .addGap(18, 18, 18)
                        .addComponent(lblName)
                        .addGap(18, 18, 18)
                        .addComponent(lblCoin)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnWindow)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnLogout))
                    .addGroup(layout.createSequentialGroup()
                        .addComponent(scrMenu, javax.swing.GroupLayout.PREFERRED_SIZE, 190, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pnlContent, 0, 960, Short.MAX_VALUE)))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(lblLogo)
                    .addComponent(lblName)
                    .addComponent(lblCoin)
                    .addComponent(btnWindow)
                    .addComponent(btnLogout))
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrMenu, 0, 620, Short.MAX_VALUE)
                    .addComponent(pnlContent, 0, 620, Short.MAX_VALUE))
                .addContainerGap())
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnWindowActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnWindowActionPerformed
        new LoginForm().setVisible(true); // tài khoản thứ hai, để thử hai bên cùng lúc
    }//GEN-LAST:event_btnWindowActionPerformed

    private void btnLogoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnLogoutActionPerformed
        new LoginForm().setVisible(true);
        dispose();
    }//GEN-LAST:event_btnLogoutActionPerformed

    private void btnHomeActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHomeActionPerformed
        open(new HomeForm(api));
    }//GEN-LAST:event_btnHomeActionPerformed

    private void btnJobsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnJobsActionPerformed
        open(new JobForm(api));
    }//GEN-LAST:event_btnJobsActionPerformed

    private void btnMatchActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMatchActionPerformed
        open(new MatchJobForm(api));
    }//GEN-LAST:event_btnMatchActionPerformed

    private void btnNearbyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNearbyActionPerformed
        open(new NearbyForm(api));
    }//GEN-LAST:event_btnNearbyActionPerformed

    private void btnMyJobsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnMyJobsActionPerformed
        open(new MyJobForm(api));
    }//GEN-LAST:event_btnMyJobsActionPerformed

    private void btnApplicationsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnApplicationsActionPerformed
        open(new MyApplicationForm(api));
    }//GEN-LAST:event_btnApplicationsActionPerformed

    private void btnChatActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnChatActionPerformed
        open(new ChatForm(api, null));
    }//GEN-LAST:event_btnChatActionPerformed

    private void btnScheduleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnScheduleActionPerformed
        open(new ScheduleForm(api));
    }//GEN-LAST:event_btnScheduleActionPerformed

    private void btnEscrowActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnEscrowActionPerformed
        open(new EscrowForm(api));
    }//GEN-LAST:event_btnEscrowActionPerformed

    private void btnStatementActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnStatementActionPerformed
        open(new StatementForm(api));
    }//GEN-LAST:event_btnStatementActionPerformed

    private void btnRatingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRatingActionPerformed
        open(new RatingForm(api));
    }//GEN-LAST:event_btnRatingActionPerformed

    private void btnRewardActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRewardActionPerformed
        open(new RewardForm(api));
    }//GEN-LAST:event_btnRewardActionPerformed

    private void btnReportActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReportActionPerformed
        open(new ReportForm(api));
    }//GEN-LAST:event_btnReportActionPerformed

    private void btnCredentialActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCredentialActionPerformed
        open(new CredentialForm(api));
    }//GEN-LAST:event_btnCredentialActionPerformed

    private void btnProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnProfileActionPerformed
        open(new ProfileForm(api));
    }//GEN-LAST:event_btnProfileActionPerformed

    private void btnAssistantActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAssistantActionPerformed
        open(new AssistantForm(api));
    }//GEN-LAST:event_btnAssistantActionPerformed

    private void btnNotificationActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNotificationActionPerformed
        open(new NotificationForm(api));
    }//GEN-LAST:event_btnNotificationActionPerformed

    private void btnSettingsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnSettingsActionPerformed
        open(new SettingsForm(api));
    }//GEN-LAST:event_btnSettingsActionPerformed

    private void btnAccountAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAccountAdminActionPerformed
        open(new AccountAdminForm(api));
    }//GEN-LAST:event_btnAccountAdminActionPerformed

    private void btnCredentialAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCredentialAdminActionPerformed
        open(new CredentialAdminForm(api));
    }//GEN-LAST:event_btnCredentialAdminActionPerformed

    private void btnReportAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReportAdminActionPerformed
        open(new ReportAdminForm(api));
    }//GEN-LAST:event_btnReportAdminActionPerformed

    private void btnRiskAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRiskAdminActionPerformed
        open(new RiskForm(api));
    }//GEN-LAST:event_btnRiskAdminActionPerformed

    private void btnRewardAdminActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRewardAdminActionPerformed
        open(new RewardAdminForm(api));
    }//GEN-LAST:event_btnRewardAdminActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnAccountAdmin;
    private javax.swing.JButton btnApplications;
    private javax.swing.JButton btnAssistant;
    private javax.swing.JButton btnChat;
    private javax.swing.JButton btnCredential;
    private javax.swing.JButton btnCredentialAdmin;
    private javax.swing.JButton btnEscrow;
    private javax.swing.JButton btnHome;
    private javax.swing.JButton btnJobs;
    private javax.swing.JButton btnLogout;
    private javax.swing.JButton btnMatch;
    private javax.swing.JButton btnMyJobs;
    private javax.swing.JButton btnNearby;
    private javax.swing.JButton btnNotification;
    private javax.swing.JButton btnProfile;
    private javax.swing.JButton btnRating;
    private javax.swing.JButton btnReport;
    private javax.swing.JButton btnReportAdmin;
    private javax.swing.JButton btnReward;
    private javax.swing.JButton btnRewardAdmin;
    private javax.swing.JButton btnRiskAdmin;
    private javax.swing.JButton btnSchedule;
    private javax.swing.JButton btnSettings;
    private javax.swing.JButton btnStatement;
    private javax.swing.JButton btnWindow;
    private javax.swing.JLabel lblAdmin;
    private javax.swing.JLabel lblCoin;
    private javax.swing.JLabel lblLogo;
    private javax.swing.JLabel lblName;
    private javax.swing.JPanel pnlContent;
    private javax.swing.JPanel pnlMenu;
    private javax.swing.JScrollPane scrMenu;
    // End of variables declaration//GEN-END:variables
}
