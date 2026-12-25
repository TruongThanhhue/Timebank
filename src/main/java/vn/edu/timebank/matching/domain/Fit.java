package vn.edu.timebank.matching.domain;

/**
 * Độ hợp của một cặp (tin, người làm), thang 100. Cùng một công thức cho cả hai chiều, chỉ khác "người kia" là ai.
 * SQL đã loại các cặp không nhận việc được, nên ở đây chỉ còn xếp hạng.
 */
public record Fit(int selfLevel, int verifiedLevel, boolean bothFree, int ratings, double stars,
                  boolean modeOk, boolean preferred) {

    /** Kỹ năng 50, giờ rảnh chung 20, uy tín người kia 20, đúng hình thức 5, đúng kỹ năng ưu tiên 5. */
    public int score() {
        return (int) Math.round(50 * skill() + (bothFree ? 20 : 0) + 20 * trust()
                + (modeOk ? 5 : 0) + (preferred ? 5 : 0));
    }

    /** Chứng thực cấp 1, 2, 3 được 0,6 0,8 1. Tự khai mỗi bậc 0,1 nên khai 5/5 (0,5) vẫn dưới chứng thực cấp 1. */
    private double skill() {
        return verifiedLevel > 0 ? 0.4 + 0.2 * verifiedLevel : 0.1 * selfLevel;
    }

    /** Trung bình sao, cộng thêm 3 phiếu ảo 3 sao: người mới đứng giữa, một phiếu 5 sao chưa đủ để vượt lên. */
    private double trust() {
        return (3 * 3 + ratings * stars) / (3 + ratings) / 5;
    }
}
