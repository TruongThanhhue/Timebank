package vn.edu.timebank.verification.adapter.out.files;

import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import vn.edu.timebank.shared.domain.DomainException;

/** Gửi INSTREAM tới clamd trên cùng máy. Không chuyển chứng chỉ ra dịch vụ bên ngoài. */
@Component
public final class LocalFileScanner {
    private final int port;
    private final boolean demo;

    public LocalFileScanner(@Value("${timebank.credentials.scan-port}") int port,
                            @Value("${timebank.credentials.demo}") boolean demo,
                            @Value("${server.address}") String bind) {
        if (demo && !"127.0.0.1".equals(bind)) {
            throw new IllegalStateException("Chế độ thử chỉ được dùng trên 127.0.0.1.");
        }
        this.port = port;
        this.demo = demo;
    }

    public void check(byte[] bytes) {
        if (demo) return;
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress("127.0.0.1", port), 2000);
            socket.setSoTimeout(15000);
            var output = new DataOutputStream(socket.getOutputStream());
            output.writeBytes("zINSTREAM\0");
            for (int i = 0; i < bytes.length; i += 16384) {
                int length = Math.min(16384, bytes.length - i);
                output.writeInt(length);
                output.write(bytes, i, length);
            }
            output.writeInt(0);
            output.flush();
            var input = socket.getInputStream();
            var response = new StringBuilder();
            for (int n = 0; n < 512; n++) {
                int next = input.read();
                if (next < 0) break;
                if (next == 0) {
                    if ("stream: OK".contentEquals(response)) return;
                    if (response.toString().endsWith(" FOUND")) {
                        throw DomainException.invalid("FILE_REJECTED", "Tệp không vượt qua kiểm tra an toàn.");
                    }
                    break;
                }
                response.append((char) next);
            }
        } catch (IOException ignored) {
            // Không đưa chi tiết dịch vụ hoặc tên tệp vào báo lỗi.
        }
        throw DomainException.unavailable("SCAN_UNAVAILABLE", "Dịch vụ quét tệp chưa sẵn sàng. Hãy thử lại sau.");
    }
}
