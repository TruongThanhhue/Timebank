package vn.edu.timebank.shared.domain;

/**
 * Lỗi nghiệp vụ dùng chung. Domain chỉ nói "loại lỗi" (Kind); việc đổi sang mã HTTP
 * nằm ở ApiExceptionHandler để domain không phụ thuộc web.
 */
public class DomainException extends RuntimeException {

    public enum Kind { INVALID, UNAUTHENTICATED, FORBIDDEN, NOT_FOUND, CONFLICT, TOO_MANY_ATTEMPTS, UNAVAILABLE }

    private final Kind kind;
    private final String code;

    public DomainException(Kind kind, String code, String message) {
        super(message);
        this.kind = kind;
        this.code = code;
    }

    public Kind kind() { return kind; }

    /** Mã lỗi ổn định cho client (không đổi khi sửa câu chữ thông báo). */
    public String code() { return code; }

    public static DomainException invalid(String code, String message) {
        return new DomainException(Kind.INVALID, code, message);
    }
    public static DomainException unauthenticated(String code, String message) {
        return new DomainException(Kind.UNAUTHENTICATED, code, message);
    }
    public static DomainException forbidden(String code, String message) {
        return new DomainException(Kind.FORBIDDEN, code, message);
    }
    public static DomainException notFound(String code, String message) {
        return new DomainException(Kind.NOT_FOUND, code, message);
    }
    public static DomainException conflict(String code, String message) {
        return new DomainException(Kind.CONFLICT, code, message);
    }
    public static DomainException unavailable(String code, String message) {
        return new DomainException(Kind.UNAVAILABLE, code, message);
    }
    public static DomainException tooManyAttempts(String code, String message) {
        return new DomainException(Kind.TOO_MANY_ATTEMPTS, code, message);
    }
}
