package vn.edu.timebank.desktop;

import com.fasterxml.jackson.databind.JsonNode;
import vn.edu.timebank.desktop.f12.JobDetailForm;
import vn.edu.timebank.desktop.f12.JobForm;
import vn.edu.timebank.desktop.f12.NearbyForm;
import vn.edu.timebank.desktop.f15.NotificationForm;
import vn.edu.timebank.desktop.f01.SettingsForm;
import java.awt.*;
import javax.swing.*;
import static vn.edu.timebank.desktop.Style.*;

/** Trang chủ: số liệu của tôi, việc gợi ý và thông báo mới. */
public class HomeForm extends javax.swing.JPanel {
    private final Api api;

    public HomeForm(Api api) {
        this.api=api;
        initComponents();
        lblTitle.setText("Xin chào, "+api.name());
        verify.setVisible(false);
        follow(tblJobs, j -> new JobDetailForm(this,api,j.path("id").asText()).setVisible(true));
        follow(tblNews, n -> NotificationForm.follow(this,api,n));
        load();
    }

    private void follow(JTable table,java.util.function.Consumer<JsonNode> open) {
        Runnable run = () -> {
            JsonNode item=Ui.selected(table);
            if(item!=null) open.accept(item);
        };
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                if(e.getClickCount()==1 && SwingUtilities.isLeftMouseButton(e) && table.rowAtPoint(e.getPoint())>=0) run.run();
            }
        });
        table.getInputMap().put(KeyStroke.getKeyStroke("ENTER"), "open");
        table.getActionMap().put("open",new AbstractAction(){
            @Override public void actionPerformed(java.awt.event.ActionEvent e){ run.run(); }
        });
    }

    private void load() {
        Ui.run(this,()->{
            var recommended=api.get("/matching/jobs");
            var cards=(com.fasterxml.jackson.databind.node.ArrayNode)Api.parse("[]");
            if(recommended.isEmpty()){
                for(var j:api.get("/jobs?state=OPEN&size=20&sort=recent").path("items"))
                    if(!api.isMe(j.get("ownerId")) && cards.size()<9)cards.add(j);
            } else for(var j:recommended) if(cards.size()<9)cards.add(j);
            return new JsonNode[]{api.get("/me/wallet"),api.get("/me/summary"),api.get("/members/"+api.memberId()+"/reputation"),
                    cards,api.get("/me/notifications?size=10"),api.get("/account")};
        },r->{
            lblBalance.setText(r[0].path("balance").asText()+" Coin");
            lblHeld.setText(r[1].path("held").asText()+" Coin");
            lblEarned.setText(r[1].path("earned").asText()+" Coin");
            lblHours.setText(r[1].path("hours").asText()+" giờ");
            var stars=new java.util.StringJoiner("   ");
            for(var reputation:r[2])stars.add(reputation.path("stars").asText()+" / 5");
            lblStars.setText(stars.length()==0?"Chưa có":stars.toString());
            verify.setVisible(!r[5].path("emailVerified").asBoolean());
            boolean matches=!r[3].isEmpty() && r[3].get(0).has("score");
            lblJobs.setText(matches?"Việc hợp với bạn":"Việc mới nhất");
            Ui.fill(tblJobs,r[3],j -> {
                var t=j.has("terms")?j.get("terms"):j;
                return new Object[]{Ui.text(t.get("title")),Ui.text(j.has("terms")?j.get("skillName"):j.get("skill")),
                        t.path("price").asText(),Ui.text(j.has("terms")?j.get("ownerName"):j.get("employerName"))};
            });
            Ui.fill(tblNews,r[4],n -> new Object[]{Ui.text(n.get("body")),Ui.time(n.get("at"))});
            noJobs.setVisible(r[3].isEmpty());
            noNews.setVisible(r[4].isEmpty());
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBanner = new javax.swing.JPanel();
        pnlWelcome = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        lblWelcome = new javax.swing.JLabel();
        btnFind = new javax.swing.JButton();
        btnNear = new javax.swing.JButton();
        btnPost = new javax.swing.JButton();
        lblArt = new javax.swing.JLabel();
        pnlBalance = new javax.swing.JPanel();
        lblBalanceTitle = new javax.swing.JLabel();
        lblBalance = new javax.swing.JLabel();
        pnlHeld = new javax.swing.JPanel();
        lblHeldTitle = new javax.swing.JLabel();
        lblHeld = new javax.swing.JLabel();
        pnlEarned = new javax.swing.JPanel();
        lblEarnedTitle = new javax.swing.JLabel();
        lblEarned = new javax.swing.JLabel();
        pnlHours = new javax.swing.JPanel();
        lblHoursTitle = new javax.swing.JLabel();
        lblHours = new javax.swing.JLabel();
        pnlStars = new javax.swing.JPanel();
        lblStarsTitle = new javax.swing.JLabel();
        lblStars = new javax.swing.JLabel();
        verify = new javax.swing.JButton();
        pnlSuggestions = new javax.swing.JPanel();
        lblJobs = new javax.swing.JLabel();
        btnReload = new javax.swing.JButton();
        btnOpen = new javax.swing.JButton();
        noJobs = new javax.swing.JLabel();
        scrJobs = new javax.swing.JScrollPane();
        tblJobs = new javax.swing.JTable();
        pnlNews = new javax.swing.JPanel();
        lblNews = new javax.swing.JLabel();
        btnNews = new javax.swing.JButton();
        noNews = new javax.swing.JLabel();
        scrNews = new javax.swing.JScrollPane();
        tblNews = new javax.swing.JTable();

        setBackground(new java.awt.Color(243, 247, 248));

        pnlBanner.setBackground(new java.awt.Color(16, 45, 56));

        pnlWelcome.setBackground(new java.awt.Color(16, 45, 56));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 24)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(255, 255, 255));
        lblTitle.setText("Xin chào, thành viên");

        lblWelcome.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblWelcome.setForeground(new java.awt.Color(199, 236, 230));
        lblWelcome.setText("Tìm việc phù hợp hoặc đăng nhu cầu để nhận hỗ trợ từ cộng đồng.");

        btnFind.setBackground(new java.awt.Color(255, 255, 255));
        btnFind.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnFind.setForeground(new java.awt.Color(7, 111, 101));
        btnFind.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/search-t.png"))); // NOI18N
        btnFind.setText("Tìm việc");
        btnFind.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFindActionPerformed(evt);
            }
        });

        btnNear.setBackground(new java.awt.Color(8, 126, 115));
        btnNear.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNear.setForeground(new java.awt.Color(255, 255, 255));
        btnNear.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/pin-w.png"))); // NOI18N
        btnNear.setText("Việc ở gần");
        btnNear.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNearActionPerformed(evt);
            }
        });

        btnPost.setBackground(new java.awt.Color(8, 126, 115));
        btnPost.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnPost.setForeground(new java.awt.Color(255, 255, 255));
        btnPost.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/plus-w.png"))); // NOI18N
        btnPost.setText("Đăng nhu cầu");
        btnPost.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPostActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlWelcomeLayout = new javax.swing.GroupLayout(pnlWelcome);
        pnlWelcome.setLayout(pnlWelcomeLayout);
        pnlWelcomeLayout.setHorizontalGroup(
            pnlWelcomeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(lblTitle, 0, 470, Short.MAX_VALUE)
            .addComponent(lblWelcome, 0, 470, Short.MAX_VALUE)
            .addGroup(pnlWelcomeLayout.createSequentialGroup()
                .addComponent(btnFind)
                .addGap(9, 9, 9)
                .addComponent(btnNear)
                .addGap(9, 9, 9)
                .addComponent(btnPost)
                .addGap(0, 0, Short.MAX_VALUE))
        );
        pnlWelcomeLayout.setVerticalGroup(
            pnlWelcomeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlWelcomeLayout.createSequentialGroup()
                .addComponent(lblTitle)
                .addGap(5, 5, 5)
                .addComponent(lblWelcome)
                .addGap(14, 14, 14)
                .addGroup(pnlWelcomeLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(btnFind, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnNear, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnPost, javax.swing.GroupLayout.PREFERRED_SIZE, 37, javax.swing.GroupLayout.PREFERRED_SIZE)))
        );

        lblArt.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblArt.setForeground(new java.awt.Color(255, 255, 255));
        lblArt.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/clock-small.png"))); // NOI18N

        javax.swing.GroupLayout pnlBannerLayout = new javax.swing.GroupLayout(pnlBanner);
        pnlBanner.setLayout(pnlBannerLayout);
        pnlBannerLayout.setHorizontalGroup(
            pnlBannerLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBannerLayout.createSequentialGroup()
                .addGap(22, 22, 22)
                .addGroup(pnlBannerLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlBannerLayout.createSequentialGroup()
                        .addComponent(pnlWelcome, 320, 620, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(lblArt, javax.swing.GroupLayout.PREFERRED_SIZE, 158, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(22, 22, 22))
        );
        pnlBannerLayout.setVerticalGroup(
            pnlBannerLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBannerLayout.createSequentialGroup()
                .addGap(17, 17, 17)
                .addGroup(pnlBannerLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(pnlWelcome, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblArt))
                .addGap(18, 18, 18))
        );

        pnlBalance.setBackground(new java.awt.Color(255, 255, 255));

        lblBalanceTitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblBalanceTitle.setForeground(new java.awt.Color(83, 104, 118));
        lblBalanceTitle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/coin-t.png"))); // NOI18N
        lblBalanceTitle.setText("Số dư");

        lblBalance.setFont(new java.awt.Font("Segoe UI", 1, 19)); // NOI18N
        lblBalance.setForeground(new java.awt.Color(7, 111, 101));
        lblBalance.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblBalance.setText("0 Coin");

        javax.swing.GroupLayout pnlBalanceLayout = new javax.swing.GroupLayout(pnlBalance);
        pnlBalance.setLayout(pnlBalanceLayout);
        pnlBalanceLayout.setHorizontalGroup(
            pnlBalanceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBalanceLayout.createSequentialGroup()
                .addGap(13, 13, 13)
                .addGroup(pnlBalanceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblBalanceTitle, 85, 130, Short.MAX_VALUE)
                    .addComponent(lblBalance, 70, 130, Short.MAX_VALUE))
                .addGap(13, 13, 13))
        );
        pnlBalanceLayout.setVerticalGroup(
            pnlBalanceLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBalanceLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblBalanceTitle)
                .addGap(4, 4, 4)
                .addComponent(lblBalance)
                .addGap(12, 12, 12))
        );

        pnlHeld.setBackground(new java.awt.Color(255, 255, 255));

        lblHeldTitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHeldTitle.setForeground(new java.awt.Color(83, 104, 118));
        lblHeldTitle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/shield-t.png"))); // NOI18N
        lblHeldTitle.setText("Đang ký quỹ");

        lblHeld.setFont(new java.awt.Font("Segoe UI", 1, 19)); // NOI18N
        lblHeld.setForeground(new java.awt.Color(7, 111, 101));
        lblHeld.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblHeld.setText("0 Coin");

        javax.swing.GroupLayout pnlHeldLayout = new javax.swing.GroupLayout(pnlHeld);
        pnlHeld.setLayout(pnlHeldLayout);
        pnlHeldLayout.setHorizontalGroup(
            pnlHeldLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeldLayout.createSequentialGroup()
                .addGap(13, 13, 13)
                .addGroup(pnlHeldLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblHeldTitle, 85, 130, Short.MAX_VALUE)
                    .addComponent(lblHeld, 70, 130, Short.MAX_VALUE))
                .addGap(13, 13, 13))
        );
        pnlHeldLayout.setVerticalGroup(
            pnlHeldLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHeldLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblHeldTitle)
                .addGap(4, 4, 4)
                .addComponent(lblHeld)
                .addGap(12, 12, 12))
        );

        pnlEarned.setBackground(new java.awt.Color(255, 255, 255));

        lblEarnedTitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblEarnedTitle.setForeground(new java.awt.Color(83, 104, 118));
        lblEarnedTitle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/wallet-t.png"))); // NOI18N
        lblEarnedTitle.setText("Đã kiếm được");

        lblEarned.setFont(new java.awt.Font("Segoe UI", 1, 19)); // NOI18N
        lblEarned.setForeground(new java.awt.Color(7, 111, 101));
        lblEarned.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblEarned.setText("0 Coin");

        javax.swing.GroupLayout pnlEarnedLayout = new javax.swing.GroupLayout(pnlEarned);
        pnlEarned.setLayout(pnlEarnedLayout);
        pnlEarnedLayout.setHorizontalGroup(
            pnlEarnedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlEarnedLayout.createSequentialGroup()
                .addGap(13, 13, 13)
                .addGroup(pnlEarnedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblEarnedTitle, 85, 130, Short.MAX_VALUE)
                    .addComponent(lblEarned, 70, 130, Short.MAX_VALUE))
                .addGap(13, 13, 13))
        );
        pnlEarnedLayout.setVerticalGroup(
            pnlEarnedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlEarnedLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblEarnedTitle)
                .addGap(4, 4, 4)
                .addComponent(lblEarned)
                .addGap(12, 12, 12))
        );

        pnlHours.setBackground(new java.awt.Color(255, 255, 255));

        lblHoursTitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblHoursTitle.setForeground(new java.awt.Color(83, 104, 118));
        lblHoursTitle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/time-t.png"))); // NOI18N
        lblHoursTitle.setText("Giờ trao đổi");

        lblHours.setFont(new java.awt.Font("Segoe UI", 1, 19)); // NOI18N
        lblHours.setForeground(new java.awt.Color(7, 111, 101));
        lblHours.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblHours.setText("0 giờ");

        javax.swing.GroupLayout pnlHoursLayout = new javax.swing.GroupLayout(pnlHours);
        pnlHours.setLayout(pnlHoursLayout);
        pnlHoursLayout.setHorizontalGroup(
            pnlHoursLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHoursLayout.createSequentialGroup()
                .addGap(13, 13, 13)
                .addGroup(pnlHoursLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblHoursTitle, 85, 130, Short.MAX_VALUE)
                    .addComponent(lblHours, 70, 130, Short.MAX_VALUE))
                .addGap(13, 13, 13))
        );
        pnlHoursLayout.setVerticalGroup(
            pnlHoursLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlHoursLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblHoursTitle)
                .addGap(4, 4, 4)
                .addComponent(lblHours)
                .addGap(12, 12, 12))
        );

        pnlStars.setBackground(new java.awt.Color(255, 255, 255));

        lblStarsTitle.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblStarsTitle.setForeground(new java.awt.Color(83, 104, 118));
        lblStarsTitle.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/star-t.png"))); // NOI18N
        lblStarsTitle.setText("Uy tín");

        lblStars.setFont(new java.awt.Font("Segoe UI", 1, 19)); // NOI18N
        lblStars.setForeground(new java.awt.Color(7, 111, 101));
        lblStars.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
        lblStars.setText("Chưa có");

        javax.swing.GroupLayout pnlStarsLayout = new javax.swing.GroupLayout(pnlStars);
        pnlStars.setLayout(pnlStarsLayout);
        pnlStarsLayout.setHorizontalGroup(
            pnlStarsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlStarsLayout.createSequentialGroup()
                .addGap(13, 13, 13)
                .addGroup(pnlStarsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblStarsTitle, 85, 130, Short.MAX_VALUE)
                    .addComponent(lblStars, 70, 130, Short.MAX_VALUE))
                .addGap(13, 13, 13))
        );
        pnlStarsLayout.setVerticalGroup(
            pnlStarsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlStarsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addComponent(lblStarsTitle)
                .addGap(4, 4, 4)
                .addComponent(lblStars)
                .addGap(12, 12, 12))
        );

        verify.setBackground(new java.awt.Color(255, 255, 255));
        verify.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        verify.setForeground(new java.awt.Color(7, 111, 101));
        verify.setText("Xác minh email để nhận 50 TimeCoin");
        verify.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                verifyActionPerformed(evt);
            }
        });

        pnlSuggestions.setBackground(new java.awt.Color(255, 255, 255));

        lblJobs.setFont(new java.awt.Font("Segoe UI", 1, 17)); // NOI18N
        lblJobs.setForeground(new java.awt.Color(23, 47, 60));
        lblJobs.setText("Việc hợp với bạn");

        btnReload.setBackground(new java.awt.Color(255, 255, 255));
        btnReload.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnReload.setForeground(new java.awt.Color(7, 111, 101));
        btnReload.setText("Tải lại");
        btnReload.setBorderPainted(false);
        btnReload.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReloadActionPerformed(evt);
            }
        });

        btnOpen.setBackground(new java.awt.Color(255, 255, 255));
        btnOpen.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnOpen.setForeground(new java.awt.Color(7, 111, 101));
        btnOpen.setText("Tìm thêm");
        btnOpen.setBorderPainted(false);
        btnOpen.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnOpenActionPerformed(evt);
            }
        });

        noJobs.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        noJobs.setForeground(new java.awt.Color(83, 104, 118));
        noJobs.setText("Chưa có tin đang nhận đơn.");

        tblJobs.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Công việc", "Kỹ năng", "Coin", "Người đăng"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblJobs.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblJobs.setForeground(new java.awt.Color(23, 47, 60));
        tblJobs.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblJobs.setShowVerticalLines(false);
        tblJobs.setFillsViewportHeight(true);
        tblJobs.setGridColor(new java.awt.Color(223, 232, 235));
        tblJobs.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblJobs.setSelectionForeground(new java.awt.Color(7, 111, 101));
        tblJobs.setRowHeight(48);
        scrJobs.setViewportView(tblJobs);

        javax.swing.GroupLayout pnlSuggestionsLayout = new javax.swing.GroupLayout(pnlSuggestions);
        pnlSuggestions.setLayout(pnlSuggestionsLayout);
        pnlSuggestionsLayout.setHorizontalGroup(
            pnlSuggestionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSuggestionsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(pnlSuggestionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlSuggestionsLayout.createSequentialGroup()
                        .addComponent(lblJobs, 0, 200, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnReload)
                        .addGap(9, 9, 9)
                        .addComponent(btnOpen))
                    .addComponent(noJobs, 0, 350, Short.MAX_VALUE)
                    .addComponent(scrJobs, 0, 458, Short.MAX_VALUE))
                .addGap(12, 12, 12))
        );
        pnlSuggestionsLayout.setVerticalGroup(
            pnlSuggestionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSuggestionsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(pnlSuggestionsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblJobs)
                    .addComponent(btnReload, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnOpen, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6, 6, 6)
                .addComponent(noJobs)
                .addGap(6, 6, 6)
                .addComponent(scrJobs, 60, 195, Short.MAX_VALUE)
                .addGap(12, 12, 12))
        );

        pnlNews.setBackground(new java.awt.Color(255, 255, 255));

        lblNews.setFont(new java.awt.Font("Segoe UI", 1, 17)); // NOI18N
        lblNews.setForeground(new java.awt.Color(23, 47, 60));
        lblNews.setText("Thông báo mới");

        btnNews.setBackground(new java.awt.Color(255, 255, 255));
        btnNews.setFont(new java.awt.Font("Segoe UI", 1, 13)); // NOI18N
        btnNews.setForeground(new java.awt.Color(7, 111, 101));
        btnNews.setText("Xem tất cả");
        btnNews.setBorderPainted(false);
        btnNews.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNewsActionPerformed(evt);
            }
        });

        noNews.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        noNews.setForeground(new java.awt.Color(83, 104, 118));
        noNews.setText("Bạn chưa có thông báo mới.");

        tblNews.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Thông báo", "Thời gian"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblNews.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblNews.setForeground(new java.awt.Color(23, 47, 60));
        tblNews.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblNews.setShowVerticalLines(false);
        tblNews.setFillsViewportHeight(true);
        tblNews.setGridColor(new java.awt.Color(223, 232, 235));
        tblNews.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblNews.setSelectionForeground(new java.awt.Color(7, 111, 101));
        tblNews.setRowHeight(48);
        scrNews.setViewportView(tblNews);

        javax.swing.GroupLayout pnlNewsLayout = new javax.swing.GroupLayout(pnlNews);
        pnlNews.setLayout(pnlNewsLayout);
        pnlNewsLayout.setHorizontalGroup(
            pnlNewsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlNewsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(pnlNewsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addGroup(pnlNewsLayout.createSequentialGroup()
                        .addComponent(lblNews, 0, 170, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addComponent(btnNews))
                    .addComponent(noNews, 0, 250, Short.MAX_VALUE)
                    .addComponent(scrNews, 0, 334, Short.MAX_VALUE))
                .addGap(12, 12, 12))
        );
        pnlNewsLayout.setVerticalGroup(
            pnlNewsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlNewsLayout.createSequentialGroup()
                .addGap(12, 12, 12)
                .addGroup(pnlNewsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(lblNews)
                    .addComponent(btnNews, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(6, 6, 6)
                .addComponent(noNews)
                .addGap(6, 6, 6)
                .addComponent(scrNews, 60, 195, Short.MAX_VALUE)
                .addGap(12, 12, 12))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlBanner, 0, 866, Short.MAX_VALUE)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlBalance, 115, 160, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(pnlHeld, 115, 160, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(pnlEarned, 115, 160, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(pnlHours, 115, 160, Short.MAX_VALUE)
                .addGap(12, 12, 12)
                .addComponent(pnlStars, 115, 160, Short.MAX_VALUE))
            .addComponent(verify, 0, 600, Short.MAX_VALUE)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlSuggestions, 330, 490, Short.MAX_VALUE)
                .addGap(14, 14, 14)
                .addComponent(pnlNews, 260, 364, Short.MAX_VALUE))
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlBanner, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.CENTER)
                    .addComponent(pnlBalance, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlHeld, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlEarned, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlHours, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(pnlStars, javax.swing.GroupLayout.PREFERRED_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(4, 4, 4)
                .addComponent(verify, javax.swing.GroupLayout.PREFERRED_SIZE, 34, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(12, 12, 12)
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(pnlSuggestions, 140, 284, Short.MAX_VALUE)
                    .addComponent(pnlNews, 140, 284, Short.MAX_VALUE)))
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnOpenActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnOpenActionPerformed
        MainForm.of(this).open(new JobForm(api));
    }//GEN-LAST:event_btnOpenActionPerformed

    private void btnReloadActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReloadActionPerformed
        load();
    }//GEN-LAST:event_btnReloadActionPerformed

    private void btnFindActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFindActionPerformed
        MainForm.of(this).open(new JobForm(api));
    }//GEN-LAST:event_btnFindActionPerformed

    private void btnNearActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNearActionPerformed
        MainForm.of(this).open(new NearbyForm(api));
    }//GEN-LAST:event_btnNearActionPerformed

    private void btnPostActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPostActionPerformed
        MainForm.of(this).postJob();
    }//GEN-LAST:event_btnPostActionPerformed

    private void verifyActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_verifyActionPerformed
        MainForm.of(this).open(new SettingsForm(api));
    }//GEN-LAST:event_verifyActionPerformed

    private void btnNewsActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNewsActionPerformed
        MainForm.of(this).open(new NotificationForm(api));
    }//GEN-LAST:event_btnNewsActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnFind;
    private javax.swing.JButton btnNear;
    private javax.swing.JButton btnNews;
    private javax.swing.JButton btnOpen;
    private javax.swing.JButton btnPost;
    private javax.swing.JButton btnReload;
    private javax.swing.JLabel lblArt;
    private javax.swing.JLabel lblBalance;
    private javax.swing.JLabel lblBalanceTitle;
    private javax.swing.JLabel lblEarned;
    private javax.swing.JLabel lblEarnedTitle;
    private javax.swing.JLabel lblHeld;
    private javax.swing.JLabel lblHeldTitle;
    private javax.swing.JLabel lblHours;
    private javax.swing.JLabel lblHoursTitle;
    private javax.swing.JLabel lblJobs;
    private javax.swing.JLabel lblNews;
    private javax.swing.JLabel lblStars;
    private javax.swing.JLabel lblStarsTitle;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JLabel lblWelcome;
    private javax.swing.JLabel noJobs;
    private javax.swing.JLabel noNews;
    private javax.swing.JPanel pnlBalance;
    private javax.swing.JPanel pnlBanner;
    private javax.swing.JPanel pnlEarned;
    private javax.swing.JPanel pnlHeld;
    private javax.swing.JPanel pnlHours;
    private javax.swing.JPanel pnlNews;
    private javax.swing.JPanel pnlStars;
    private javax.swing.JPanel pnlSuggestions;
    private javax.swing.JPanel pnlWelcome;
    private javax.swing.JScrollPane scrJobs;
    private javax.swing.JScrollPane scrNews;
    private javax.swing.JTable tblJobs;
    private javax.swing.JTable tblNews;
    private javax.swing.JButton verify;
    // End of variables declaration//GEN-END:variables
}
