package vn.edu.timebank.desktop;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.function.Consumer;

/** Starts the installed TimeBank backend only when the local API port is closed. */
final class WebBackend {
    private WebBackend() {}

    record Launch(Process process, Path log) {}
    @FunctionalInterface interface Launcher {
        Launch start(int port) throws IOException;
    }
    private enum State { OFFLINE, STARTING, READY }

    static String connect(Consumer<String> status) throws IOException, InterruptedException {
        int port;
        try {
            port = Integer.parseInt(System.getProperty("timebank.webPort", "8081"));
        } catch (NumberFormatException e) {
            throw new IOException("Cổng TimeBank không hợp lệ.", e);
        }
        return connect(port, Duration.ofMinutes(2), WebBackend::startWindows, status);
    }

    // F6 and Run_Swing.cmd share this path. The server script holds a Windows mutex per port.
    static synchronized String connect(int port, Duration timeout, Launcher launcher, Consumer<String> status)
            throws IOException, InterruptedException {
        if (port < 1 || port > 65535) throw new IOException("Cổng TimeBank không hợp lệ.");
        String url = "http://127.0.0.1:" + port;
        var request = HttpRequest.newBuilder(URI.create(url + "/api/v1/skills"))
                .timeout(Duration.ofSeconds(6)).GET().build();
        try (var client = HttpClient.newBuilder().proxy(HttpClient.Builder.NO_PROXY)
                .connectTimeout(Duration.ofSeconds(4)).build()) {
            State state = probe(client, request);
            if (state == State.READY) return url;

            Launch launch = null;
            if (state == State.OFFLINE) {
                status.accept("Đang khởi động máy chủ TimeBank trên cổng " + port + "…");
                launch = launcher.start(port);
            }
            long started = System.nanoTime();
            long previous = -1;
            while (System.nanoTime() - started < timeout.toNanos()) {
                // A second launcher exits normally if the first one is already starting.
                if (launch != null && !launch.process().isAlive() && launch.process().exitValue() != 0) {
                    throw new IOException("Không khởi động được TimeBank. Kiểm tra dịch vụ PostgreSQL 17."
                            + "\nNhật ký máy chủ: " + launch.log());
                }
                long seconds = (System.nanoTime() - started) / 1_000_000_000L;
                if (seconds != previous && (seconds > 0 || launch == null)) {
                    status.accept("Đang chờ máy chủ TimeBank sẵn sàng… " + seconds + " giây");
                    previous = seconds;
                }
                Thread.sleep(500);
                if (probe(client, request) == State.READY) return url;
            }
            throw new IOException("Máy chủ " + url + " chưa sẵn sàng. Hãy kiểm tra PostgreSQL 17."
                    + (launch == null ? "" : "\nNhật ký máy chủ: " + launch.log()));
        }
    }

    private static State probe(HttpClient client, HttpRequest request) throws IOException, InterruptedException {
        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (ConnectException refused) {
            return State.OFFLINE;
        } catch (HttpTimeoutException busy) {
            return State.STARTING;
        } catch (IOException e) {
            throw new IOException("Không đọc được phản hồi từ " + request.uri()
                    + ". Hãy kiểm tra ứng dụng đang dùng cổng " + request.uri().getPort() + ".", e);
        }
        if (response.statusCode() == 200) {
            var skills = Api.parse(response.body());
            if (skills != null && skills.isArray() && (skills.isEmpty()
                    || skills.path(0).has("code") && skills.path(0).has("name"))) return State.READY;
        }
        if (response.statusCode() == 503) return State.STARTING;
        throw new IOException("Cổng " + request.uri().getPort() + " đang được sử dụng. Không nhận được danh mục "
                + "TimeBank (HTTP " + response.statusCode() + ").\nHãy kiểm tra " + request.uri());
    }

    private static Launch startWindows(int port) throws IOException {
        if (!System.getProperty("os.name", "").startsWith("Windows")) {
            throw new IOException("Tự khởi động TimeBank cần Windows. Hãy khởi động máy chủ trên cổng " + port + ".");
        }
        String folder = System.getProperty("timebank.webDir",
                System.getenv().getOrDefault("TIMEBANK_WEB_DIR", "E:/Timebank/TimeBank"));
        Path root = Path.of(folder).toAbsolutePath().normalize();
        Path script = root.resolve("tools/postgres.ps1");
        if (!Files.isRegularFile(script) || !Files.isRegularFile(root.resolve("tools/project-env.ps1"))
                || !Files.isRegularFile(root.resolve("pom.xml"))) {
            throw new IOException("Chưa tìm thấy dự án máy chủ tại " + root
                    + ".\nĐặt timebank.webDir trỏ tới thư mục chứa tools\\postgres.ps1.");
        }
        Path powershell = Path.of(System.getenv("SystemRoot"), "System32", "WindowsPowerShell", "v1.0", "powershell.exe");
        Path log = Files.createDirectories(root.resolve(".runtime")).resolve("swing-backend-" + port + ".log");
        // No command shell, no -Install and no credentials in arguments. Keep all I/O separate from Maven.
        var builder = new ProcessBuilder(powershell.toString(), "-NoProfile", "-NonInteractive", "-WindowStyle",
                "Hidden", "-File", script.toString(), "-Port", Integer.toString(port))
                .directory(root.toFile()).redirectErrorStream(true)
                .redirectOutput(ProcessBuilder.Redirect.appendTo(log.toFile()));
        var process = builder.start();
        process.getOutputStream().close();
        System.out.println("TimeBank | " + log);
        return new Launch(process, log);
    }
}
