package vn.edu.timebank.desktop.f07;

import com.fasterxml.jackson.databind.JsonNode;
import java.util.StringJoiner;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F07 · Đánh giá hai chiều sau khi hoàn thành hợp đồng. */
public class RatingForm extends javax.swing.JPanel {
    private final Api api;
    private int received, sent;

    public RatingForm(Api api) {
        this.api = api;
        initComponents();
        load();
    }

    /** Mỗi trang 20 đánh giá, máy chủ gửi thêm dòng thứ 21 để báo còn trang sau. */
    private void load() {
        Ui.run(this, () -> new JsonNode[]{api.get("/me/ratings/waiting"), api.get("/me/ratings/received?page=" + received), api.get("/me/ratings/sent?page=" + sent)}, r -> {
            Ui.fill(tblWaiting, r[0], w -> new Object[]{Ui.text(w.get("title")), Ui.text(w.get("partnerName")), Ui.vi(w.get("role")), Ui.time(w.get("due")), w.get("answered").asBoolean() ? "Đã đánh giá bạn" : ""});
            Ui.fill(tblReceived, r[1], x -> new Object[]{Ui.text(x.get("title")), Ui.text(x.get("partnerName")), Ui.stars(x.get("stars")), tags(x), Ui.text(x.get("comment")), Ui.time(x.get("createdAt"))});
            Ui.fill(tblSent, r[2], x -> new Object[]{Ui.text(x.get("title")), Ui.text(x.get("partnerName")), Ui.stars(x.get("stars")), tags(x), Ui.text(x.get("comment")),
                x.get("hidden").asBoolean() ? "Quản trị viên đã ẩn" : x.get("visible").asBoolean() ? "Đã hiện" : "Hiện khi đối tác đánh giá hoặc sau " + Ui.time(x.get("due"))});
            btnPrevReceived.setEnabled(received > 0);
            btnNextReceived.setEnabled(r[1].size() > 20);
            btnPrevSent.setEnabled(sent > 0);
            btnNextSent.setEnabled(r[2].size() > 20);
        });
    }
    /** Các nhãn cách nhau bằng dấu phẩy. */
    public static String tags(JsonNode rating) {
        var text = new StringJoiner(", ");
        for (JsonNode tag : rating.get("tags")) text.add(tag.asText());
        return text.toString();
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        lblTitle = new javax.swing.JLabel();
        tabRating = new javax.swing.JTabbedPane();
        pnlWaiting = new javax.swing.JPanel();
        scrWaiting = new javax.swing.JScrollPane();
        tblWaiting = new javax.swing.JTable();
        btnRate = new javax.swing.JButton();
        pnlReceived = new javax.swing.JPanel();
        scrReceived = new javax.swing.JScrollPane();
        tblReceived = new javax.swing.JTable();
        btnPrevReceived = new javax.swing.JButton();
        btnNextReceived = new javax.swing.JButton();
        pnlSent = new javax.swing.JPanel();
        scrSent = new javax.swing.JScrollPane();
        tblSent = new javax.swing.JTable();
        btnPrevSent = new javax.swing.JButton();
        btnNextSent = new javax.swing.JButton();

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 20)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(15, 118, 110));
        lblTitle.setText("Đánh giá");

        tblWaiting.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Công việc", "Đối tác", "Bạn là", "Hạn đánh giá", "Tình trạng"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblWaiting.setRowHeight(26);
        tblWaiting.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrWaiting.setViewportView(tblWaiting);

        btnRate.setBackground(new java.awt.Color(15, 118, 110));
        btnRate.setForeground(new java.awt.Color(255, 255, 255));
        btnRate.setText("Đánh giá");
        btnRate.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnRateActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlWaitingLayout = new javax.swing.GroupLayout(pnlWaiting);
        pnlWaiting.setLayout(pnlWaitingLayout);
        pnlWaitingLayout.setHorizontalGroup(
            pnlWaitingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlWaitingLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlWaitingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrWaiting, 0, 600, Short.MAX_VALUE)
                    .addComponent(btnRate))
                .addContainerGap())
        );
        pnlWaitingLayout.setVerticalGroup(
            pnlWaitingLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlWaitingLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(scrWaiting, 0, 400, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(btnRate)
                .addContainerGap())
        );

        tabRating.addTab("Chờ bạn đánh giá", pnlWaiting);

        tblReceived.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Công việc", "Người gửi", "Sao", "Nhãn", "Nhận xét", "Lúc"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblReceived.setRowHeight(26);
        tblReceived.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrReceived.setViewportView(tblReceived);

        btnPrevReceived.setText("Trang trước");
        btnPrevReceived.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrevReceivedActionPerformed(evt);
            }
        });

        btnNextReceived.setText("Trang sau");
        btnNextReceived.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNextReceivedActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlReceivedLayout = new javax.swing.GroupLayout(pnlReceived);
        pnlReceived.setLayout(pnlReceivedLayout);
        pnlReceivedLayout.setHorizontalGroup(
            pnlReceivedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlReceivedLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlReceivedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrReceived, 0, 600, Short.MAX_VALUE)
                    .addGroup(pnlReceivedLayout.createSequentialGroup()
                        .addComponent(btnPrevReceived)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnNextReceived)))
                .addContainerGap())
        );
        pnlReceivedLayout.setVerticalGroup(
            pnlReceivedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlReceivedLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(scrReceived, 0, 400, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlReceivedLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnPrevReceived)
                    .addComponent(btnNextReceived))
                .addContainerGap())
        );

        tabRating.addTab("Bạn nhận được", pnlReceived);

        tblSent.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Công việc", "Người nhận", "Sao", "Nhãn", "Nhận xét", "Hiển thị"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false, false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblSent.setRowHeight(26);
        tblSent.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        scrSent.setViewportView(tblSent);

        btnPrevSent.setText("Trang trước");
        btnPrevSent.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnPrevSentActionPerformed(evt);
            }
        });

        btnNextSent.setText("Trang sau");
        btnNextSent.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnNextSentActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout pnlSentLayout = new javax.swing.GroupLayout(pnlSent);
        pnlSent.setLayout(pnlSentLayout);
        pnlSentLayout.setHorizontalGroup(
            pnlSentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSentLayout.createSequentialGroup()
                .addContainerGap()
                .addGroup(pnlSentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrSent, 0, 600, Short.MAX_VALUE)
                    .addGroup(pnlSentLayout.createSequentialGroup()
                        .addComponent(btnPrevSent)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(btnNextSent)))
                .addContainerGap())
        );
        pnlSentLayout.setVerticalGroup(
            pnlSentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlSentLayout.createSequentialGroup()
                .addContainerGap()
                .addComponent(scrSent, 0, 400, Short.MAX_VALUE)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addGroup(pnlSentLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnPrevSent)
                    .addComponent(btnNextSent))
                .addContainerGap())
        );

        tabRating.addTab("Bạn đã gửi", pnlSent);

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(this);
        this.setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addGroup(layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(lblTitle)
                    .addComponent(tabRating, 0, 800, Short.MAX_VALUE))
                .addContainerGap())
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addContainerGap()
                .addComponent(lblTitle)
                .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                .addComponent(tabRating, 0, 420, Short.MAX_VALUE)
                .addContainerGap())
        );
    }// </editor-fold>//GEN-END:initComponents

    private void btnRateActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnRateActionPerformed
        JsonNode contract = Ui.need(tblWaiting);
        if (contract == null) return;
        new RateForm(this, api, contract).setVisible(true);
        load();
    }//GEN-LAST:event_btnRateActionPerformed

    private void btnPrevReceivedActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevReceivedActionPerformed
        received--;
        load();
    }//GEN-LAST:event_btnPrevReceivedActionPerformed

    private void btnNextReceivedActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextReceivedActionPerformed
        received++;
        load();
    }//GEN-LAST:event_btnNextReceivedActionPerformed

    private void btnPrevSentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevSentActionPerformed
        sent--;
        load();
    }//GEN-LAST:event_btnPrevSentActionPerformed

    private void btnNextSentActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextSentActionPerformed
        sent++;
        load();
    }//GEN-LAST:event_btnNextSentActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnNextReceived;
    private javax.swing.JButton btnNextSent;
    private javax.swing.JButton btnPrevReceived;
    private javax.swing.JButton btnPrevSent;
    private javax.swing.JButton btnRate;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlReceived;
    private javax.swing.JPanel pnlSent;
    private javax.swing.JPanel pnlWaiting;
    private javax.swing.JScrollPane scrReceived;
    private javax.swing.JScrollPane scrSent;
    private javax.swing.JScrollPane scrWaiting;
    private javax.swing.JTabbedPane tabRating;
    private javax.swing.JTable tblReceived;
    private javax.swing.JTable tblSent;
    private javax.swing.JTable tblWaiting;
    // End of variables declaration//GEN-END:variables
}
