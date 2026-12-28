package vn.edu.timebank.bootstrap.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Đứng sau lớp đăng nhập. Tệp chứng chỉ, ảnh tố cáo, ảnh hồ sơ và CV nằm trọn trong bộ nhớ cho tới khi được mã hóa, không ghi bản rõ ra đĩa,
 * nên mỗi người chỉ được gửi 2 tệp cùng lúc và cả máy chủ nhận tối đa 20 tệp.
 */
@Component
public class UploadLimitFilter extends OncePerRequestFilter {
    private static final int PER_MEMBER = 2, TOTAL = 20;
    private final Map<String, Integer> running = new HashMap<>();

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return request.getUserPrincipal() == null || (!BodyLimitFilter.isCertificate(request)
                && !BodyLimitFilter.isReportUpload(request) && !BodyLimitFilter.isMedia(request));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String member = request.getUserPrincipal().getName();
        if (!enter(member)) {
            BodyLimitFilter.refuse(response, 429, "UPLOAD_BUSY", "Đang có quá nhiều tệp được tải lên. Hãy thử lại sau ít giây.");
            return;
        }
        try { chain.doFilter(request, response); }
        finally { leave(member); }
    }

    private synchronized boolean enter(String member) {
        int all = running.values().stream().mapToInt(Integer::intValue).sum();
        if (all >= TOTAL || running.getOrDefault(member, 0) >= PER_MEMBER) return false;
        running.merge(member, 1, Integer::sum);
        return true;
    }

    private synchronized void leave(String member) {
        running.computeIfPresent(member, (key, count) -> count == 1 ? null : count - 1);
    }
}
