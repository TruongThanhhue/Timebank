package vn.edu.timebank.bootstrap.config;

import java.sql.SQLException;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import vn.edu.timebank.shared.domain.DomainException;

/** Đổi lỗi nghiệp vụ thành JSON {"code","message"}. Không bao giờ trả stack trace hay chi tiết SQL. */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger LOG = LoggerFactory.getLogger(ApiExceptionHandler.class);

    @ExceptionHandler(DomainException.class)
    ResponseEntity<Map<String, String>> domain(DomainException e) {
        // Chữ ký sai, khóa hỏng hoặc dịch vụ quét tệp ngừng chạy: người vận hành phải thấy trong log.
        if (e.kind() == DomainException.Kind.UNAVAILABLE) LOG.error("Dịch vụ không sẵn sàng ({})", e.code(), e);
        HttpStatus status = switch (e.kind()) {
            case INVALID -> HttpStatus.BAD_REQUEST;
            case UNAUTHENTICATED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case CONFLICT -> HttpStatus.CONFLICT;
            case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
            case TOO_MANY_ATTEMPTS -> HttpStatus.TOO_MANY_REQUESTS;
        };
        // Ghi rõ JSON vì luồng SSE chỉ nhận text/event-stream, không ghi thì Spring đổi lỗi này thành 500.
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON).body(body(e.code(), e.getMessage()));
    }

    /** Lỗi do Spring bắt: thiếu tham số, sai phương thức, sai loại nội dung, tệp quá lớn. */
    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception e, Object body, HttpHeaders headers,
                                                             HttpStatusCode status, WebRequest request) {
        var reply = switch (e) {
            case MaxUploadSizeExceededException big -> body("FILE_TOO_LARGE", "Tệp vượt quá giới hạn 5 MB.");
            case HttpMessageNotReadableException bad -> body("INVALID_JSON", "Dữ liệu gửi lên không hợp lệ");
            case TypeMismatchException bad -> body("INVALID_PARAMETER", "Tham số không hợp lệ");
            default -> body(HttpStatus.valueOf(status.value()).name(), "Yêu cầu không hợp lệ.");
        };
        return super.handleExceptionInternal(e, reply, headers, status, request);
    }

    @ExceptionHandler(MultipartException.class)
    ResponseEntity<Map<String, String>> badUpload() {
        return ResponseEntity.badRequest().body(body("INVALID_UPLOAD", "Không thể đọc tệp tải lên."));
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, String>> database(DataAccessException e) {
        // 22021: chữ gửi lên có ký tự mà PostgreSQL không lưu được, ví dụ byte 0. Đó là lỗi của người gửi.
        if (e.getMostSpecificCause() instanceof SQLException sql && "22021".equals(sql.getSQLState())) {
            return ResponseEntity.badRequest().body(body("INVALID_TEXT", "Nội dung có ký tự không hợp lệ."));
        }
        LOG.error("Lỗi truy cập dữ liệu ({})", e.getClass().getSimpleName());
        return ResponseEntity.internalServerError().body(body("INTERNAL_ERROR", "Lỗi hệ thống, vui lòng thử lại sau"));
    }

    private static Map<String, String> body(String code, String message) {
        return Map.of("code", code, "message", message);
    }
}
