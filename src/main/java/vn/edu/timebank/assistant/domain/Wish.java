package vn.edu.timebank.assistant.domain;

import java.util.regex.*;

/** Câu tìm việc gồm hai phần: cấu hình (hình thức, khoảng giá) để LỌC, và mô tả (words) để XẾP HẠNG. */
public record Wish(String words, String mode, Integer min, Integer max) {
    /** Một con số là giá, trừ khi nó là năm ("từ 2020") hoặc sau nó là đơn vị khác: "dưới 15 triệu", "tầm 3 tiếng một ngày". */
    private static final String PRICE = "(?!(?:19|20)\\d\\d\\b(?! coin))(\\d+)\\b(?! (\\d+|(den|toi) \\d+|ky tu|phut|gio|h|tieng(?! (?:anh|nhat|han|trung))"
            + "|ngay|tuan|thang|nam|tuoi|viec|nguoi|trang|bai|cau|slide|buoi|tin|lan|don|muc|cap|mb|km|trieu|nghin|ngan|dong|phan tram)\\b)( coin)?";
    private static final Pattern RANGE = Pattern.compile("(tu |tam |khoang |gia )(\\d+) (coin )?(den |toi )?" + PRICE + "|(\\d+) (coin )?(den |toi )?(\\d+) coin");
    private static final Pattern MAX = Pattern.compile("(khong (?:qua|tren|hon)|(?<!khong )duoi|toi da|re hon|it hon) " + PRICE);
    private static final Pattern MIN = Pattern.compile("(khong duoi|tren|tu|it nhat|toi thieu|cao hon|hon) " + PRICE);
    private static final Pattern ABOUT = Pattern.compile("(tam|khoang|gia) " + PRICE);
    /** Phủ định thì đảo lại: "không cần gặp trực tiếp" là muốn làm online. */
    private static final String NOT = "\\b(khong (?:can|phai|muon|thich|the|tien|nhan|lam|tim) (?:(?:phai|muon|nhan|lam|di|den|viec) )*)?";
    private static final Pattern ONLINE = Pattern.compile(NOT + "(online|truc tuyen|tu xa|tai nha)\\b");
    private static final Pattern OFFLINE = Pattern.compile(NOT + "((gap )?(offline|truc tiep|tai cho|mat nhau)|gap mat)\\b");
    private static final Pattern JOB = Pattern.compile("\\b(tim|co|kiem|goi y|can|muon|nhan|them|xem) (\\w+ ){0,2}viec\\b|\\bviec (nao|gi|lam|online|offline|gap)\\b|^(cac |nhung |cong )*viec$");
    private static final Pattern HOW = Pattern.compile("\\b(la gi|lam gi|the nao|lam sao|o dau|khi nao|bao gio|bao lau|bao nhieu|cach|kieu gi|duoc khong|co bi|tai sao|vi sao|la sao|quy trinh|huong dan|bat dau tu dau)\\b");

    /** Câu nói rõ là muốn tìm việc. */
    public boolean wanted() { return JOB.matcher(words).find() && !asksHow(words); }
    /** Câu có nêu hình thức hoặc giá. */
    public boolean filtered() { return mode != null || min != null || max != null; }
    /** Cấu hình đã hiểu, viết lại để người hỏi kiểm tra: " trực tuyến, tối đa 40 coin" */
    public String filters() {
        var all = new java.util.ArrayList<String>();
        if (mode != null) all.add(mode.equals("ONLINE") ? "trực tuyến" : "gặp trực tiếp");
        if (min != null) all.add("từ " + min + " coin");
        if (max != null) all.add("tối đa " + max + " coin");
        return all.isEmpty() ? "" : " " + String.join(", ", all);
    }
    /** Câu hỏi về cách làm hoặc luật. */
    public static boolean asksHow(String q) { return HOW.matcher(q).find(); }

    /** q là câu đã sửa chính tả. "viec java online tam 30 40 coin" → words "viec java", ONLINE, 30 tới 40 */
    public static Wish parse(String q) {
        String on = mode(q, ONLINE, "ONLINE", "OFFLINE"), off = mode(q, OFFLINE, "OFFLINE", "ONLINE");
        String mode = on == null ? off : off == null || off.equals(on) ? on : null;     // "online hay offline đều được" là không lọc
        q = OFFLINE.matcher(ONLINE.matcher(q).replaceAll(" ")).replaceAll(" ");
        Integer min = null, max = null;
        Matcher m;
        if ((m = RANGE.matcher(q)).find()) { int first = m.group(2) != null ? 2 : 9; min = number(m, first); max = number(m, first + 3); }
        else if (MAX.matcher(q).find() || MIN.matcher(q).find()) {
            var high = MAX.matcher(q);
            if (high.find()) {
                max = number(high, 2) - (high.group(1).matches("duoi|re hon|it hon") ? 1 : 0);
                q = high.replaceFirst(" ");
            }
            var low = MIN.matcher(q);
            if (low.find()) {
                min = number(low, 2) + (low.group(1).matches("tren|cao hon|hon") ? 1 : 0);
                q = low.replaceFirst(" ");
            }
            m = null;
        }
        else if ((m = ABOUT.matcher(q)).find()) { min = (int)(number(m, 2) * 4L / 5); max = (int)(number(m, 2) * 6L / 5); } // xê dịch 20%
        else m = null;
        if (m != null) q = q.substring(0, m.start()) + q.substring(m.end());
        return new Wish(q.replace("tro len", " ").replace("tro xuong", " ").replaceAll(" +", " ").strip(), mode, min, max);
    }

    private static String mode(String q, Pattern sign, String yes, String no) {
        var m = sign.matcher(q);
        return !m.find() ? null : m.group(1) == null ? yes : no;
    }
    private static int number(Matcher m, int group) {
        return m.group(group).length() > 9 ? 1_000_000_000 : Integer.parseInt(m.group(group));
    }
}
