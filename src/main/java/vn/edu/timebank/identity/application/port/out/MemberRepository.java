package vn.edu.timebank.identity.application.port.out;

import java.util.Optional;
import java.util.UUID;
import vn.edu.timebank.identity.domain.Member;

public interface MemberRepository {

    Optional<Member> findById(UUID id);

    Optional<Member> findByEmail(String normalizedEmail);

    /** Đọc và khóa dòng (SELECT ... FOR UPDATE) để đếm đăng nhập sai không bị mất khi chạy song song. */
    Optional<Member> lockByEmail(String normalizedEmail);

    Optional<Member> lockById(UUID id);

    /** Ném DomainException.conflict("EMAIL_TAKEN") nếu email đã tồn tại. */
    void insert(Member member);

    void update(Member member);

    /** Danh sách tài khoản mới nhất trước (created_at, id giảm dần), dùng cho trang quản trị (chỉ đọc). */
    java.util.List<Member> findPage(int limit, int offset);
}
