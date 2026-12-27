package vn.edu.timebank.dispute.domain;

import java.util.UUID;
import java.util.stream.Stream;
import static vn.edu.timebank.shared.domain.DomainException.invalid;

/** Chính sách đầu vào. Trạng thái chuyển tiếp phải kiểm tra khi đã khóa đơn trong PostgreSQL. */
public final class ReportPolicy {
    private ReportPolicy() {}
    public static void subject(UUID member,UUID target,UUID booking,UUID contract,UUID job) {
        if (Stream.of(target,booking,contract,job).filter(java.util.Objects::nonNull).count()!=1)
            throw invalid("SUBJECT","Chọn đúng một đối tượng.");
        if (member.equals(target)) throw invalid("SELF_REPORT","Bạn không thể tự tố cáo.");
    }
    public static String note(String text) {
        String value=text==null?"":text.strip();
        int size=value.codePointCount(0,value.length());
        if(size<10 || size>1000 || value.indexOf(0)>=0)
            throw invalid("NOTE_LENGTH","Nội dung cần từ 10 đến 1.000 ký tự.");
        return value;
    }
    public static int offset(int page) {
        if(page<0 || page>100000) throw invalid("PAGE","Trang không hợp lệ.");
        return page*20;
    }
}
