package vn.edu.timebank.job.domain;

import java.time.Instant;
import java.util.UUID;
import vn.edu.timebank.shared.domain.DomainException;
import vn.edu.timebank.shared.domain.SkillCode;
import vn.edu.timebank.shared.domain.WorkMode;

import static vn.edu.timebank.shared.domain.DomainException.*;

/** V2 allows a single contract. Capacity is the number of pending applications, not hires. */
public record Job(UUID id, UUID ownerId, String ownerName, Terms terms, String skillName,
                  State state, int pending, long total, int revision, String myStatus, UUID myRoom) {
    public enum State { OPEN, FULL, EXPIRED, CLOSED, FILLED }

    /** Nơi làm việc trên bản đồ, database giữ 3 số lẻ (khoảng 110 m) nên không lộ đúng số nhà. */
    public record Place(double latitude, double longitude) {
        public Place {
            if (!(Math.abs(latitude) <= 90 && Math.abs(longitude) <= 180)) // NaN cũng bị từ chối
                throw invalid("INVALID_PLACE","Vị trí không hợp lệ.");
        }
    }
    /** place chỉ có ở việc trực tiếp, và có thể trống. */
    public record Terms(String title, String description, String skillCode, WorkMode workMode,
                        int requiredLevel, long price, int maxApplicants, Instant deadline, Place place) {
        public Terms {
            title = text(title,160,"Tiêu đề");
            description = text(description,3000,"Mô tả");
            skillCode = skill(skillCode);
            if (workMode == null || workMode == WorkMode.EITHER)
                throw invalid("INVALID_MODE","Chọn trực tuyến hoặc trực tiếp.");
            if (requiredLevel < 0 || requiredLevel > 3)
                throw invalid("INVALID_LEVEL","Cấp chứng thực phải từ 0 đến 3.");
            if (price < 1 || price > 1_000_000_000L)
                throw invalid("INVALID_PRICE","Thù lao phải từ 1 đến 1.000.000.000 TimeCoin.");
            if (maxApplicants < 1 || maxApplicants > 50)
                throw invalid("INVALID_SLOTS","Chọn từ 1 đến 50 suất chờ xét.");
            if (deadline == null || deadline.isAfter(Instant.parse("9999-12-31T23:59:59Z")))
                throw invalid("INVALID_DEADLINE","Hạn ứng tuyển không hợp lệ.");
        }
        public void requireFuture(Instant now) {
            if (!deadline.isAfter(now)) throw invalid("PAST_DEADLINE","Hạn ứng tuyển phải ở tương lai.");
        }
    }

    public static String text(String value, int max, String field) {
        String s = value == null ? "" : value.strip();
        if (s.isEmpty() || s.indexOf(0) >= 0 || s.codePointCount(0,s.length()) > max)
            throw invalid("INVALID_TEXT",field+" cần từ 1 đến "+max+" ký tự.");
        return s;
    }
    public static String skill(String value) {
        try { return SkillCode.fromInput(value).value(); }
        catch (IllegalArgumentException ex) { throw invalid("INVALID_SKILL","Mã kỹ năng không hợp lệ."); }
    }
    public void requireOwner(UUID actor) {
        if (!ownerId.equals(actor)) throw forbidden("NOT_JOB_OWNER","Chỉ chủ tin được thực hiện thao tác này.");
    }
    public void requireReviewable() {
        if (state == State.CLOSED || state == State.FILLED)
            throw conflict("JOB_CLOSED","Tin đã đóng hoặc đã chọn người.");
    }
    public void requireRevision(int expected) {
        if (revision != expected) throw changed();
    }
    public static DomainException changed() {
        return conflict("JOB_CHANGED","Tin đã thay đổi hoặc hết hạn. Hãy làm mới.");
    }
    public void requireEditable(UUID actor, int expected) {
        requireOwner(actor);
        requireRevision(expected);
        if (state != State.OPEN || total != 0)
            throw conflict("JOB_LOCKED","Chỉ sửa được tin đang mở và chưa từng nhận đơn.");
    }
    public void requireApplicant(UUID actor, int expected) {
        if (ownerId.equals(actor)) throw invalid("OWN_JOB","Không thể ứng tuyển tin của bạn.");
        requireRevision(expected);
        if (myStatus != null) throw duplicate();
        if (state == State.FULL) throw full();
        if (state != State.OPEN) throw changed();
    }
    public static DomainException duplicate() {
        return conflict("ALREADY_APPLIED","Mỗi người chỉ được nộp một lần cho mỗi tin, kể cả khi đã rút.");
    }
    public static DomainException full() { return conflict("JOB_FULL","Tin đã hết suất chờ xét."); }
}
