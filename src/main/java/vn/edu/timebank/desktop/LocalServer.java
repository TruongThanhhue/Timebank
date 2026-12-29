package vn.edu.timebank.desktop;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.KeyPairGenerator;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.springframework.boot.Banner;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.util.FileSystemUtils;
import vn.edu.timebank.TimeBankApplication;

/** Kết nối API web. Chỉ khởi động PostgreSQL nhúng khi người dùng chọn bản mẫu. */
public final class LocalServer {
    private static final Path HOME = Path.of(".runtime", "netbeans").toAbsolutePath();
    private static final Path DATA = HOME.resolve("data"), READY = HOME.resolve("da-cai-xong"), KEYS = HOME.resolve("keys.properties");

    private LocalServer() {}

    /** Reuse the local web installation when configured. Never seed or reset its database. */
    public static boolean usesWeb() {
        return !Boolean.getBoolean("timebank.demo") && !Boolean.getBoolean("timebank.reset");
    }
    private static String web() throws Exception {
        int port = Integer.parseInt(System.getProperty("timebank.webPort","8081"));
        if(port<1 || port>65535) throw new IOException("Cổng TimeBank không hợp lệ.");
        String url="http://127.0.0.1:"+port;
        var request=java.net.http.HttpRequest.newBuilder(java.net.URI.create(url+"/api/v1/skills"))
                .timeout(Duration.ofSeconds(6)).GET().build();
        try {
            var response=java.net.http.HttpClient.newHttpClient().send(request,java.net.http.HttpResponse.BodyHandlers.ofString());
            if(response.statusCode()==200 && Api.parse(response.body()).isArray())return url;
        } catch (IOException unavailable) { /* Offer the correct launcher below. */ }
        throw new IOException("Chưa kết nối được TimeBank tại "+url+". Hãy mở Run_TimeBank.cmd ở dự án web, rồi chạy lại Swing.");
    }

    /** Trả về địa chỉ máy chủ, ví dụ http://127.0.0.1:8080. */
    public static String start() throws Exception {
        if(usesWeb()) return web();
        Files.createDirectories(HOME);
        allowMe();
        var lock = FileChannel.open(HOME.resolve("lock"), StandardOpenOption.CREATE, StandardOpenOption.WRITE);
        if (lock.tryLock() == null) throw new IOException("TimeBank đang chạy rồi. Muốn thêm tài khoản thì bấm \"Mở thêm cửa sổ\" ở màn hình đăng nhập.");
        stopLeftover();
        // Lần trước cài dở, hoặc chọn "Chạy lại từ dữ liệu mẫu": xóa sạch rồi cài lại
        if (!Files.exists(READY) || Boolean.getBoolean("timebank.reset")) {
            Files.deleteIfExists(READY);
            FileSystemUtils.deleteRecursively(DATA);
            FileSystemUtils.deleteRecursively(HOME.resolve("heads"));
            Files.deleteIfExists(KEYS);
        }
        var db = EmbeddedPostgres.builder().setOverrideWorkingDirectory(HOME.toFile()).setDataDirectory(DATA)
                .setCleanDataDirectory(false).setRegisterShutdownHook(false).setPGStartupWait(Duration.ofMinutes(1))
                .setLocaleConfig("locale", "C").setServerConfig("timezone", "Asia/Ho_Chi_Minh").setServerConfig("fsync", "on")
                .setServerConfig("listen_addresses", "127.0.0.1").start();
        loadKeys();
        try (var c = db.getPostgresDatabase().getConnection()) { install(c); }

        int port = freePort(8080);
        String url = "http://127.0.0.1:" + port;
        System.setProperty("BUSINESS_DB_URL", "jdbc:postgresql://127.0.0.1:" + db.getPort() + "/postgres");
        System.setProperty("APP_BASE_URL", url);
        System.setProperty("MAIL_MODE", Files.exists(Path.of("config", "mail.properties")) ? "smtp" : "console");
        // Cửa sổ Output chỉ in cảnh báo và dòng [DEV MAIL] cho dễ tìm
        var server = new SpringApplicationBuilder(TimeBankApplication.class).headless(false).registerShutdownHook(false).bannerMode(Banner.Mode.OFF)
                .run("--server.port=" + port, "--logging.level.root=warn", "--logging.pattern.console=%d{HH:mm} %m%n%wEx");
        Runtime.getRuntime().addShutdownHook(new Thread(() -> { // tắt máy chủ trước, database sau
            server.close();
            try { db.close(); } catch (IOException e) { e.printStackTrace(); }
        }));
        return url;
    }

    /** Chạy các migration còn thiếu. Lần đầu tạo thêm tài khoản kết nối và dữ liệu mẫu. */
    private static void install(Connection c) throws Exception {
        c.setAutoCommit(false);
        boolean first = !Files.exists(READY);
        if (first) run(c, Path.of("ops/create_groups.sql"));
        int have = first ? 0 : version(c);
        List<Path> files;
        try (var list = Files.list(Path.of("src/main/resources/db/migration"))) {
            files = list.filter(f -> number(f) > have).sorted(Comparator.comparingInt(LocalServer::number)).toList();
        }
        for (Path file : files) run(c, file);
        if (!files.isEmpty()) run(c, Path.of("ops/grants.sql"));
        if (first) {
            execute(c, "CREATE ROLE tb_app_test LOGIN IN ROLE tb_backend; CREATE ROLE tb_signer_test LOGIN IN ROLE tb_signer");
            for (String demo : List.of("tests/demo-f08.sql", "src/test/resources/assistant/jobs.sql", "tests/demo-f10.sql", "tests/demo-f15.sql", "tests/demo-netbeans.sql"))
                run(c, Path.of(demo));
            Files.createFile(READY);
        }
    }

    private static int number(Path file) { return Integer.parseInt(file.getFileName().toString().split("__")[0].substring(1)); }

    private static int version(Connection c) throws SQLException {
        try (var s = c.createStatement(); var r = s.executeQuery("SELECT max(version) FROM tb.schema_version")) {
            r.next();
            return r.getInt(1);
        }
    }

    private static void run(Connection c, Path file) throws Exception {
        try { execute(c, Files.readString(file)); }
        catch (SQLException e) { throw new IOException("Lỗi khi chạy " + file.getFileName() + ": " + e.getMessage(), e); }
    }

    /** Mỗi tệp là một giao dịch, giống psql -1. */
    private static void execute(Connection c, String sql) throws SQLException {
        try (var s = c.createStatement()) { s.execute(sql); }
        c.commit();
    }

    /** Khóa JWT, khóa mã hóa chứng chỉ và khóa ký: tạo ngẫu nhiên một lần rồi dùng lại, mất khóa là không mở được chứng chỉ cũ. */
    private static void loadKeys() throws Exception {
        var keys = new Properties();
        if (Files.exists(KEYS)) {
            try (var in = Files.newBufferedReader(KEYS)) { keys.load(in); }
        } else {
            byte[] secret = new byte[32];
            new SecureRandom().nextBytes(secret);
            var pair = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
            var base64 = Base64.getEncoder();
            keys.setProperty("JWT_SECRET", UUID.randomUUID() + "" + UUID.randomUUID());
            keys.setProperty("CREDENTIAL_KEY_BASE64", base64.encodeToString(secret));
            keys.setProperty("PROOF_KEY_ID", "demo-v1");
            keys.setProperty("PROOF_PRIVATE_KEY", base64.encodeToString(pair.getPrivate().getEncoded()));
            keys.setProperty("PROOF_PUBLIC_KEYS", "demo-v1:" + base64.encodeToString(pair.getPublic().getEncoded()));
            try (var out = Files.newBufferedWriter(KEYS)) { keys.store(out, null); }
        }
        System.getProperties().putAll(keys);
        System.setProperty("BUSINESS_DB_USER", "tb_app_test");
        System.setProperty("BUSINESS_DB_PASSWORD", "local");
        System.setProperty("PROOF_DB_USER", "tb_signer_test");
        System.setProperty("PROOF_DB_PASSWORD", "local");
        System.setProperty("PROOF_CHECKPOINT_DIR", Files.createDirectories(HOME.resolve("heads")).toString());
        System.setProperty("TIMEBANK_CREDENTIAL_DEMO", "true"); // máy demo không có ClamAV để quét tệp
    }

    /** Mở NetBeans bằng quyền quản trị thì thư mục mới thuộc nhóm Administrators, còn PostgreSQL tự bỏ quyền đó nên không ghi được. Cấp quyền cho chính người dùng. */
    private static void allowMe() throws Exception {
        if (System.getProperty("os.name").startsWith("Windows"))
            new ProcessBuilder("icacls", HOME.toString(), "/grant", System.getenv("USERDOMAIN") + "\\" + System.getenv("USERNAME") + ":(OI)(CI)F", "/q").inheritIO().start().waitFor();
    }

    /** Bấm Stop trong NetBeans thì PostgreSQL có thể còn chạy. Tắt nó trước khi mở lại, không thì cổng dữ liệu bị giữ. */
    private static void stopLeftover() throws Exception {
        if (!Files.exists(DATA.resolve("postmaster.pid"))) return;
        try (var files = Files.walk(HOME, 3)) {
            var tool = files.filter(f -> f.getFileName().toString().matches("pg_ctl(\\.exe)?")).findFirst();
            if (tool.isPresent())
                new ProcessBuilder(tool.get().toString(), "stop", "-D", DATA.toString(), "-m", "fast", "-w").inheritIO().start().waitFor();
        }
    }

    private static int freePort(int wanted) throws IOException {
        try (var s = new ServerSocket(wanted, 1, InetAddress.getLoopbackAddress())) { return s.getLocalPort(); }
        catch (IOException busy) { return freePort(0); }
    }
}
