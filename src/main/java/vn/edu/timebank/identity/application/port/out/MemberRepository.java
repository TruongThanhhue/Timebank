package vn.edu.timebank.identity.application.port.out;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.identity.domain.Member;

public interface MemberRepository {

    Optional<Member> findById(UUID id);

    Optional<Member> findByEmail(String normalizedEmail);

    /** Đọc và khóa dòng (SELECT ... FOR UPDATE), để hai yêu cầu cùng lúc không gửi hai thư. */
    Optional<Member> lockByEmail(String normalizedEmail);

    Optional<Member> lockById(UUID id);

    /** Ném DomainException.conflict("EMAIL_TAKEN") nếu email đã tồn tại. */
    void insert(Member member);

    /** Chỉ thêm mới, không đổi vai trò tài khoản có sẵn. False nếu người tạo đã mất quyền. */
    boolean insertAdmin(UUID actorId, UUID id, String email, String passwordHash);

    void update(Member member);

    boolean emailVerified(UUID id);

    /** Chủ tài khoản đã tự hủy, khác với bị quản trị vô hiệu hóa. */
    boolean isClosed(UUID id);

    /** Đã chứng minh đọc được email: đánh dấu, mở lại tài khoản đã hủy, tặng coin một lần. */
    void confirmEmail(UUID id);

    /** Ném DomainException.conflict nếu còn nợ hoặc còn ký quỹ. */
    void close(UUID id);

    /** Email mới đang chờ xác nhận, hoặc null. */
    String newEmail(UUID id);

    void saveNewEmail(UUID id, String email);

    /** Chủ hộp thư mới đã bấm liên kết. Ném DomainException.conflict("EMAIL_TAKEN") nếu email vừa có người dùng. */
    void changeEmail(UUID id);

    void presence(UUID id, boolean online);

    /** closed: chủ tự hủy. online: trình duyệt còn báo về trong 2 phút qua. seenAt: null là chưa ghi nhận lần nào. */
    record Account(Member member, boolean closed, boolean online, Instant seenAt) {}

    /** Danh sách tài khoản mới nhất trước (created_at, id giảm dần), dùng cho trang quản trị. */
    List<Account> findPage(int limit, int offset);

    /** false nếu tài khoản không bị khóa hoặc admin không còn quyền. */
    boolean unlock(UUID admin, UUID id);
}
