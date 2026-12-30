package vn.edu.timebank.desktop;

import java.awt.*;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import javax.swing.*;

/** Navigation state for the buttons and panels owned by MainForm.form. */
final class Workspace {
    private final JPanel menu, jobHeading;
    private final JScrollPane sidebar, page;
    private final JLabel path;
    private final Map<String,JButton> routes = new HashMap<>();
    private final Map<JButton,JButton> parents = new HashMap<>();
    private final Map<JButton,JPanel> groups = new HashMap<>();
    private JButton active, expanded;

    Workspace(JPanel menu, JScrollPane sidebar, JLabel path, JPanel jobHeading, JScrollPane page) {
        this.menu=menu;
        this.sidebar=sidebar;
        this.path=path;
        this.jobHeading=jobHeading;
        this.page=page;
        sidebar.getViewport().setBackground(Style.NAVY);
        var bar = sidebar.getVerticalScrollBar();
        bar.setUnitIncrement(34);
        bar.setBlockIncrement(136);
        bar.setPreferredSize(new Dimension(15, 0));
        sidebar.setBackground(Style.NAVY);
        bar.setBackground(Style.NAVY);
        bar.putClientProperty("FlatLaf.style",
                "track: #102D38; hoverTrackColor: #193D48; thumbInsets: 2,2,2,2; thumbArc: 8; "
                + "thumb: #90B8C4; hoverThumbColor: #BDDDE5; pressedThumbColor: #FFFFFF");
        page.getVerticalScrollBar().setUnitIncrement(24);
        page.getHorizontalScrollBar().setUnitIncrement(24);
    }

    private void navigationButton(JButton button) {
        button.putClientProperty("JButton.buttonType",null); // kiểu borderless tự pha màu, bấm vào mục đang chọn bị lóe xanh
        button.setMargin(new Insets(0,11,0,4));
        button.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) {
                button.scrollRectToVisible(new Rectangle(button.getSize()));
            }
        });
        paintSelection(button,false);
    }

    private void paintSelection(JButton button, boolean on) {
        if(button==null)return;
        button.setForeground(on?Color.WHITE:new Color(0xDCE9ED));
        button.setBackground(on?Style.TEAL:Style.NAVY);
        button.putClientProperty("FlatLaf.style","arc: 12; borderWidth: 0; focusWidth: 1; selectedBackground: #1D4552; selectedForeground: #FFFFFF; "
                +(on ? "hoverBackground: #09695F; pressedBackground: #095951; focusedBackground: #087E73"
                     : "hoverBackground: #214653; pressedBackground: #2A5663; focusedBackground: #214653"));
    }

    void group(JButton title, JPanel children) {
        groups.put(title,children);
        children.setVisible(false);
        navigationButton(title);
        title.setSelectedIcon(new Mark("down"));
        title.setToolTipText("Mở hoặc thu gọn "+title.getText());
        title.addActionListener(e -> expand(expanded==title ? null : title));
    }

    void entry(JButton parent, JButton child, String key) {
        navigationButton(child);
        if(parent!=null) parents.put(child,parent);
        routes.put(key,child);
    }

    private void expand(JButton button) {
        if(expanded!=null){
            groups.get(expanded).setVisible(false);
            expanded.setSelected(false);
        }
        expanded=button;
        if(button!=null){
            var body=groups.get(button);
            button.setSelected(true);
            body.setVisible(true);
            SwingUtilities.invokeLater(()->{
                if(body.isShowing()){
                    int h=Math.min(body.getHeight()+button.getHeight(),sidebar.getViewport().getHeight());
                    menu.scrollRectToVisible(new Rectangle(0,button.getY(),1,h));
                }
            });
        }
        menu.revalidate();
        menu.repaint();
    }

    void select(JPanel form) {
        String key=Objects.toString(form.getClientProperty("route"),form.getClass().getSimpleName());
        paintSelection(active,false);
        active=routes.get(key);
        var group=parents.get(active);
        paintSelection(active,true);
        if (expanded != group) expand(group);
        path.setText((group!=null ? group.getText()+"   /   " : "")+(active==null ? "Thông báo" : active.getText()));
        jobHeading.setVisible(group!=null && group==parents.get(routes.get("JobForm")));
    }

    void showPage(JPanel form) {
        select(form);
        Style.polish(form);
        // Let GroupLayout shrink flexible tables before requiring page scroll bars.
        page.setViewportView(form);
        page.getViewport().setLayout(new javax.swing.ViewportLayout() {
            @Override public void layoutContainer(Container parent) {
                JViewport viewport=(JViewport)parent;
                Component view=viewport.getView();
                if(view==null)return;
                Dimension extent=viewport.getExtentSize(), min=view.getMinimumSize();
                Dimension size=new Dimension(Math.max(min.width,extent.width),Math.max(min.height,extent.height));
                viewport.setViewSize(size);
                Point pos=viewport.getViewPosition();
                viewport.setViewPosition(new Point(Math.min(pos.x,size.width-extent.width),Math.min(pos.y,size.height-extent.height)));
            }
        });
        page.getViewport().setViewPosition(new Point());
    }
}

