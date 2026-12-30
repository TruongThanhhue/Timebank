package vn.edu.timebank.desktop;

import java.awt.EventQueue;
import vn.edu.timebank.desktop.f01.LoginForm;

/** Lớp chạy của bản form Swing. Trong NetBeans bấm Run (F6) là chạy lớp này. */
public class DesktopApp {
    public static void main(String[] args) {
        Style.setup();
        EventQueue.invokeLater(() -> {
            var start = new StartForm();
            start.setVisible(true);
            Ui.quiet(() -> LocalServer.start(start::showStatus), url -> {
                Api.server = url;
                start.dispose();
                new LoginForm().setVisible(true);
            }, start::fail);
        });
    }
}
