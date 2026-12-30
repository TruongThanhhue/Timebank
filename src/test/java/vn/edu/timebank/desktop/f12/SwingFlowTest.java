package vn.edu.timebank.desktop.f12;

import com.sun.net.httpserver.HttpServer;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import javax.imageio.ImageIO;
import javax.swing.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import vn.edu.timebank.desktop.*;
import vn.edu.timebank.desktop.f01.LoginForm;
import static org.junit.jupiter.api.Assertions.*;

/** Run explicitly with -Dtimebank.desktop.test=true. Uses HTTP fixtures, never a user's database or GPS. */
@EnabledIfSystemProperty(named="timebank.desktop.test",matches="true")
class SwingFlowTest {
    private final AtomicReference<String> nearby = new AtomicReference<>(), posted=new AtomicReference<>(), search=new AtomicReference<>();
    private MainForm main;
    private JobEditForm edit;
    private LoginForm login;
    private JobDetailForm detail;
    private volatile boolean admin;
    private volatile String direct, edited;
    private volatile boolean adminUsedNegotiations;
    private String response(String path){
        return switch(path) {
            case "/auth/login" -> "{\"accessToken\":\"test\"}";
            case "/profile/me" -> "{\"memberId\":\"user\",\"displayName\":\"Minh Anh\",\"role\":\""+(admin?"ADMIN":"USER")+"\",\"skills\":[]}";
            case "/jobs/j" -> """
                {"id":"j","revision":1,"ownerId":"other","ownerName":"Bảo","skillName":"Java","pending":0,"state":"OPEN",
                "terms":{"title":"Hướng dẫn Java","description":"Học Swing","price":30,"workMode":"OFFLINE","maxApplicants":10,"requiredLevel":0,"deadline":"2027-01-17T12:00:00Z"}}
                """;
            case "/account" -> "{\"emailVerified\":true}";
            case "/me/wallet" -> "{\"balance\":180}";
            case "/me/summary" -> "{\"held\":30,\"earned\":210,\"hours\":12}";
            case "/members/user/reputation" -> "[{\"stars\":4.8,\"role\":\"WORKER\",\"ratings\":3}]";
            case "/profiles/user" -> "{\"displayName\":\"Minh Anh\",\"preferredMode\":\"EITHER\",\"skills\":[]}";
            case "/profiles/user/credentials" -> "{\"items\":[],\"hasNext\":false}";
            case "/members/user/work" -> """
                [{"title":"Hướng dẫn Java","skill":"Java","workMode":"ONLINE","price":30,"state":"COMPLETED","at":"2026-12-12T07:00:00Z"}]
                """;
            case "/members/user/ratings", "/members/user/ratings/given" -> "[]";
            case "/me/job-applications" -> """
                {"items":[{"jobTitle":"Luyện giao tiếp tiếng Anh","status":"SUBMITTED"},
                          {"jobTitle":"Thiết kế poster","status":"WITHDRAWN"},
                          {"jobTitle":"Học Java","status":"ACCEPTED","undoable":true}],"hasNext":false}
                """;
            case "/me/notifications/status" -> "{\"unread\":2}";
            case "/me/notifications" -> """
                [{"body":"Bạn có lời mời ứng tuyển công việc Thiết kế poster.","at":"2026-12-10T08:00:00Z"},
                {"body":"Lịch hẹn học tiếng Anh đã được xác nhận.","at":"2026-12-10T03:00:00Z"}]
                """;
            case "/matching/jobs" -> """
                [{"id":"a","title":"Hướng dẫn lập trình Java","skill":"Java","employerName":"Gia Bảo","score":98,"price":40},
                 {"id":"b","title":"Luyện giao tiếp tiếng Anh","skill":"Tiếng Anh","employerName":"Hà My","score":92,"price":35},
                 {"id":"c","title":"Thiết kế poster câu lạc bộ","skill":"Thiết kế","employerName":"Quốc Minh","score":87,"price":50}]
                """;
            case "/skills" -> "[{\"name\":\"Java\",\"code\":\"java\"},{\"name\":\"Tiếng Anh\",\"code\":\"english\"}]";
            case "/jobs/nearby" -> """
                [{"km":1.4,"job":{"id":"j","ownerName":"Bảo","skillName":"Java","terms":{"skillCode":"java","title":"Hỗ trợ Java","latitude":21.031,"longitude":105.837,"price":30}}}]
                """;
            case "/jobs" -> "{\"items\":[],\"hasNext\":false}";
            case "/me/job-quota" -> "{\"dailyLimit\":10,\"used\":2}";
            case "/admin/accounts/admins" -> """
                [{"memberId":"user","displayName":"Minh Anh","email":"minhanh@example.test","online":true,"emailVerified":true,"createdAt":"2026-11-21T08:30:00Z"},
                 {"memberId":"peer","displayName":"Bảo Ngọc","email":"ngoc@example.test","online":true,"emailVerified":true,"createdAt":"2026-10-08T02:10:00Z"}]
                """;
            case "/admin/accounts/admins/peer" -> """
                {"memberId":"peer","displayName":"Bảo Ngọc","email":"ngoc@example.test","bio":"Phụ trách duyệt chứng chỉ và hỗ trợ thành viên.","emailVerified":true,"createdAt":"2026-10-08T02:10:00Z"}
                """;
            case "/admin/accounts/admins/peer/messages" -> """
                [{"id":1,"senderId":"peer","text":"Chiều nay bạn trực cùng mình nhé?","sentAt":"2026-12-29T02:00:00Z"},
                 {"id":2,"senderId":"user","text":"Được nhé. Mình sẽ xem các chứng chỉ mới.","sentAt":"2026-12-29T02:01:00Z"}]
                """;
            case "/admin/accounts" -> """
                [{"memberId":"user","email":"minhanh@example.test","role":"ADMIN","accountStatus":"ACTIVE",
                "online":true,"createdAt":"2026-12-08T09:00:00Z"},
                {"memberId":"other","email":"bao@example.test","role":"USER","accountStatus":"ACTIVE",
                "online":false,"createdAt":"2026-12-01T10:00:00Z"}]
                """;
            case "/negotiations" -> "[]";
            default -> "{}";
        };
    }
    private static Stream<Component> tree(Component c){
        return c instanceof Container p?Stream.concat(Stream.of(c),Arrays.stream(p.getComponents()).flatMap(SwingFlowTest::tree)):Stream.of(c);
    }
    private static <T> T component(Component c,Class<T> type){
        return tree(c).filter(type::isInstance).map(type::cast).findFirst().orElseThrow();
    }
    private static JButton find(Component root,String name){
        return tree(root).filter(c->c instanceof JButton b && name.equals(b.getText())).map(JButton.class::cast).findFirst().orElseThrow(()->new AssertionError(name));
    }
    private static void capture(Window w,String name){
        try {
            w.validate();
            var view=((RootPaneContainer)w).getContentPane();
            var canvas=new BufferedImage(view.getWidth(),view.getHeight(),BufferedImage.TYPE_INT_RGB);
            var graphics=canvas.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            view.printAll(graphics);graphics.dispose();
            var dir=Files.createDirectories(Path.of("target","swing-previews"));
            ImageIO.write(canvas,"png",dir.resolve(name+".png").toFile());
        }catch(Exception e){throw new AssertionError(e);}
    }
    private static void close(Window w){
        if(w==null)return;
        for(var listener:w.getWindowListeners())w.removeWindowListener(listener);
        w.dispose();
    }
    private static void settle() throws Exception {
        Thread.sleep(450);
        SwingUtilities.invokeAndWait(()->{});
    }
    @Test void sidebarSearchAndPost() throws Exception {
        var previous=Api.server;
        var mock=HttpServer.create(new InetSocketAddress("127.0.0.1",0),12);
        mock.createContext("/api/v1/",request->{
            try(request){
                String path=request.getRequestURI().getPath().substring(7);
                if(path.equals("/jobs/nearby"))nearby.set(request.getRequestURI().getQuery());
                if(path.equals("/jobs") && request.getRequestMethod().equals("POST"))
                    posted.set(new String(request.getRequestBody().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8));
                if(path.equals("/jobs") && request.getRequestMethod().equals("GET"))search.set(request.getRequestURI().getQuery());
                if(admin && path.startsWith("/negotiations"))adminUsedNegotiations=true;
                if(path.equals("/admin/accounts/admins/peer/messages") && request.getRequestMethod().equals("POST"))
                    direct=new String(request.getRequestBody().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
                if(path.equals("/admin/accounts/admins/peer") && request.getRequestMethod().equals("PUT"))
                    edited=new String(request.getRequestBody().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);
                byte[] data=response(path).getBytes(java.nio.charset.StandardCharsets.UTF_8);
                request.sendResponseHeaders(200,data.length);request.getResponseBody().write(data);
            }
        });
        mock.start();
        try {
            Api.server="http://127.0.0.1:"+mock.getAddress().getPort();
            var api=new Api();api.login("user@example.test","fixture");
            SwingUtilities.invokeAndWait(()->{
                Style.setup();
                login=new LoginForm();capture(login,"login");
                main=new MainForm(api);
                main.setSize(1320,840);
                main.open(new HomeForm(api));
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                capture(main,"home");
                assertFalse(find(main,"Duyệt chứng chỉ").isVisible());
                assertTrue(find(main,"Trang chủ").isVisible());
                assertInstanceOf(Mark.class,find(main,"Trang chủ").getIcon());
                main.setSize(1260,600);
                find(main,"Hồ sơ cá nhân").doClick();
                main.validate();
                var menu=(JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class,find(main,"Công việc"));
                var bar=menu.getVerticalScrollBar();
                assertTrue(bar.isVisible());
                assertTrue(bar.getWidth()>=14);
                menu.dispatchEvent(new java.awt.event.MouseWheelEvent(menu,java.awt.event.MouseEvent.MOUSE_WHEEL,
                        System.currentTimeMillis(),0,5,5,0,false,java.awt.event.MouseWheelEvent.WHEEL_UNIT_SCROLL,3,1));
                assertTrue(bar.getValue()>0);
                find(main,"Công việc").doClick();
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                var panel = component(main,vn.edu.timebank.desktop.f09.MemberForm.class);
                var tabs = component(panel,JTabbedPane.class);
                assertEquals("Việc đã làm",tabs.getTitleAt(tabs.getSelectedIndex()));
                capture(main,"work");
                assertTrue(component(tabs.getSelectedComponent(),JScrollPane.class).getViewport().getHeight() >= 76);
                main.setSize(1260,667);
                capture(main,"work-667");
                assertFalse(Arrays.stream(main.getOwnedWindows()).anyMatch(Window::isShowing));
                main.open(new MyApplicationForm(api));
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                var table=component(main,JTable.class);
                assertFalse(find(main,"Xem tin").isEnabled());
                for (int i=0;i<3;i++){
                    table.setRowSelectionInterval(i,i);
                    assertTrue(find(main,"Xem tin").isEnabled());
                    assertEquals(i!=1, find(main,"Rút đơn").isEnabled());
                }
                main.setSize(1320,840);
                main.open(new HomeForm(api));
                assertFalse(find(main,"Trang quản trị").isVisible());
                var jobs=find(main,"Việc làm");
                var item=find(main,"Việc ở gần");
                assertFalse(item.getParent().isVisible());
                jobs.doClick();assertTrue(item.getParent().isVisible());
                jobs.doClick();assertFalse(item.getParent().isVisible());
                jobs.doClick();item.doClick();
                assertNotNull(find(main,"Đăng nhu cầu"));
                var panel=component(main,NearbyForm.class);
                var text=component(find(panel,"Vị trí của tôi").getParent(),JTextField.class);
                assertTrue(text.getText().isEmpty());
                text.setText("21.0285, 105.8342");text.postActionEvent();
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                assertTrue(nearby.get().contains("latitude=21.0285&longitude=105.8342&radius="));
                var panel=component(main,NearbyForm.class);
                var table=component(panel,JTable.class);
                assertEquals(1,table.getRowCount());
                if(Boolean.getBoolean("timebank.preview.maps"))capture(main,"nearby");
            });
            if(Boolean.getBoolean("timebank.preview.maps"))Thread.sleep(4500);
            SwingUtilities.invokeAndWait(()->{
                if(Boolean.getBoolean("timebank.preview.maps"))capture(main,"nearby");
                var panel=component(main,NearbyForm.class);
                var table=component(panel,JTable.class);
                var combos=tree(panel).filter(JComboBox.class::isInstance).map(JComboBox.class::cast).toList();
                combos.get(1).setSelectedIndex(3);assertEquals(0,table.getRowCount());
                find(main,"Xóa bộ lọc").doClick();assertEquals(1,table.getRowCount());
                find(main,"Tìm việc").doClick();
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                capture(main,"jobs");
                var sort=tree(component(main,JobForm.class)).filter(JComboBox.class::isInstance).map(JComboBox.class::cast).toList().get(3);
                sort.setSelectedIndex(1);find(main,"Tìm kiếm").doClick();
                edit=new JobEditForm(main,api,null);
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                assertTrue(search.get().contains("sort=deadline"));
                var combos=tree(edit).filter(JComboBox.class::isInstance).map(JComboBox.class::cast).toList();
                assertFalse(find(edit,"Vị trí của tôi").getParent().isVisible());
                var price=component(edit,JSpinner.class);
                price.setValue(181); assertFalse(find(edit,"Đăng nhu cầu").isEnabled());
                price.setValue(30); assertTrue(find(edit,"Đăng nhu cầu").isEnabled());
                combos.get(1).setSelectedIndex(1);
                var location=find(edit,"Vị trí của tôi").getParent();
                assertTrue(location.isVisible());
                component(edit,JTextField.class).setText("Hướng dẫn lập trình Java");
                component(edit,JTextArea.class).setText("Cần người hướng dẫn xây dựng giao diện Swing cơ bản.");
                var field=component(location,JTextField.class);
                field.setText("21.0285, 105.8342");field.postActionEvent();
                if(Boolean.getBoolean("timebank.preview.maps"))capture(edit,"post");
            });
            if(Boolean.getBoolean("timebank.preview.maps"))Thread.sleep(4500);
            SwingUtilities.invokeAndWait(()->{
                if(Boolean.getBoolean("timebank.preview.maps"))capture(edit,"post");
                find(edit,"Đăng nhu cầu").doClick();
            });
            settle();
            assertNotNull(posted.get());
            assertEquals(21.029,Api.parse(posted.get()).get("latitude").asDouble());
            assertEquals(105.834,Api.parse(posted.get()).get("longitude").asDouble());
            SwingUtilities.invokeAndWait(()->{
                find(main,"Cài đặt").doClick();find(main,"Hiển thị").doClick();capture(main,"settings");
                detail=new JobDetailForm(main,api,"j");
                assertFalse(find(detail,"Ứng tuyển").isEnabled());
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                assertTrue(find(detail,"Ứng tuyển").isEnabled());
                assertEquals("Học Swing",component(detail,JTextArea.class).getText());
                capture(detail,"job-detail");
                assertTrue(find(detail,"Thương lượng").isVisible());
                assertTrue(find(detail,"Tố cáo tin").isVisible());
                assertTrue(find(detail,"Ứng tuyển").isVisible());
                close(detail);
                find(main,"Việc làm").doClick();find(main,"Tin của tôi").doClick();
                assertFalse(find(main,"Ca dự kiến").isEnabled());
            });
            settle();
            admin=true;
            var adminApi=new Api();adminApi.login("admin@example.test","fixture");
            SwingUtilities.invokeAndWait(()->{
                close(main);
                main=new MainForm(adminApi);
                main.setSize(1200,740);
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                var menu = find(main,"Tin nhắn").getParent();
                assertEquals(java.util.List.of("Trang quản trị","Tài khoản","Duyệt chứng chỉ","Xử lý tố cáo","Giám sát gian lận",
                        "Quản lý quà tặng","Tin nhắn"), Arrays.stream(menu.getComponents())
                        .filter(Component::isVisible).map(c -> ((JButton)c).getText()).toList());
                assertTrue(find(main,"Tin nhắn").getParent().isVisible());
                assertFalse(find(main,"Trợ lý").isVisible());
                assertFalse(find(main,"0 TimeCoin").isVisible());
                assertEquals(2,component(main,JTable.class).getRowCount());
                var table = component(main,JTable.class);
                assertFalse(find(main,"Xóa").isEnabled());
                table.setRowSelectionInterval(1,1);
                assertTrue(find(main,"Xóa").isEnabled());
                capture(main,"admin-team");
                find(main,"Thêm quản trị viên").doClick();
                var inputs=tree(main).filter(c -> c instanceof JTextField).map(JTextField.class::cast).toList();
                assertEquals(2,inputs.size());
                inputs.get(0).setText("Hà An");
                inputs.get(1).setText("haan@example.test");
                capture(main,"admin-create");
                find(main,"Hủy").doClick();
                assertTrue(inputs.stream().allMatch(c -> c.getText().isEmpty()));
                find(main,"Xem chi tiết").doClick();
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                assertFalse(component(main,JTextArea.class).isEditable());
                assertTrue(component(main,JTextArea.class).getText().contains("chứng chỉ"));
                capture(main,"admin-view");
                find(main,"Đóng").doClick();
                find(main,"Chỉnh sửa").doClick();
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                var bio=component(main,JTextArea.class);
                assertTrue(bio.isEditable());
                bio.setText("Duyệt chứng chỉ");
                capture(main,"admin-edit");
                find(main,"Lưu thay đổi").doClick();
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                assertTrue(edited.contains("Duyệt chứng chỉ"));
                assertFalse(edited.contains("email"));
                find(main,"Tài khoản").doClick();
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                assertFalse(find(main,"Thêm quản trị viên").isVisible());
                capture(main,"admin-accounts");
                find(main,"Tin nhắn").doClick();
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                assertEquals(1,component(main,JTable.class).getRowCount());
                component(main,JTable.class).setRowSelectionInterval(0,0);
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                assertTrue(find(main,"Gửi").isEnabled());
                capture(main,"admin-messages");
                component(main,JTextField.class).setText("Tin nhắn riêng");
                find(main,"Gửi").doClick();
            });
            settle();
            SwingUtilities.invokeAndWait(()->{
                assertFalse(adminUsedNegotiations);
                assertTrue(direct.contains("Tin nhắn riêng"));
                assertTrue(find(main,"Gửi").isVisible());
                assertFalse(find(main,"Đề xuất giá, giờ").isVisible());
                main.open(new vn.edu.timebank.desktop.f01.SettingsForm(adminApi));
                assertEquals(3,component(main,JTabbedPane.class).getTabCount());
            });
        } finally {
            SwingUtilities.invokeAndWait(()->{close(detail);close(edit);close(main);close(login);});
            settle();Api.server=previous;mock.stop(0);
        }
    }
}
