package vn.edu.timebank.bootstrap.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Đứng trước mọi lớp khác: xem độ dài mà request khai báo, quá hạn thì trả 413 khi chưa đọc byte nào.
 * Thiếu lớp này, người chưa đăng nhập cũng gửi được vài trăm MB và làm ứng dụng hết bộ nhớ.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BodyLimitFilter extends OncePerRequestFilter {
    private static final long KB = 1024, MB = 1024 * KB;

    /** Hai đường nhận tệp chứng chỉ. So bằng getServletPath() vì getRequestURI() chưa giải mã, gõ %64isputes là lọt. */
    static boolean isCertificate(HttpServletRequest request) {
        String path = request.getServletPath();
        return path.equals("/api/v1/credentials") || path.equals("/api/v1/credentials/preview");
    }

    static boolean isReportUpload(HttpServletRequest request) {
        String path = request.getServletPath();
        String type = request.getContentType();
        return "POST".equals(request.getMethod()) && type != null
                && MediaType.MULTIPART_FORM_DATA_VALUE.equalsIgnoreCase(type.split(";", 2)[0].trim())
                && (path.equals("/api/v1/disputes") || path.matches("/api/v1/disputes/[0-9a-fA-F-]{36}/supplement"));
    }

    /** Ảnh đại diện, ảnh bìa và CV. */
    static boolean isMedia(HttpServletRequest request) {
        return "PUT".equals(request.getMethod()) && request.getServletPath().startsWith("/api/v1/profile/me/media/");
    }

    private static long limit(HttpServletRequest request) {
        if (isReportUpload(request)) return 6 * MB; // ảnh tối đa 5 MB và phần mô tả
        if (isCertificate(request)) return 6 * MB; // tệp chứng chỉ tối đa 5 MB
        if (isMedia(request)) return 3 * MB;
        if (request.getServletPath().endsWith("/file")) return 2 * MB; // tệp kết quả, EvidenceFile chặn tiếp ở 1 MB
        return 256 * KB;                           // còn lại chỉ là JSON
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean unknownLength = request.getHeader("Transfer-Encoding") != null; // gửi từng khúc, không khai báo độ dài
        if (unknownLength || request.getContentLengthLong() > limit(request)) {
            refuse(response, 413, "BODY_TOO_LARGE", "Dữ liệu gửi lên quá lớn.");
            return;
        }
        chain.doFilter(request, response);
    }

    static void refuse(HttpServletResponse response, int status, String code, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json;charset=UTF-8");
        response.getWriter().write("{\"code\":\"%s\",\"message\":\"%s\"}".formatted(code, message));
    }
}
