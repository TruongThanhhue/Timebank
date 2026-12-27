package vn.edu.timebank.bootstrap.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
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

    private static long limit(String path) {
        if (path.startsWith("/api/v1/credentials")) return 6 * MB; // tệp chứng chỉ tối đa 5 MB
        if (path.endsWith("/file")) return 2 * MB;                 // tệp kết quả, EvidenceFile chặn tiếp ở 1 MB
        return 256 * KB;                                           // còn lại chỉ là JSON
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        boolean unknownLength = request.getHeader("Transfer-Encoding") != null; // gửi từng khúc, không khai báo độ dài
        if (unknownLength || request.getContentLengthLong() > limit(request.getRequestURI())) {
            response.setStatus(413);
            response.setContentType("application/json;charset=UTF-8");
            response.getWriter().write("{\"code\":\"BODY_TOO_LARGE\",\"message\":\"Dữ liệu gửi lên quá lớn.\"}");
            return;
        }
        chain.doFilter(request, response);
    }
}
