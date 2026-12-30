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
    private final Workspace workspace;
    private final Timer timer = new Timer(20000, e -> refresh());

    public MainForm(Api api) {
        this.api = api;
        initComponents();
        showAccountName(api.name());
        Style.polish(getContentPane());
        workspace = new Workspace(pnlMenu, scrMenu, lblPath, pnlJobHeader, scrPage);
        configureMenu();
        pnlRail.setVisible(api.isAdmin() || java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds().width>=1080);
        var available = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        setMinimumSize(new java.awt.Dimension(Math.min(920,available.width),Math.min(600,available.height)));
        setSize(Math.min(1370,available.width),Math.min(860,available.height));
        setLocationRelativeTo(null);
        Ui.exitWhenLastClosed(this);
        if (api.isAdmin()) {
            open(new AccountAdminForm(api, true));
        } else switch (Style.PREF.get("start","home")) {
            case "jobs" -> btnJobs.doClick();
            case "profile" -> btnProfile.doClick();
            case "chat" -> btnChat.doClick();
            case "schedule" -> btnSchedule.doClick();
            default -> open(new HomeForm(api));
        }
        refresh();
        timer.start();
    }

    public void showAccountName(String name) {
        setTitle("TimeBank · " + name);
        btnUser.putClientProperty("html.disable", Boolean.TRUE);
        btnUser.setText(name);
        btnUser.setToolTipText(name.replaceFirst("(?i)^<html>", " <html>"));
    }

    private void configureMenu() {
        boolean admin = api.isAdmin();
        workspace.entry(null, btnChat, "ChatForm");
        for (var item : new Component[]{btnTeam, btnAccountAdmin, btnCredentialAdmin, btnReportAdmin, btnRiskAdmin, btnRewardAdmin}) {
            item.setVisible(admin);
        }
        if (admin) {
            lblLogo.setText("Quản trị");
            for (var item : new Component[]{btnHome, btnGroupJobs, pnlJobs, btnGroupSchedule, pnlSchedule,
                    btnGroupWallet, pnlWallet, btnReward, btnGroupProfile, pnlProfile, btnGroupSettings, pnlSettings,
                    btnAssistant, btnCoin, miProfile}) {
                item.setVisible(false);
            }
            workspace.entry(null, btnTeam, "AdminTeam");
            workspace.entry(null, btnAccountAdmin, "AccountAdminForm");
            workspace.entry(null, btnCredentialAdmin, "CredentialAdminForm");
            btnReportAdmin.setIcon(new Mark("bell"));
            workspace.entry(null, btnReportAdmin, "ReportAdminForm");
            workspace.entry(null, btnRiskAdmin, "RiskForm");
            workspace.entry(null, btnRewardAdmin, "RewardAdminForm");
            // Các tab cài đặt bảo mật mở từ menu tên người dùng.
            workspace.entry(null, btnGroupSettings, "SettingsForm");
            return;
        }
        workspace.entry(null, btnHome, "HomeForm");
        workspace.group(btnGroupJobs, pnlJobs);
        workspace.entry(btnGroupJobs, btnJobs, "JobForm");
        workspace.entry(btnGroupJobs, btnMatch, "MatchJobForm");
        workspace.entry(btnGroupJobs, btnNearby, "NearbyForm");
        workspace.entry(btnGroupJobs, btnMyJobs, "MyJobForm");
        workspace.entry(btnGroupJobs, btnApplications, "MyApplicationForm");
        workspace.group(btnGroupSchedule, pnlSchedule);
        workspace.entry(btnGroupSchedule, btnSchedule, "ScheduleForm");
        workspace.entry(btnGroupSchedule, btnBooking, "BookingForm");
        workspace.entry(btnGroupSchedule, btnAvailability, "AvailabilityForm");
        workspace.group(btnGroupWallet, pnlWallet);
        workspace.entry(btnGroupWallet, btnEscrow, "EscrowForm");
        workspace.entry(btnGroupWallet, btnStatement, "StatementForm");
        workspace.entry(null, btnReward, "RewardForm");
        workspace.group(btnGroupProfile, pnlProfile);
        workspace.entry(btnGroupProfile, btnProfile, "ProfileForm");
        workspace.entry(btnGroupProfile, btnWork, "MemberForm");
        workspace.entry(btnGroupProfile, btnRating, "RatingForm");
        workspace.entry(btnGroupProfile, btnCredential, "CredentialForm");
        workspace.entry(btnGroupProfile, btnReport, "ReportForm");
        workspace.group(btnGroupSettings, pnlSettings);
        workspace.entry(btnGroupSettings, btnSettings, "SettingsForm");
        workspace.entry(btnGroupSettings, btnPassword, "password");
        workspace.entry(btnGroupSettings, btnDisplay, "DisplaySettings");
        workspace.entry(btnGroupSettings, btnPreferences, "preferences");
        workspace.entry(btnGroupSettings, btnCloseAccount, "close");
        workspace.entry(null, btnAssistant, "AssistantForm");
    }

    public void postJob() {
        var editor=new vn.edu.timebank.desktop.f12.JobEditForm(this,api,null);
        editor.setVisible(true);
        if(editor.saved()) open(new MyJobForm(api));
    }

    /** Cửa sổ chính đang chứa thành phần này, hoặc null nếu form đã đóng. */
    public static MainForm of(Component c) {
        var w = Ui.window(c);
        while (w != null && !(w instanceof MainForm)) w = w.getOwner();
        return (MainForm) w;
    }

    /** Thay form đang mở. Hộp thoại còn mở thì đóng hết. */
    public void syncMenu(JPanel form) {
        workspace.select(form);
    }

    public void open(JPanel form) {
        for (var dialog : getOwnedWindows()) dialog.dispose();
        workspace.showPage(form);
    }

    /** Số dư, số thông báo mới và báo đang trực tuyến. Tự chạy mỗi 20 giây, lỗi thì lần sau thử lại. */
    public final void refresh() {
        Ui.quiet(() -> {
            api.post("/account/presence", Api.body("online", true));
            return new JsonNode[]{api.isAdmin() ? null : api.get("/me/wallet"), api.get("/me/notifications/status")};
        }, r -> {
            if (r[0] != null) btnCoin.setText(r[0].get("balance").asText() + " TimeCoin");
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

        account = new javax.swing.JPopupMenu();
        miProfile = new javax.swing.JMenuItem();
        miSettings = new javax.swing.JMenuItem();
        miWindow = new javax.swing.JMenuItem();
        miLogout = new javax.swing.JMenuItem();
        pnlRail = new javax.swing.JPanel();
        lblLogo = new javax.swing.JLabel();
        scrMenu = new javax.swing.JScrollPane();
        pnlMenu = new javax.swing.JPanel();
        btnHome = new javax.swing.JButton();
        btnGroupJobs = new javax.swing.JButton();
        pnlJobs = new javax.swing.JPanel();
        btnJobs = new javax.swing.JButton();
        btnMatch = new javax.swing.JButton();
        btnNearby = new javax.swing.JButton();
        btnMyJobs = new javax.swing.JButton();
        btnApplications = new javax.swing.JButton();
        btnChat = new javax.swing.JButton();
        btnGroupSchedule = new javax.swing.JButton();
        pnlSchedule = new javax.swing.JPanel();
        btnSchedule = new javax.swing.JButton();
        btnBooking = new javax.swing.JButton();
        btnAvailability = new javax.swing.JButton();
        btnGroupWallet = new javax.swing.JButton();
        pnlWallet = new javax.swing.JPanel();
        btnEscrow = new javax.swing.JButton();
        btnStatement = new javax.swing.JButton();
        btnReward = new javax.swing.JButton();
        btnGroupProfile = new javax.swing.JButton();
        pnlProfile = new javax.swing.JPanel();
        btnProfile = new javax.swing.JButton();
        btnWork = new javax.swing.JButton();
        btnRating = new javax.swing.JButton();
        btnCredential = new javax.swing.JButton();
        btnReport = new javax.swing.JButton();
        btnGroupSettings = new javax.swing.JButton();
        pnlSettings = new javax.swing.JPanel();
        btnSettings = new javax.swing.JButton();
        btnPassword = new javax.swing.JButton();
        btnDisplay = new javax.swing.JButton();
        btnPreferences = new javax.swing.JButton();
        btnCloseAccount = new javax.swing.JButton();
        btnTeam = new javax.swing.JButton();
        btnAccountAdmin = new javax.swing.JButton();
        btnCredentialAdmin = new javax.swing.JButton();
        btnReportAdmin = new javax.swing.JButton();
        btnRiskAdmin = new javax.swing.JButton();
        btnRewardAdmin = new javax.swing.JButton();
        btnAssistant = new javax.swing.JButton();
        pnlRight = new javax.swing.JPanel();
        pnlTop = new javax.swing.JPanel();
        btnToggle = new javax.swing.JButton();
        lblPath = new javax.swing.JLabel();
        btnCoin = new javax.swing.JButton();
        btnNotification = new javax.swing.JButton();
        btnUser = new javax.swing.JButton();
        pnlBody = new javax.swing.JPanel();
        pnlJobHeader = new javax.swing.JPanel();
        lblJobs = new javax.swing.JLabel();
        btnPost = new javax.swing.JButton();
        scrPage = new javax.swing.JScrollPane();
        pnlContent = new javax.swing.JPanel();
        lblPageInfo = new javax.swing.JLabel();

        miProfile.setText("Xem hồ sơ");
        miProfile.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        miProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                miProfileActionPerformed(evt);
            }
        });
        account.add(miProfile);

        miSettings.setText("Cài đặt");
        miSettings.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        miSettings.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                miSettingsActionPerformed(evt);
            }
        });
        account.add(miSettings);

        miWindow.setText("Mở thêm cửa sổ");
        miWindow.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        miWindow.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                miWindowActionPerformed(evt);
            }
        });
        account.add(miWindow);

        miLogout.setText("Đăng xuất");
        miLogout.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        miLogout.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                miLogoutActionPerformed(evt);
            }
        });
        account.add(miLogout);

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("TimeBank");

        pnlRail.setBackground(new java.awt.Color(16, 45, 56));

        lblLogo.setText("TimeBank");
        lblLogo.setForeground(new java.awt.Color(255, 255, 255));
        lblLogo.setFont(new java.awt.Font("Segoe UI", 1, 23)); // NOI18N
        lblLogo.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/time-logo.png"))); // NOI18N

        scrMenu.setHorizontalScrollBarPolicy(javax.swing.ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrMenu.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));

        pnlMenu.setBackground(new java.awt.Color(16, 45, 56));

        btnHome.setText("Trang chủ");
        btnHome.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnHome.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/home-p.png"))); // NOI18N
        btnHome.setForeground(new java.awt.Color(255, 255, 255));
        btnHome.setBackground(new java.awt.Color(8, 126, 115));
        btnHome.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnHome.setIconTextGap(10);
        btnHome.setBorderPainted(false);
        btnHome.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHomeActionPerformed(evt);
            }
        });

        btnGroupJobs.setText("Việc làm");
        btnGroupJobs.setForeground(new java.awt.Color(198, 217, 223));
        btnGroupJobs.setBackground(new java.awt.Color(16, 45, 56));
        btnGroupJobs.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnGroupJobs.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/jobs-p.png"))); // NOI18N
        btnGroupJobs.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnGroupJobs.setIconTextGap(10);
        btnGroupJobs.setBorderPainted(false);

        pnlJobs.setBackground(new java.awt.Color(16, 45, 56));

        btnJobs.setText("Tìm việc");
        btnJobs.setForeground(new java.awt.Color(198, 217, 223));
        btnJobs.setBackground(new java.awt.Color(16, 45, 56));
        btnJobs.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnJobs.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnJobs.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnJobs.setIconTextGap(10);
        btnJobs.setBorderPainted(false);
        btnJobs.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnJobsActionPerformed(evt);
            }
        });

        btnMatch.setText("Hợp với tôi");
        btnMatch.setForeground(new java.awt.Color(198, 217, 223));
        btnMatch.setBackground(new java.awt.Color(16, 45, 56));
        btnMatch.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnMatch.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnMatch.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnMatch.setIconTextGap(10);
        btnMatch.setBorderPainted(false);
        btnMatch.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMatchActionPerformed(evt);
            }
        });

        btnNearby.setText("Việc ở gần");
        btnNearby.setForeground(new java.awt.Color(198, 217, 223));
        btnNearby.setBackground(new java.awt.Color(16, 45, 56));
        btnNearby.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnNearby.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnNearby.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNearby.setIconTextGap(10);
        btnNearby.setBorderPainted(false);
        btnNearby.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNearbyActionPerformed(evt);
            }
        });

        btnMyJobs.setText("Tin của tôi");
        btnMyJobs.setForeground(new java.awt.Color(198, 217, 223));
        btnMyJobs.setBackground(new java.awt.Color(16, 45, 56));
        btnMyJobs.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnMyJobs.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnMyJobs.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnMyJobs.setIconTextGap(10);
        btnMyJobs.setBorderPainted(false);
        btnMyJobs.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnMyJobsActionPerformed(evt);
            }
        });

        btnApplications.setText("Đơn đã gửi");
        btnApplications.setForeground(new java.awt.Color(198, 217, 223));
        btnApplications.setBackground(new java.awt.Color(16, 45, 56));
        btnApplications.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnApplications.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnApplications.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnApplications.setIconTextGap(10);
        btnApplications.setBorderPainted(false);
        btnApplications.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnApplicationsActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlJobsLayout = new javax.swing.GroupLayout(pnlJobs);
        pnlJobs.setLayout(pnlJobsLayout);
        pnlJobsLayout.setHorizontalGroup(
            pnlJobsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlJobsLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlJobsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnJobs, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnMatch, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnNearby, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnMyJobs, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnApplications, 0, 191, Short.MAX_VALUE)))
        );
        pnlJobsLayout.setVerticalGroup(
            pnlJobsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlJobsLayout.createSequentialGroup()
                .addComponent(btnJobs, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnMatch, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnNearby, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnMyJobs, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnApplications, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        btnChat.setText("Tin nhắn");
        btnChat.setForeground(new java.awt.Color(198, 217, 223));
        btnChat.setBackground(new java.awt.Color(16, 45, 56));
        btnChat.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnChat.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/chat-p.png"))); // NOI18N
        btnChat.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnChat.setIconTextGap(10);
        btnChat.setBorderPainted(false);
        btnChat.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnChatActionPerformed(evt);
            }
        });

        btnGroupSchedule.setText("Đặt lịch");
        btnGroupSchedule.setForeground(new java.awt.Color(198, 217, 223));
        btnGroupSchedule.setBackground(new java.awt.Color(16, 45, 56));
        btnGroupSchedule.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnGroupSchedule.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/calendar-p.png"))); // NOI18N
        btnGroupSchedule.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnGroupSchedule.setIconTextGap(10);
        btnGroupSchedule.setBorderPainted(false);

        pnlSchedule.setBackground(new java.awt.Color(16, 45, 56));

        btnSchedule.setText("Lịch của tôi");
        btnSchedule.setForeground(new java.awt.Color(198, 217, 223));
        btnSchedule.setBackground(new java.awt.Color(16, 45, 56));
        btnSchedule.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnSchedule.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnSchedule.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnSchedule.setIconTextGap(10);
        btnSchedule.setBorderPainted(false);
        btnSchedule.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnScheduleActionPerformed(evt);
            }
        });

        btnBooking.setText("Đặt buổi hẹn");
        btnBooking.setForeground(new java.awt.Color(198, 217, 223));
        btnBooking.setBackground(new java.awt.Color(16, 45, 56));
        btnBooking.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnBooking.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnBooking.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnBooking.setIconTextGap(10);
        btnBooking.setBorderPainted(false);
        btnBooking.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnBookingActionPerformed(evt);
            }
        });

        btnAvailability.setText("Giờ rảnh của tôi");
        btnAvailability.setForeground(new java.awt.Color(198, 217, 223));
        btnAvailability.setBackground(new java.awt.Color(16, 45, 56));
        btnAvailability.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnAvailability.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnAvailability.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnAvailability.setIconTextGap(10);
        btnAvailability.setBorderPainted(false);
        btnAvailability.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAvailabilityActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlScheduleLayout = new javax.swing.GroupLayout(pnlSchedule);
        pnlSchedule.setLayout(pnlScheduleLayout);
        pnlScheduleLayout.setHorizontalGroup(
            pnlScheduleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlScheduleLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlScheduleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnSchedule, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnBooking, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnAvailability, 0, 191, Short.MAX_VALUE)))
        );
        pnlScheduleLayout.setVerticalGroup(
            pnlScheduleLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlScheduleLayout.createSequentialGroup()
                .addComponent(btnSchedule, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnBooking, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnAvailability, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        btnGroupWallet.setText("Ký quỹ & Ví");
        btnGroupWallet.setForeground(new java.awt.Color(198, 217, 223));
        btnGroupWallet.setBackground(new java.awt.Color(16, 45, 56));
        btnGroupWallet.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnGroupWallet.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/wallet-p.png"))); // NOI18N
        btnGroupWallet.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnGroupWallet.setIconTextGap(10);
        btnGroupWallet.setBorderPainted(false);

        pnlWallet.setBackground(new java.awt.Color(16, 45, 56));

        btnEscrow.setText("Hợp đồng ký quỹ");
        btnEscrow.setForeground(new java.awt.Color(198, 217, 223));
        btnEscrow.setBackground(new java.awt.Color(16, 45, 56));
        btnEscrow.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnEscrow.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnEscrow.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnEscrow.setIconTextGap(10);
        btnEscrow.setBorderPainted(false);
        btnEscrow.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnEscrowActionPerformed(evt);
            }
        });

        btnStatement.setText("Lịch sử giao dịch");
        btnStatement.setForeground(new java.awt.Color(198, 217, 223));
        btnStatement.setBackground(new java.awt.Color(16, 45, 56));
        btnStatement.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnStatement.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnStatement.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnStatement.setIconTextGap(10);
        btnStatement.setBorderPainted(false);
        btnStatement.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnStatementActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlWalletLayout = new javax.swing.GroupLayout(pnlWallet);
        pnlWallet.setLayout(pnlWalletLayout);
        pnlWalletLayout.setHorizontalGroup(
            pnlWalletLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlWalletLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlWalletLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnEscrow, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnStatement, 0, 191, Short.MAX_VALUE)))
        );
        pnlWalletLayout.setVerticalGroup(
            pnlWalletLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlWalletLayout.createSequentialGroup()
                .addComponent(btnEscrow, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnStatement, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        btnReward.setText("Sự kiện & Ưu đãi");
        btnReward.setForeground(new java.awt.Color(198, 217, 223));
        btnReward.setBackground(new java.awt.Color(16, 45, 56));
        btnReward.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnReward.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/gift-p.png"))); // NOI18N
        btnReward.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnReward.setIconTextGap(10);
        btnReward.setBorderPainted(false);
        btnReward.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRewardActionPerformed(evt);
            }
        });

        btnGroupProfile.setText("Hồ sơ cá nhân");
        btnGroupProfile.setForeground(new java.awt.Color(198, 217, 223));
        btnGroupProfile.setBackground(new java.awt.Color(16, 45, 56));
        btnGroupProfile.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnGroupProfile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/user-p.png"))); // NOI18N
        btnGroupProfile.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnGroupProfile.setIconTextGap(10);
        btnGroupProfile.setBorderPainted(false);

        pnlProfile.setBackground(new java.awt.Color(16, 45, 56));

        btnProfile.setText("Tổng quan");
        btnProfile.setForeground(new java.awt.Color(198, 217, 223));
        btnProfile.setBackground(new java.awt.Color(16, 45, 56));
        btnProfile.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnProfile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnProfile.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnProfile.setIconTextGap(10);
        btnProfile.setBorderPainted(false);
        btnProfile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnProfileActionPerformed(evt);
            }
        });

        btnWork.setText("Công việc");
        btnWork.setForeground(new java.awt.Color(198, 217, 223));
        btnWork.setBackground(new java.awt.Color(16, 45, 56));
        btnWork.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnWork.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnWork.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnWork.setIconTextGap(10);
        btnWork.setBorderPainted(false);
        btnWork.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnWorkActionPerformed(evt);
            }
        });

        btnRating.setText("Đánh giá");
        btnRating.setForeground(new java.awt.Color(198, 217, 223));
        btnRating.setBackground(new java.awt.Color(16, 45, 56));
        btnRating.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnRating.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnRating.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnRating.setIconTextGap(10);
        btnRating.setBorderPainted(false);
        btnRating.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRatingActionPerformed(evt);
            }
        });

        btnCredential.setText("Chứng chỉ của tôi");
        btnCredential.setForeground(new java.awt.Color(198, 217, 223));
        btnCredential.setBackground(new java.awt.Color(16, 45, 56));
        btnCredential.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnCredential.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnCredential.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnCredential.setIconTextGap(10);
        btnCredential.setBorderPainted(false);
        btnCredential.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCredentialActionPerformed(evt);
            }
        });

        btnReport.setText("Tố cáo & khiếu nại");
        btnReport.setForeground(new java.awt.Color(198, 217, 223));
        btnReport.setBackground(new java.awt.Color(16, 45, 56));
        btnReport.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnReport.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnReport.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnReport.setIconTextGap(10);
        btnReport.setBorderPainted(false);
        btnReport.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReportActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlProfileLayout = new javax.swing.GroupLayout(pnlProfile);
        pnlProfile.setLayout(pnlProfileLayout);
        pnlProfileLayout.setHorizontalGroup(
            pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlProfileLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnProfile, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnWork, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnRating, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnCredential, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnReport, 0, 191, Short.MAX_VALUE)))
        );
        pnlProfileLayout.setVerticalGroup(
            pnlProfileLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlProfileLayout.createSequentialGroup()
                .addComponent(btnProfile, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnWork, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnRating, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnCredential, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnReport, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        btnGroupSettings.setText("Cài đặt");
        btnGroupSettings.setForeground(new java.awt.Color(198, 217, 223));
        btnGroupSettings.setBackground(new java.awt.Color(16, 45, 56));
        btnGroupSettings.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnGroupSettings.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/settings-p.png"))); // NOI18N
        btnGroupSettings.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnGroupSettings.setIconTextGap(10);
        btnGroupSettings.setBorderPainted(false);

        pnlSettings.setBackground(new java.awt.Color(16, 45, 56));

        btnSettings.setText("Email");
        btnSettings.setForeground(new java.awt.Color(198, 217, 223));
        btnSettings.setBackground(new java.awt.Color(16, 45, 56));
        btnSettings.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnSettings.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnSettings.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnSettings.setIconTextGap(10);
        btnSettings.setBorderPainted(false);
        btnSettings.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnSettingsActionPerformed(evt);
            }
        });

        btnPassword.setText("Mật khẩu");
        btnPassword.setForeground(new java.awt.Color(198, 217, 223));
        btnPassword.setBackground(new java.awt.Color(16, 45, 56));
        btnPassword.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnPassword.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnPassword.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnPassword.setIconTextGap(10);
        btnPassword.setBorderPainted(false);
        btnPassword.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPasswordActionPerformed(evt);
            }
        });

        btnDisplay.setText("Hiển thị");
        btnDisplay.setForeground(new java.awt.Color(198, 217, 223));
        btnDisplay.setBackground(new java.awt.Color(16, 45, 56));
        btnDisplay.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnDisplay.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnDisplay.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnDisplay.setIconTextGap(10);
        btnDisplay.setBorderPainted(false);
        btnDisplay.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnDisplayActionPerformed(evt);
            }
        });

        btnPreferences.setText("Mở rộng");
        btnPreferences.setForeground(new java.awt.Color(198, 217, 223));
        btnPreferences.setBackground(new java.awt.Color(16, 45, 56));
        btnPreferences.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnPreferences.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnPreferences.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnPreferences.setIconTextGap(10);
        btnPreferences.setBorderPainted(false);
        btnPreferences.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPreferencesActionPerformed(evt);
            }
        });

        btnCloseAccount.setText("Hủy tài khoản");
        btnCloseAccount.setForeground(new java.awt.Color(198, 217, 223));
        btnCloseAccount.setBackground(new java.awt.Color(16, 45, 56));
        btnCloseAccount.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        btnCloseAccount.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/dot-p.png"))); // NOI18N
        btnCloseAccount.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnCloseAccount.setIconTextGap(10);
        btnCloseAccount.setBorderPainted(false);
        btnCloseAccount.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCloseAccountActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlSettingsLayout = new javax.swing.GroupLayout(pnlSettings);
        pnlSettings.setLayout(pnlSettingsLayout);
        pnlSettingsLayout.setHorizontalGroup(
            pnlSettingsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSettingsLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlSettingsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(btnSettings, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnPassword, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnDisplay, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnPreferences, 0, 191, Short.MAX_VALUE)
                    .addComponent(btnCloseAccount, 0, 191, Short.MAX_VALUE)))
        );
        pnlSettingsLayout.setVerticalGroup(
            pnlSettingsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSettingsLayout.createSequentialGroup()
                .addComponent(btnSettings, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnPassword, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnDisplay, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnPreferences, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnCloseAccount, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE))
        );

        btnTeam.setText("Trang quản trị");
        btnTeam.setForeground(new java.awt.Color(198, 217, 223));
        btnTeam.setBackground(new java.awt.Color(16, 45, 56));
        btnTeam.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnTeam.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/home-p.png"))); // NOI18N
        btnTeam.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnTeam.setIconTextGap(10);
        btnTeam.setBorderPainted(false);
        btnTeam.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnTeamActionPerformed(evt);
            }
        });

        btnAccountAdmin.setText("Tài khoản");
        btnAccountAdmin.setForeground(new java.awt.Color(198, 217, 223));
        btnAccountAdmin.setBackground(new java.awt.Color(16, 45, 56));
        btnAccountAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAccountAdmin.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/user-p.png"))); // NOI18N
        btnAccountAdmin.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnAccountAdmin.setIconTextGap(10);
        btnAccountAdmin.setBorderPainted(false);
        btnAccountAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAccountAdminActionPerformed(evt);
            }
        });

        btnCredentialAdmin.setText("Duyệt chứng chỉ");
        btnCredentialAdmin.setForeground(new java.awt.Color(198, 217, 223));
        btnCredentialAdmin.setBackground(new java.awt.Color(16, 45, 56));
        btnCredentialAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCredentialAdmin.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/file-w.png"))); // NOI18N
        btnCredentialAdmin.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnCredentialAdmin.setIconTextGap(10);
        btnCredentialAdmin.setBorderPainted(false);
        btnCredentialAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCredentialAdminActionPerformed(evt);
            }
        });

        btnReportAdmin.setText("Xử lý tố cáo");
        btnReportAdmin.setForeground(new java.awt.Color(198, 217, 223));
        btnReportAdmin.setBackground(new java.awt.Color(16, 45, 56));
        btnReportAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnReportAdmin.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/bell-t.png"))); // NOI18N
        btnReportAdmin.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnReportAdmin.setIconTextGap(10);
        btnReportAdmin.setBorderPainted(false);
        btnReportAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReportAdminActionPerformed(evt);
            }
        });

        btnRiskAdmin.setText("Giám sát gian lận");
        btnRiskAdmin.setForeground(new java.awt.Color(198, 217, 223));
        btnRiskAdmin.setBackground(new java.awt.Color(16, 45, 56));
        btnRiskAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnRiskAdmin.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/shield-p.png"))); // NOI18N
        btnRiskAdmin.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnRiskAdmin.setIconTextGap(10);
        btnRiskAdmin.setBorderPainted(false);
        btnRiskAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRiskAdminActionPerformed(evt);
            }
        });

        btnRewardAdmin.setText("Quản lý quà tặng");
        btnRewardAdmin.setForeground(new java.awt.Color(198, 217, 223));
        btnRewardAdmin.setBackground(new java.awt.Color(16, 45, 56));
        btnRewardAdmin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnRewardAdmin.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/gift-p.png"))); // NOI18N
        btnRewardAdmin.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnRewardAdmin.setIconTextGap(10);
        btnRewardAdmin.setBorderPainted(false);
        btnRewardAdmin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRewardAdminActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlMenuLayout = new javax.swing.GroupLayout(pnlMenu);
        pnlMenu.setLayout(pnlMenuLayout);
        pnlMenuLayout.setHorizontalGroup(
            pnlMenuLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(btnHome, 0, 214, Short.MAX_VALUE)
            .addComponent(btnGroupJobs, 0, 214, Short.MAX_VALUE)
            .addComponent(pnlJobs, 0, 214, Short.MAX_VALUE)
            .addComponent(btnTeam, 0, 214, Short.MAX_VALUE)
            .addComponent(btnAccountAdmin, 0, 214, Short.MAX_VALUE)
            .addComponent(btnCredentialAdmin, 0, 214, Short.MAX_VALUE)
            .addComponent(btnReportAdmin, 0, 214, Short.MAX_VALUE)
            .addComponent(btnRiskAdmin, 0, 214, Short.MAX_VALUE)
            .addComponent(btnRewardAdmin, 0, 214, Short.MAX_VALUE)
            .addComponent(btnChat, 0, 214, Short.MAX_VALUE)
            .addComponent(btnGroupSchedule, 0, 214, Short.MAX_VALUE)
            .addComponent(pnlSchedule, 0, 214, Short.MAX_VALUE)
            .addComponent(btnGroupWallet, 0, 214, Short.MAX_VALUE)
            .addComponent(pnlWallet, 0, 214, Short.MAX_VALUE)
            .addComponent(btnReward, 0, 214, Short.MAX_VALUE)
            .addComponent(btnGroupProfile, 0, 214, Short.MAX_VALUE)
            .addComponent(pnlProfile, 0, 214, Short.MAX_VALUE)
            .addComponent(btnGroupSettings, 0, 214, Short.MAX_VALUE)
            .addComponent(pnlSettings, 0, 214, Short.MAX_VALUE)
        );
        pnlMenuLayout.setVerticalGroup(
            pnlMenuLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlMenuLayout.createSequentialGroup()
                .addComponent(btnHome, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnGroupJobs, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(pnlJobs, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnTeam, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnAccountAdmin, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnCredentialAdmin, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnReportAdmin, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnRiskAdmin, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnRewardAdmin, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnChat, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnGroupSchedule, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(pnlSchedule, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnGroupWallet, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(pnlWallet, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnReward, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnGroupProfile, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(pnlProfile, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(btnGroupSettings, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(pnlSettings, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(0, 0, Short.MAX_VALUE))
        );

        scrMenu.setViewportView(pnlMenu);

        btnAssistant.setText("Trợ lý");
        btnAssistant.setForeground(new java.awt.Color(198, 217, 223));
        btnAssistant.setBackground(new java.awt.Color(16, 45, 56));
        btnAssistant.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnAssistant.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/spark-p.png"))); // NOI18N
        btnAssistant.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnAssistant.setIconTextGap(10);
        btnAssistant.setBorderPainted(false);
        btnAssistant.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnAssistantActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlRailLayout = new javax.swing.GroupLayout(pnlRail);
        pnlRail.setLayout(pnlRailLayout);
        pnlRailLayout.setHorizontalGroup(
            pnlRailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlRailLayout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addGroup(pnlRailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblLogo)
                    .addComponent(scrMenu, 0, 220, Short.MAX_VALUE)
                    .addComponent(btnAssistant, 0, 220, Short.MAX_VALUE))
                .addGap(10, 10, 10))
        );
        pnlRailLayout.setVerticalGroup(
            pnlRailLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlRailLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblLogo)
                .addGap(15, 15, 15)
                .addComponent(scrMenu, 120, 530, Short.MAX_VALUE)
                .addGap(15, 15, 15)
                .addComponent(btnAssistant, javax.swing.GroupLayout.PREFERRED_SIZE, 43, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12))
        );

        pnlRight.setBackground(new java.awt.Color(243, 247, 248));

        pnlTop.setBackground(new java.awt.Color(255, 255, 255));

        btnToggle.setForeground(new java.awt.Color(7, 111, 101));
        btnToggle.setBackground(new java.awt.Color(255, 255, 255));
        btnToggle.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnToggle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/menu-t.png"))); // NOI18N
        btnToggle.setToolTipText("Ẩn hoặc hiện thanh điều hướng");
        btnToggle.setBorderPainted(false);
        btnToggle.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnToggleActionPerformed(evt);
            }
        });

        lblPath.setText("Trang chủ");
        lblPath.setForeground(new java.awt.Color(23, 47, 60));
        lblPath.setFont(new java.awt.Font("Segoe UI", 1, 15)); // NOI18N

        btnCoin.setText("0 TimeCoin");
        btnCoin.setForeground(new java.awt.Color(7, 111, 101));
        btnCoin.setBackground(new java.awt.Color(255, 255, 255));
        btnCoin.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnCoin.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/coin-t.png"))); // NOI18N
        btnCoin.setBorderPainted(false);
        btnCoin.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnCoinActionPerformed(evt);
            }
        });

        btnNotification.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        btnNotification.setForeground(new java.awt.Color(7, 111, 101));
        btnNotification.setBackground(new java.awt.Color(255, 255, 255));
        btnNotification.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNotification.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/bell-t.png"))); // NOI18N
        btnNotification.setText("Thông báo");
        btnNotification.setBorderPainted(false);
        btnNotification.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNotificationActionPerformed(evt);
            }
        });

        btnUser.setText("Tài khoản");
        btnUser.setForeground(new java.awt.Color(7, 111, 101));
        btnUser.setBackground(new java.awt.Color(255, 255, 255));
        btnUser.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnUser.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/user-t.png"))); // NOI18N
        btnUser.setBorderPainted(false);
        btnUser.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnUserActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlTopLayout = new javax.swing.GroupLayout(pnlTop);
        pnlTop.setLayout(pnlTopLayout);
        pnlTopLayout.setHorizontalGroup(
            pnlTopLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTopLayout.createSequentialGroup()
                .addGap(14, 14, 14)
                .addGroup(pnlTopLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlTopLayout.createSequentialGroup()
                        .addComponent(btnToggle, javax.swing.GroupLayout.PREFERRED_SIZE, 46, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(6, 6, 6)
                        .addComponent(lblPath, 0, 316, Short.MAX_VALUE)
                        .addGap(6, 6, 6)
                        .addComponent(btnCoin)
                        .addGap(6, 6, 6)
                        .addComponent(btnNotification)
                        .addGap(6, 6, 6)
                        .addComponent(btnUser, 80, javax.swing.GroupLayout.DEFAULT_SIZE, 188)))
                .addGap(14, 14, 14))
        );
        pnlTopLayout.setVerticalGroup(
            pnlTopLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlTopLayout.createSequentialGroup()
                .addGap(10, 10, 10)
                .addGroup(pnlTopLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnToggle, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPath)
                    .addComponent(btnCoin, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnNotification, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnUser, javax.swing.GroupLayout.PREFERRED_SIZE, 40, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10))
        );

        pnlBody.setBackground(new java.awt.Color(243, 247, 248));

        pnlJobHeader.setBackground(new java.awt.Color(243, 247, 248));

        lblJobs.setText("Việc làm");
        lblJobs.setForeground(new java.awt.Color(23, 47, 60));
        lblJobs.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N

        btnPost.setText("Đăng nhu cầu");
        btnPost.setForeground(new java.awt.Color(255, 255, 255));
        btnPost.setBackground(new java.awt.Color(8, 126, 115));
        btnPost.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPost.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/plus-w.png"))); // NOI18N
        btnPost.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPostActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlJobHeaderLayout = new javax.swing.GroupLayout(pnlJobHeader);
        pnlJobHeader.setLayout(pnlJobHeaderLayout);
        pnlJobHeaderLayout.setHorizontalGroup(
            pnlJobHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlJobHeaderLayout.createSequentialGroup()
                .addComponent(lblJobs)
                .addGap(0, 0, Short.MAX_VALUE)
                .addComponent(btnPost))
        );
        pnlJobHeaderLayout.setVerticalGroup(
            pnlJobHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlJobHeaderLayout.createSequentialGroup()
                .addGroup(pnlJobHeaderLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblJobs)
                    .addComponent(btnPost, javax.swing.GroupLayout.PREFERRED_SIZE, 38, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(10, 10, 10))
        );

        scrPage.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 0, 0, 0));

        pnlContent.setBackground(new java.awt.Color(255, 255, 255));

        lblPageInfo.setText("Nội dung trang đã chọn");
        lblPageInfo.setForeground(new java.awt.Color(83, 104, 118));
        lblPageInfo.setFont(new java.awt.Font("Segoe UI", 0, 15)); // NOI18N

        javax.swing.GroupLayout pnlContentLayout = new javax.swing.GroupLayout(pnlContent);
        pnlContent.setLayout(pnlContentLayout);
        pnlContentLayout.setHorizontalGroup(
            pnlContentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlContentLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlContentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblPageInfo, 0, 780, Short.MAX_VALUE))
                .addGap(16, 16, 16))
        );
        pnlContentLayout.setVerticalGroup(
            pnlContentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlContentLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(lblPageInfo)
                .addGap(0, 0, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );

        scrPage.setViewportView(pnlContent);

        javax.swing.GroupLayout pnlBodyLayout = new javax.swing.GroupLayout(pnlBody);
        pnlBody.setLayout(pnlBodyLayout);
        pnlBodyLayout.setHorizontalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(pnlJobHeader, 0, 860, Short.MAX_VALUE)
                    .addComponent(scrPage, 0, 860, Short.MAX_VALUE))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(pnlJobHeader, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(scrPage, 160, 530, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );

        javax.swing.GroupLayout pnlRightLayout = new javax.swing.GroupLayout(pnlRight);
        pnlRight.setLayout(pnlRightLayout);
        pnlRightLayout.setHorizontalGroup(
            pnlRightLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlTop, 0, 900, Short.MAX_VALUE)
            .addComponent(pnlBody, 0, 900, Short.MAX_VALUE)
        );
        pnlRightLayout.setVerticalGroup(
            pnlRightLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlRightLayout.createSequentialGroup()
                .addComponent(pnlTop, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(pnlBody, 250, 610, Short.MAX_VALUE))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlRail, javax.swing.GroupLayout.PREFERRED_SIZE, 248, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addComponent(pnlRight, 450, 930, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(pnlRail, 300, 680, Short.MAX_VALUE)
                    .addComponent(pnlRight, 300, 680, Short.MAX_VALUE)))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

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

    private void btnTeamActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnTeamActionPerformed
        open(new AccountAdminForm(api, true));
    }//GEN-LAST:event_btnTeamActionPerformed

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

    private void btnBookingActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBookingActionPerformed
        new vn.edu.timebank.desktop.f04.BookingForm(this,api,null,null).setVisible(true);
        btnSchedule.doClick();
    }//GEN-LAST:event_btnBookingActionPerformed

    private void btnAvailabilityActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnAvailabilityActionPerformed
        new vn.edu.timebank.desktop.f04.AvailabilityForm(this,api).setVisible(true);
    }//GEN-LAST:event_btnAvailabilityActionPerformed

    private void btnWorkActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnWorkActionPerformed
        open(new vn.edu.timebank.desktop.f09.MemberForm(api, api.memberId()).work());
    }//GEN-LAST:event_btnWorkActionPerformed

    private void btnPasswordActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPasswordActionPerformed
        open(new SettingsForm(api,"password"));
    }//GEN-LAST:event_btnPasswordActionPerformed

    private void btnDisplayActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnDisplayActionPerformed
        open(new SettingsForm(api,"DisplaySettings"));
    }//GEN-LAST:event_btnDisplayActionPerformed

    private void btnPreferencesActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPreferencesActionPerformed
        open(new SettingsForm(api,"preferences"));
    }//GEN-LAST:event_btnPreferencesActionPerformed

    private void btnCloseAccountActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseAccountActionPerformed
        open(new SettingsForm(api,"close"));
    }//GEN-LAST:event_btnCloseAccountActionPerformed

    private void btnToggleActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnToggleActionPerformed
        pnlRail.setVisible(!pnlRail.isVisible());
    }//GEN-LAST:event_btnToggleActionPerformed

    private void btnCoinActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCoinActionPerformed
        btnStatement.doClick();
    }//GEN-LAST:event_btnCoinActionPerformed

    private void btnPostActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPostActionPerformed
        postJob();
    }//GEN-LAST:event_btnPostActionPerformed

    private void miProfileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_miProfileActionPerformed
        btnProfile.doClick();
    }//GEN-LAST:event_miProfileActionPerformed

    private void miSettingsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_miSettingsActionPerformed
        btnSettings.doClick();
    }//GEN-LAST:event_miSettingsActionPerformed

    private void miWindowActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_miWindowActionPerformed
        new LoginForm().setVisible(true);
    }//GEN-LAST:event_miWindowActionPerformed

    private void miLogoutActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_miLogoutActionPerformed
        new LoginForm().setVisible(true);
        dispose();
    }//GEN-LAST:event_miLogoutActionPerformed

    private void btnUserActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnUserActionPerformed
        account.show(btnUser,btnUser.getWidth()-account.getPreferredSize().width,btnUser.getHeight());
    }//GEN-LAST:event_btnUserActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JPopupMenu account;
    private javax.swing.JButton btnTeam;
    private javax.swing.JButton btnAccountAdmin;
    private javax.swing.JButton btnApplications;
    private javax.swing.JButton btnAssistant;
    private javax.swing.JButton btnAvailability;
    private javax.swing.JButton btnBooking;
    private javax.swing.JButton btnChat;
    private javax.swing.JButton btnCloseAccount;
    private javax.swing.JButton btnCoin;
    private javax.swing.JButton btnCredential;
    private javax.swing.JButton btnCredentialAdmin;
    private javax.swing.JButton btnDisplay;
    private javax.swing.JButton btnEscrow;
    private javax.swing.JButton btnGroupJobs;
    private javax.swing.JButton btnGroupProfile;
    private javax.swing.JButton btnGroupSchedule;
    private javax.swing.JButton btnGroupSettings;
    private javax.swing.JButton btnGroupWallet;
    private javax.swing.JButton btnHome;
    private javax.swing.JButton btnJobs;
    private javax.swing.JButton btnMatch;
    private javax.swing.JButton btnMyJobs;
    private javax.swing.JButton btnNearby;
    private javax.swing.JButton btnNotification;
    private javax.swing.JButton btnPassword;
    private javax.swing.JButton btnPost;
    private javax.swing.JButton btnPreferences;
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
    private javax.swing.JButton btnToggle;
    private javax.swing.JButton btnUser;
    private javax.swing.JButton btnWork;
    private javax.swing.JLabel lblJobs;
    private javax.swing.JLabel lblLogo;
    private javax.swing.JLabel lblPageInfo;
    private javax.swing.JLabel lblPath;
    private javax.swing.JMenuItem miLogout;
    private javax.swing.JMenuItem miProfile;
    private javax.swing.JMenuItem miSettings;
    private javax.swing.JMenuItem miWindow;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JPanel pnlContent;
    private javax.swing.JPanel pnlJobHeader;
    private javax.swing.JPanel pnlJobs;
    private javax.swing.JPanel pnlMenu;
    private javax.swing.JPanel pnlProfile;
    private javax.swing.JPanel pnlRail;
    private javax.swing.JPanel pnlRight;
    private javax.swing.JPanel pnlSchedule;
    private javax.swing.JPanel pnlSettings;
    private javax.swing.JPanel pnlTop;
    private javax.swing.JPanel pnlWallet;
    private javax.swing.JScrollPane scrMenu;
    private javax.swing.JScrollPane scrPage;
    // End of variables declaration//GEN-END:variables
}
