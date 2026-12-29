package vn.edu.timebank.desktop.f08;

import com.fasterxml.jackson.databind.JsonNode;
import java.awt.Component;
import vn.edu.timebank.desktop.Api;
import vn.edu.timebank.desktop.Ui;

/** F08 · Điều khoản, tệp kết quả và chat để phân xử tranh chấp. */
public class EvidenceForm extends javax.swing.JDialog {
    private final Api api;
    private final JsonNode report;
    private int page;

    public EvidenceForm(Component owner, Api api, JsonNode report) {
        super(Ui.window(owner), ModalityType.APPLICATION_MODAL);
        this.api = api;
        this.report = report;
        initComponents();
        Ui.place(this, owner);
        load();
    }

    private void load() {
        Ui.run(this, () -> api.get("/admin/disputes/" + report.get("id").asText() + "/evidence?page=" + page), r -> {
            JsonNode c = r.get("contract");
            boolean file = !Ui.blank(c.get("file_size"));
            txtTerms.setText(Ui.terms(c.get("terms")) + "Ký quỹ lúc: " + Ui.time(c.get("signed_at")));
            lblFile.setText(Ui.blank(c.get("submitted_at")) ? "Chưa nộp kết quả" : "Nộp lúc " + Ui.time(c.get("submitted_at")) + (file ? ", " + c.get("file_size").asText() + " byte" : ", việc trực tiếp nên không có tệp"));
            btnFile.setEnabled(file);
            Ui.fill(tblMessages, r.get("messages"), m -> new Object[]{Ui.time(m.get("sent_at")), m.get("by_employer").asBoolean() ? "Người thuê" : "Người làm", Ui.text(m.get("body")) + (Ui.text(m.get("status")).equals("ACCEPTED") ? " (hai bên đã chốt)" : "")});
            btnPrev.setEnabled(page > 0);
            btnNext.setEnabled(r.get("messages").size() > 100);
        });
    }

    /** Mã trong khối này do NetBeans sinh ra từ tab Design, đừng sửa tay. */
    @SuppressWarnings("unchecked")
    // <editor-fold defaultstate="collapsed" desc="Generated Code">//GEN-BEGIN:initComponents
    private void initComponents() {

        pnlBody = new javax.swing.JPanel();
        lblTitle = new javax.swing.JLabel();
        scrTerms = new javax.swing.JScrollPane();
        txtTerms = new javax.swing.JTextArea();
        lblFile = new javax.swing.JLabel();
        btnFile = new javax.swing.JButton();
        scrMessages = new javax.swing.JScrollPane();
        tblMessages = new javax.swing.JTable();
        btnPrev = new javax.swing.JButton();
        btnNext = new javax.swing.JButton();
        btnClose = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);
        setTitle("Bằng chứng của hợp đồng");

        pnlBody.setBackground(new java.awt.Color(255, 255, 255));

        lblTitle.setFont(new java.awt.Font("Segoe UI", 1, 22)); // NOI18N
        lblTitle.setForeground(new java.awt.Color(23, 47, 60));
        lblTitle.setText("Bằng chứng của hợp đồng");

        txtTerms.setColumns(20);
        txtTerms.setEditable(false);
        txtTerms.setLineWrap(true);
        txtTerms.setRows(4);
        txtTerms.setWrapStyleWord(true);
        txtTerms.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        txtTerms.setForeground(new java.awt.Color(23, 47, 60));
        scrTerms.setViewportView(txtTerms);

        lblFile.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        lblFile.setForeground(new java.awt.Color(23, 47, 60));
        lblFile.setText("…");

        btnFile.setBackground(new java.awt.Color(255, 255, 255));
        btnFile.setFont(new java.awt.Font("Segoe UI", 1, 14)); // NOI18N
        btnFile.setForeground(new java.awt.Color(7, 111, 101));
        btnFile.setIcon(new javax.swing.ImageIcon(getClass().getResource("/desktop/icons/file-t.png"))); // NOI18N
        btnFile.setText("Tải tệp kết quả");
        btnFile.addActionListener(new java.awt.event.ActionListener() {
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                btnFileActionPerformed(evt);
            }
        });

        tblMessages.setModel(new javax.swing.table.DefaultTableModel(
            new Object [][] {

            },
            new String [] {
                "Lúc", "Người gửi", "Nội dung"
            }
        ) {
            boolean[] canEdit = new boolean [] {
                false, false, false
            };

            public boolean isCellEditable(int rowIndex, int columnIndex) {
                return canEdit [columnIndex];
            }
        });
        tblMessages.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        tblMessages.setForeground(new java.awt.Color(23, 47, 60));
        tblMessages.setFont(new java.awt.Font("Segoe UI", 0, 14)); // NOI18N
        tblMessages.setRowHeight(36);
        tblMessages.setShowVerticalLines(false);
        tblMessages.setFillsViewportHeight(true);
        tblMessages.setGridColor(new java.awt.Color(223, 232, 235));
        tblMessages.setSelectionBackground(new java.awt.Color(225, 245, 241));
        tblMessages.setSelectionForeground(new java.awt.Color(7, 111, 101));
        scrMessages.setViewportView(tblMessages);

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

        btnClose.setBackground(new java.awt.Color(255, 255, 255));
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
                    .addComponent(lblTitle, 0, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(scrTerms, 0, 340, Short.MAX_VALUE)
                        .addGap(9, 9, 9)
                        .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                            .addComponent(lblFile, 0, 300, Short.MAX_VALUE)
                            .addComponent(btnFile)))
                    .addComponent(scrMessages, 0, 760, Short.MAX_VALUE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(btnPrev)
                        .addGap(9, 9, 9)
                        .addComponent(btnNext)
                        .addPreferredGap(javax.swing.LayoutStyle.ComponentPlacement.RELATED, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
                        .addComponent(btnClose)))
                .addGap(20, 20, 20))
        );
        pnlBodyLayout.setVerticalGroup(
            pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(pnlBodyLayout.createSequentialGroup()
                .addGap(20, 20, 20)
                .addComponent(lblTitle)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                    .addComponent(scrTerms, javax.swing.GroupLayout.PREFERRED_SIZE, 170, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addGroup(pnlBodyLayout.createSequentialGroup()
                        .addComponent(lblFile)
                        .addGap(10, 10, 10)
                        .addComponent(btnFile, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)))
                .addGap(10, 10, 10)
                .addComponent(scrMessages, 0, 280, Short.MAX_VALUE)
                .addGap(10, 10, 10)
                .addGroup(pnlBodyLayout.createParallelGroup(javax.swing.GroupLayout.Alignment.BASELINE)
                    .addComponent(btnPrev, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnNext, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE)
                    .addComponent(btnClose, javax.swing.GroupLayout.PREFERRED_SIZE, 36, javax.swing.GroupLayout.PREFERRED_SIZE))
                .addGap(20, 20, 20))
        );

        javax.swing.GroupLayout layout = new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE)
        );
        layout.setVerticalGroup(
            layout.createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
            .addGroup(layout.createSequentialGroup()
                .addComponent(pnlBody, javax.swing.GroupLayout.DEFAULT_SIZE, javax.swing.GroupLayout.DEFAULT_SIZE, Short.MAX_VALUE))
        );

        pack();
    }// </editor-fold>//GEN-END:initComponents

    private void btnFileActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnFileActionPerformed
        Ui.run(this, () -> api.bytes("/admin/disputes/" + report.get("id").asText() + "/file"), file -> Ui.saveFile(this, "ket-qua", file));
    }//GEN-LAST:event_btnFileActionPerformed

    private void btnPrevActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnPrevActionPerformed
        page--;
        load();
    }//GEN-LAST:event_btnPrevActionPerformed

    private void btnNextActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnNextActionPerformed
        page++;
        load();
    }//GEN-LAST:event_btnNextActionPerformed

    private void btnCloseActionPerformed(java.awt.event.ActionEvent evt) {//GEN-FIRST:event_btnCloseActionPerformed
        dispose();
    }//GEN-LAST:event_btnCloseActionPerformed

    // Variables declaration - do not modify//GEN-BEGIN:variables
    private javax.swing.JButton btnClose;
    private javax.swing.JButton btnFile;
    private javax.swing.JButton btnNext;
    private javax.swing.JButton btnPrev;
    private javax.swing.JLabel lblFile;
    private javax.swing.JLabel lblTitle;
    private javax.swing.JPanel pnlBody;
    private javax.swing.JScrollPane scrMessages;
    private javax.swing.JScrollPane scrTerms;
    private javax.swing.JTable tblMessages;
    private javax.swing.JTextArea txtTerms;
    // End of variables declaration//GEN-END:variables
}
