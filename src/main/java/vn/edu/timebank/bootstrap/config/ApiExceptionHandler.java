package vn.edu.timebank.bootstrap.config;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import vn.edu.timebank.shared.domain.DomainException;

/** Đổi lỗi nghiệp vụ thành JSON {"code","message"}. Không bao giờ trả stack trace hay chi tiết SQL. */
@RestControllerAdvice
public class ApiExceptionHandler {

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
        return ResponseEntity.status(status).body(Map.of("code", e.code(), "message", e.getMessage()));
    }

    @ExceptionHandler(org.springframework.web.multipart.MaxUploadSizeExceededException.class)
    ResponseEntity<Map<String, String>> tooLarge() {
        return ResponseEntity.status(413)
                .body(Map.of("code", "FILE_TOO_LARGE", "message", "Tệp vượt quá giới hạn 5 MB."));
    }

    @ExceptionHandler(org.springframework.web.multipart.MultipartException.class)
    ResponseEntity<Map<String, String>> badUpload() {
        return ResponseEntity.badRequest()
                .body(Map.of("code", "INVALID_UPLOAD", "message", "Không thể đọc tệp tải lên."));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<Map<String, String>> malformed() {
        return ResponseEntity.badRequest()
                .body(Map.of("code", "INVALID_JSON", "message", "Dữ liệu gửi lên không hợp lệ"));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<Map<String, String>> badParameter() {
        return ResponseEntity.badRequest()
                .body(Map.of("code", "INVALID_PARAMETER", "message", "Tham số không hợp lệ"));
    }

    @ExceptionHandler(DataAccessException.class)
    ResponseEntity<Map<String, String>> database(DataAccessException e) {
        LOG.error("Lỗi truy cập dữ liệu ({})", e.getClass().getSimpleName());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("code", "INTERNAL_ERROR", "message", "Lỗi hệ thống, vui lòng thử lại sau"));
    }
}
