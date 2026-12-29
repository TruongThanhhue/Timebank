package vn.edu.timebank.desktop;

import com.formdev.flatlaf.FlatLightLaf;
import java.awt.EventQueue;
import java.util.Map;
import vn.edu.timebank.desktop.f01.LoginForm;

/** Lớp chạy của bản form Swing. Trong NetBeans bấm Run (F6) là chạy lớp này. */
public class DesktopApp {
    public static void main(String[] args) {
        FlatLightLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#0f766e"));
        FlatLightLaf.setup();
        EventQueue.invokeLater(() -> {
            var start = new StartForm();
            start.setVisible(true);
            Ui.quiet(LocalServer::start, url -> {
                Api.server = url;
                start.dispose();
                new LoginForm().setVisible(true);
            }, start::fail);
        });
    }
}
