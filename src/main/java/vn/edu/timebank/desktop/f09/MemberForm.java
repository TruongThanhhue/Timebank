package vn.edu.timebank.desktop.f09;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import java.util.StringJoiner;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;
import vn.edu.timebank.desktop.MainForm;
import vn.edu.timebank.desktop.f04.BookingForm;
import vn.edu.timebank.desktop.f07.RatingForm;
import vn.edu.timebank.desktop.f08.ReportCreateForm;

/** F09 · Hồ sơ công khai: kỹ năng, việc đã làm, đã đăng, đánh giá, chứng chỉ. */
public class MemberForm extends javax.swing.JPanel {
    private final Api api;
    private final String member;
    private int page;

    public static void showDialog(Component owner, Api api, String member) {
        var dialog = new javax.swing.JDialog(Ui.window(owner), "Hồ sơ thành viên", java.awt.Dialog.ModalityType.APPLICATION_MODAL);
        dialog.setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        dialog.add(new MemberForm(api, member));
        dialog.pack();
        Ui.place(dialog, owner);
        dialog.setVisible(true);
    }

    public MemberForm(Api api, String member) {
        this.api = api;
        this.member = member;
        initComponents();
        boolean me = member.equals(api.memberId());
        btnBook.setVisible(!me);
        btnReport.setVisible(!me);
        btnHide.setVisible(api.isAdmin());
        Ui.run(this, () -> new Object[]{api.get("/profiles/" + member), api.get("/members/" + member + "/reputation"), api.bytes("/members/" + member + "/media/avatar"), api.bytes("/members/" + member + "/media/cover")}, r -> {
            var profile = (JsonNode) r[0];
            var info = new StringJoiner(" · ").add("Hình thức ưu tiên: " + Ui.vi(profile.get("preferredMode")));
            for (JsonNode s : (JsonNode) r[1]) info.add(Ui.vi(s.get("role")) + " " + s.get("stars").asText() + "/5 (" + s.get("ratings").asText() + " đánh giá)");
            lblName.setText(Ui.text(profile.get("displayName")));
            lblInfo.setText(info.toString());
            txtBio.setText(Ui.blank(profile.get("bio")) ? "Chưa có phần giới thiệu." : Ui.text(profile.get("bio")));
            Ui.image(lblAvatar, (byte[]) r[2], 110, 110);
            Ui.image(lblCover, (byte[]) r[3], 760, 110);
            lblCover.setVisible(lblCover.getIcon() != null);
            Ui.fill(tblSkills, profile.get("skills"), ProfileForm::skill);
        });
        load();
    }

    public MemberForm work() {
        tabMember.setSelectedComponent(pnlDone);
        btnClose.setText("Về tổng quan");
        return this;
    }

    /** Một số trang dùng chung cho mọi thẻ. */
    private void load() {
        String path = "/members/" + member, at = "page=" + page;
        Ui.run(this, () -> new JsonNode[]{api.get(path + "/work?done=true&" + at), api.get(path + "/work?done=false&" + at), api.get(path + "/ratings?" + at), api.get(path + "/ratings/given?" + at), api.get("/profiles/" + member + "/credentials?" + at)}, r -> {
            Ui.fill(tblDone, r[0], this::work);
            Ui.fill(tblPosted, r[1], this::work);
            Ui.fill(tblRatings, r[2], this::rating);
            Ui.fill(tblGiven, r[3], this::rating);
            Ui.fill(tblCredentials, r[4].get("items"), c -> new Object[]{Ui.text(c.get("title")), Ui.text(c.get("skillName")), Ui.blank(c.get("level")) ? "Chưa xác minh" : "Cấp " + c.get("level").asText(), Ui.text(c.get("issuer")), Ui.day(c.get("validUntil"))});
            lblPage.setText("Trang " + (page + 1));
            btnPrev.setEnabled(page > 0);
            btnNext.setEnabled(r[0].size() > 20 || r[1].size() > 20 || r[2].size() > 20 || r[3].size() > 20 || r[4].get("hasNext").asBoolean());
        });
    }
    private Object[] work(JsonNode w) {
        return new Object[]{Ui.text(w.get("title")), Ui.text(w.get("skill")), Ui.vi(w.get("workMode")), w.get("price").asLong(), Ui.vi(w.get("state")), Ui.time(w.get("at"))};
    }
    private Object[] rating(JsonNode r) {
        return new Object[]{Ui.vi(r.get("role")), Ui.stars(r.get("stars")), RatingForm.tags(r), Ui.text(r.get("comment")) + (r.path("hidden").asBoolean() ? " (đã ẩn)" : ""), Ui.text(r.get("skill")), Ui.time(r.get("createdAt"))};
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblCover = new javax.swing.JLabel();
        lblAvatar = new javax.swing.JLabel();
        lblName = new javax.swing.JLabel();
        lblInfo = new javax.swing.JLabel();
        scrBio = new javax.swing.JScrollPane();
        txtBio = new javax.swing.JTextArea();
        tabMember = new javax.swing.JTabbedPane();
        pnlSkills = new javax.swing.JPanel();
        scrSkills = new javax.swing.JScrollPane();
        tblSkills = new javax.swing.JTable();
        pnlDone = new javax.swing.JPanel();
        scrDone = new javax.swing.JScrollPane();
        tblDone = new javax.swing.JTable();
        pnlPosted = new javax.swing.JPanel();
        scrPosted = new javax.swing.JScrollPane();
        tblPosted = new javax.swing.JTable();
        pnlRatings = new javax.swing.JPanel();
        scrRatings = new javax.swing.JScrollPane();
        tblRatings = new javax.swing.JTable();
        pnlGiven = new javax.swing.JPanel();
        scrGiven = new javax.swing.JScrollPane();
        tblGiven = new javax.swing.JTable();
        pnlCredentials = new javax.swing.JPanel();
        scrCredentials = new javax.swing.JScrollPane();
        tblCredentials = new javax.swing.JTable();
        btnImage = new javax.swing.JButton();
        btnBook = new javax.swing.JButton();
        btnReport = new javax.swing.JButton();
        btnHide = new javax.swing.JButton();
        btnPrev = new javax.swing.JButton();
        lblPage = new javax.swing.JLabel();
        btnNext = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setBackground(new java.awt.Color(255, 255, 255));

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblCover.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblCover.setForeground(new java.awt.Color(23, 47, 60));
        lblCover.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblCover.setText("Chưa có ảnh bìa");

        lblAvatar.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblAvatar.setForeground(new java.awt.Color(23, 47, 60));
        lblAvatar.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        lblAvatar.setBorder(javax.swing.BorderFactory.createLineBorder(new java.awt.Color(203, 213, 225)));
        lblAvatar.setText("Chưa có ảnh");

        lblName.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblName.setForeground(new java.awt.Color(7, 111, 101));
        lblName.setText("Tên thành viên");

        lblInfo.setFont(new java.awt.Font("Segoe UI", 0, 13)); // NOI18N
        lblInfo.setForeground(new java.awt.Color(83, 104, 118));
        lblInfo.setText("Vai trò · Điểm uy tín · Hình thức ưu tiên");

        txtBio.setColumns(20);
        txtBio.setEditable(false);
        txtBio.setLineWrap(true);
        txtBio.setRows(4);
        txtBio.setWrapStyleWord(true);
        txtBio.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtBio.setForeground(new java.awt.Color(23, 47, 60));
        txtBio.setText("Phần giới thiệu hiện ở đây.");
        txtBio.setBackground(new java.awt.Color(251, 253, 253));
        scrBio.setViewportView(txtBio);

        tabMember.setForeground(new java.awt.Color(23, 47, 60));
        tabMember.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N

        pnlSkills.setBackground(new java.awt.Color(255, 255, 255));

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
        tblSkills.setFillsViewportHeight(true);
        tblSkills.setGridColor(new java.awt.Color(223, 232, 235));
        tblSkills.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblSkills.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrSkills.setViewportView(tblSkills);

        javax.swing.GroupLayout pnlSkillsLayout = new javax.swing.GroupLayout(pnlSkills);
        pnlSkills.setLayout(pnlSkillsLayout);
        pnlSkillsLayout.setHorizontalGroup(
            pnlSkillsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSkillsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrSkills, 0, 720, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
        pnlSkillsLayout.setVerticalGroup(
            pnlSkillsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSkillsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrSkills, 0, 230, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );

        tabMember.addTab("Kỹ năng", pnlSkills);

        pnlDone.setBackground(new java.awt.Color(255, 255, 255));

        tblDone.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Việc", "Kỹ năng", "Hình thức", "TimeCoin", "Trạng thái", "Lúc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblDone.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblDone.setForeground(new java.awt.Color(23, 47, 60));
        tblDone.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblDone.setRowHeight(36);
        tblDone.setFillsViewportHeight(true);
        tblDone.setGridColor(new java.awt.Color(223, 232, 235));
        tblDone.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblDone.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrDone.setViewportView(tblDone);

        javax.swing.GroupLayout pnlDoneLayout = new javax.swing.GroupLayout(pnlDone);
        pnlDone.setLayout(pnlDoneLayout);
        pnlDoneLayout.setHorizontalGroup(
            pnlDoneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDoneLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrDone, 0, 720, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
        pnlDoneLayout.setVerticalGroup(
            pnlDoneLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlDoneLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrDone, 0, 230, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );

        tabMember.addTab("Việc đã làm", pnlDone);

        pnlPosted.setBackground(new java.awt.Color(255, 255, 255));

        tblPosted.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Việc", "Kỹ năng", "Hình thức", "TimeCoin", "Trạng thái", "Lúc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblPosted.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblPosted.setForeground(new java.awt.Color(23, 47, 60));
        tblPosted.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblPosted.setRowHeight(36);
        tblPosted.setFillsViewportHeight(true);
        tblPosted.setGridColor(new java.awt.Color(223, 232, 235));
        tblPosted.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblPosted.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrPosted.setViewportView(tblPosted);

        javax.swing.GroupLayout pnlPostedLayout = new javax.swing.GroupLayout(pnlPosted);
        pnlPosted.setLayout(pnlPostedLayout);
        pnlPostedLayout.setHorizontalGroup(
            pnlPostedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPostedLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrPosted, 0, 720, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
        pnlPostedLayout.setVerticalGroup(
            pnlPostedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlPostedLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrPosted, 0, 230, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );

        tabMember.addTab("Việc đã đăng", pnlPosted);

        pnlRatings.setBackground(new java.awt.Color(255, 255, 255));

        tblRatings.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Vai trò", "Sao", "Nhãn", "Nhận xét", "Kỹ năng", "Lúc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblRatings.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblRatings.setForeground(new java.awt.Color(23, 47, 60));
        tblRatings.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblRatings.setRowHeight(36);
        tblRatings.setFillsViewportHeight(true);
        tblRatings.setGridColor(new java.awt.Color(223, 232, 235));
        tblRatings.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblRatings.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrRatings.setViewportView(tblRatings);

        javax.swing.GroupLayout pnlRatingsLayout = new javax.swing.GroupLayout(pnlRatings);
        pnlRatings.setLayout(pnlRatingsLayout);
        pnlRatingsLayout.setHorizontalGroup(
            pnlRatingsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlRatingsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrRatings, 0, 720, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
        pnlRatingsLayout.setVerticalGroup(
            pnlRatingsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlRatingsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrRatings, 0, 230, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );

        tabMember.addTab("Đánh giá nhận được", pnlRatings);

        pnlGiven.setBackground(new java.awt.Color(255, 255, 255));

        tblGiven.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Vai trò", "Sao", "Nhãn", "Nhận xét", "Kỹ năng", "Lúc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblGiven.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblGiven.setForeground(new java.awt.Color(23, 47, 60));
        tblGiven.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblGiven.setRowHeight(36);
        tblGiven.setFillsViewportHeight(true);
        tblGiven.setGridColor(new java.awt.Color(223, 232, 235));
        tblGiven.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblGiven.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrGiven.setViewportView(tblGiven);

        javax.swing.GroupLayout pnlGivenLayout = new javax.swing.GroupLayout(pnlGiven);
        pnlGiven.setLayout(pnlGivenLayout);
        pnlGivenLayout.setHorizontalGroup(
            pnlGivenLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlGivenLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrGiven, 0, 720, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );
        pnlGivenLayout.setVerticalGroup(
            pnlGivenLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlGivenLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrGiven, 0, 230, Short.MAX_VALUE)
                .addGap(16, 16, 16))
        );

        tabMember.addTab("Đánh giá đã gửi", pnlGiven);

        pnlCredentials.setBackground(new java.awt.Color(255, 255, 255));

        tblCredentials.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Chứng chỉ", "Kỹ năng", "Cấp", "Nơi cấp", "Hiệu lực đến"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblCredentials.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblCredentials.setForeground(new java.awt.Color(23, 47, 60));
        tblCredentials.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblCredentials.setRowHeight(36);
        tblCredentials.setFillsViewportHeight(true);
        tblCredentials.setGridColor(new java.awt.Color(223, 232, 235));
        tblCredentials.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblCredentials.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrCredentials.setViewportView(tblCredentials);

        btnImage.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnImage.setForeground(new java.awt.Color(7, 111, 101));
        btnImage.setText("Xem ảnh đã che thông tin");
        btnImage.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnImageActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlCredentialsLayout = new javax.swing.GroupLayout(pnlCredentials);
        pnlCredentials.setLayout(pnlCredentialsLayout);
        pnlCredentialsLayout.setHorizontalGroup(
            pnlCredentialsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCredentialsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addGroup(pnlCredentialsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrCredentials, 0, 720, Short.MAX_VALUE)
                    .addComponent(btnImage))
                .addGap(16, 16, 16))
        );
        pnlCredentialsLayout.setVerticalGroup(
            pnlCredentialsLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlCredentialsLayout.createSequentialGroup()
                .addGap(16, 16, 16)
                .addComponent(scrCredentials, 0, 190, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addComponent(btnImage, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(16, 16, 16))
        );

        tabMember.addTab("Chứng chỉ công khai", pnlCredentials);

        btnBook.setBackground(new java.awt.Color(8, 126, 115));
        btnBook.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnBook.setForeground(new java.awt.Color(255, 255, 255));
        btnBook.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/calendar-w.png"))); // NOI18N
        btnBook.setText("Đặt lịch");
        btnBook.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnBookActionPerformed(evt);
            }
        });

        btnReport.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnReport.setForeground(new java.awt.Color(7, 111, 101));
        btnReport.setText("Tố cáo");
        btnReport.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnReportActionPerformed(evt);
            }
        });

        btnHide.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnHide.setForeground(new java.awt.Color(7, 111, 101));
        btnHide.setText("Ẩn đánh giá nhận được");
        btnHide.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnHideActionPerformed(evt);
            }
        });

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

        btnNext.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnNext.setForeground(new java.awt.Color(7, 111, 101));
        btnNext.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/right-t.png"))); // NOI18N
        btnNext.setText("Trang sau");
        btnNext.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNextActionPerformed(evt);
            }
        });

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
                    .addComponent(lblCover, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(lblAvatar, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(9, 9, 9)
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblName)
                            .addComponent(lblInfo, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                            .addComponent(scrBio, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)))
                    .addComponent(tabMember, 0, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnBook)
                        .addGap(9, 9, 9)
                        .addComponent(btnReport)
                        .addGap(9, 9, 9)
                        .addComponent(btnHide)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnPrev)
                        .addGap(9, 9, 9)
                        .addComponent(lblPage)
                        .addGap(9, 9, 9)
                        .addComponent(btnNext)
                        .addGap(9, 9, 9)
                        .addComponent(btnClose)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblCover, 0, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblAvatar, javax.swing.GroupLayout.PREFERRED_SIZE, 110, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(lblName)
                        .addGap(10, 10, 10)
                        .addComponent(lblInfo)
                        .addGap(10, 10, 10)
                        .addComponent(scrBio, javax.swing.GroupLayout.PREFERRED_SIZE, 56, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(10, 10, 10)
                .addComponent(tabMember, 200, 290, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnBook, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnReport, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnHide, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnPrev, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(lblPage)
                    .addComponent(btnNext, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(20, 20, 20))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );

    }// </editor-fold>//GEN-END:initComponents

    private void btnImageActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnImageActionPerformed
        JsonNode c = Ui.need(tblCredentials);
        if (c == null) return;
        if (c.get("pages").asInt() == 0) Ui.info(this, "Chứng chỉ này chưa được xác minh nên chưa có ảnh.");
        else Ui.run(this, () -> api.bytes("/profiles/" + member + "/credentials/" + c.get("id").asText() + "/pages/1"), picture -> Ui.showImage(this, Ui.text(c.get("title")), picture));
    }//GEN-LAST:event_btnImageActionPerformed

    private void btnBookActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnBookActionPerformed
        new BookingForm(this, api, member, null).setVisible(true);
    }//GEN-LAST:event_btnBookActionPerformed

    private void btnReportActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnReportActionPerformed
        new ReportCreateForm(this, api, member).setVisible(true);
    }//GEN-LAST:event_btnReportActionPerformed

    private void btnHideActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnHideActionPerformed
        JsonNode rating = Ui.need(tblRatings);
        if (rating != null && Ui.ask(this, "Ẩn đánh giá này khỏi hồ sơ và điểm uy tín?"))
            Ui.act(this, () -> api.put("/admin/ratings/" + rating.get("id").asText() + "/hidden", Api.body("hidden", true)), this::load);
    }//GEN-LAST:event_btnHideActionPerformed

    private void btnPrevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevActionPerformed
        page--;
        load();
    }//GEN-LAST:event_btnPrevActionPerformed

    private void btnNextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextActionPerformed
        page++;
        load();
    }//GEN-LAST:event_btnNextActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        if (Ui.window(this) instanceof javax.swing.JDialog dialog) dialog.dispose();
        else MainForm.of(this).open(new ProfileForm(api));
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnBook;
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnHide;
    private javax.swing.JButton btnImage;
    private javax.swing.JButton btnNext;
    private javax.swing.JButton btnPrev;
    private javax.swing.JButton btnReport;
    private javax.swing.JLabel lblAvatar;
    private javax.swing.JLabel lblCover;
    private javax.swing.JLabel lblInfo;
    private javax.swing.JLabel lblName;
    private javax.swing.JLabel lblPage;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JPanel pnlCredentials;
    private javax.swing.JPanel pnlDone;
    private javax.swing.JPanel pnlGiven;
    private javax.swing.JPanel pnlPosted;
    private javax.swing.JPanel pnlRatings;
    private javax.swing.JPanel pnlSkills;
    private javax.swing.JScrollPane scrBio;
    private javax.swing.JScrollPane scrCredentials;
    private javax.swing.JScrollPane scrDone;
    private javax.swing.JScrollPane scrGiven;
    private javax.swing.JScrollPane scrPosted;
    private javax.swing.JScrollPane scrRatings;
    private javax.swing.JScrollPane scrSkills;
    private javax.swing.JTabbedPane tabMember;
    private javax.swing.JTable tblCredentials;
    private javax.swing.JTable tblDone;
    private javax.swing.JTable tblGiven;
    private javax.swing.JTable tblPosted;
    private javax.swing.JTable tblRatings;
    private javax.swing.JTable tblSkills;
    private javax.swing.JTextArea txtBio;
    // End of variables declaration//GEN-END:variables
}
