package vn.edu.timebank.assistant.domain;

import java.time.*;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.regex.*;
import static vn.edu.timebank.shared.domain.DomainException.invalid;

/**
 * Phần thời gian trong câu đã qua Speller.fold: "toi mai tu 7 h den 9 h" → ngày mai, 19:00–21:00.
 * start, end là số phút trong ngày. rest là câu còn lại. vague: có nói tới thời gian nhưng chưa đủ rõ để lọc ("cuối tuần").
 */
public record When(LocalDate day, Integer start, Integer end, String rest, boolean vague) {
    /** "toi" là buổi tối, trừ khi đi trước động từ thì là "tôi" gõ thiếu dấu. */
    private static final String PART = "(sang|trua|chieu|toi(?! (?:ranh|dang|muon|can|co|la|thich|biet|hoc))|dem)";
    private static final String CLOCK = "(\\d{1,2})( h| gio)?(?: (\\d{2})(?! coin))?(?: " + PART + ")?";
    private static final Pattern RANGE = Pattern.compile("\\b(?:(?<!cho )" + PART + "(?: nay| mai)? )?(?:tu )?" + CLOCK + " (?:den|toi) " + CLOCK + "(?! coin)\\b");
    private static final Pattern BOUND = Pattern.compile("\\b(sau|tu|truoc) (\\d{1,2})( h| gio)(?: (\\d{2}))?(?: " + PART + ")?(?: tro di)?\\b");
    private static final Pattern DATE = Pattern.compile("\\b(?:ngay )?(\\d{1,2}) thang (\\d{1,2})(?: nam (\\d{4}))?\\b");
    private static final Pattern WEEKDAY = Pattern.compile("\\b(?:thu ([2-7]|hai|ba|tu|nam|sau|bay)|t ([2-7])|(chu nhat|cn))\\b(?! (?:buoi|lan|nguoi|viec|tin))( tuan (?:sau|toi))?");
    private static final Pattern TODAY = Pattern.compile("\\b(hom nay|(?:sang|trua|chieu|toi|dem) nay)\\b");
    private static final Pattern TOMORROW = Pattern.compile("(?<!\\b(?:khuyen|thuong|tim|chi) )\\b(ngay )?mai\\b");
    private static final Pattern VAGUE = Pattern.compile("\\b((cuoi|dau|giua) tuan|(tuan|thang) (nay|sau|toi)|(luc|khoang|tam) \\d{1,2} (h|gio))\\b");
    private static final List<String> WEEK = List.of("hai", "ba", "tu", "nam", "sau", "bay");
    private static final Map<String, int[]> PARTS = Map.of("sang", new int[]{360, 720}, "trua", new int[]{660, 840}, "chieu", new int[]{720, 1080},
            "toi", new int[]{1080, 1440}, "dem", new int[]{1080, 1440});
    /** "tối thứ 7", "sáng 30/12": buổi đứng ngay trước một ngày. */
    private static final String BEFORE_DAY = " (?=ngay \\d|\\d{1,2} thang|thu (?:[2-7]|hai|ba|tu|nam|sau|bay)\\b|chu nhat)";

    public static When read(String q, LocalDate today) {
        LocalDate day = null;
        Integer start = null, end = null;
        String all = q;                                         // cắt giờ rồi vẫn cần đọc "sáng mai" ở câu đầy đủ

        var m = RANGE.matcher(q);
        boolean range = false;
        while (!range && m.find())                              // "30 đến 60" là giá, "2-3h" và "24h đến 48h" là thời lượng, "19-21h" mới là giờ
            range = Integer.parseInt(m.group(2)) <= 24 && Integer.parseInt(m.group(6)) <= 24 && (m.group(3) != null || m.group(9) != null || m.group(7) != null && Integer.parseInt(m.group(6)) > 5);
        if (range) {
            String first = or(m.group(5), m.group(1)), last = or(m.group(9), m.group(1));
            end = clock(m.group(6), m.group(8), last);
            start = clock(m.group(2), m.group(4), first);
            if (first == null && last != null && start < 720 && start + 720 < end) start += 720;     // "7h đến 9h tối"
            if (last == null && end <= start && end < 720) end += 720;                              // "8h sáng đến 5h"
            if (start >= end || end > 1440) throw invalid("HOURS", "Chọn giờ bắt đầu và kết thúc trong cùng ngày.");
            q = cut(q, m);
        } else if ((m = BOUND.matcher(q)).find() && isClock(Integer.parseInt(m.group(2)), m.group(3), m.group(5))) {
            int at = clock(m.group(2), m.group(4), m.group(5));
            start = m.group(1).equals("truoc") ? 0 : at;
            end = m.group(1).equals("truoc") ? at : 1440;
            q = cut(q, m);
        } else for (var part : PARTS.entrySet())
            if (Pattern.compile("\\b(buoi P\\b|P (mai|nay)\\b|P".replace("P", part.getKey()) + BEFORE_DAY + ")").matcher(all).find()) {
                start = part.getValue()[0];
                end = part.getValue()[1];
                q = q.replaceFirst("\\b" + part.getKey() + BEFORE_DAY, "");
            }

        if ((m = DATE.matcher(q)).find()) {
            day = date(m, today);
            q = cut(q, m);
        } else if ((m = WEEKDAY.matcher(q)).find()) {
            int n = m.group(3) != null ? 7 : m.group(2) != null ? Integer.parseInt(m.group(2)) - 1
                    : m.group(1).matches("\\d") ? Integer.parseInt(m.group(1)) - 1 : WEEK.indexOf(m.group(1)) + 1;
            day = m.group(4) == null ? today.with(TemporalAdjusters.nextOrSame(DayOfWeek.of(n)))
                    : today.with(TemporalAdjusters.next(DayOfWeek.MONDAY)).plusDays(n - 1);
            q = cut(q, m);
        } else if (TODAY.matcher(all).find()) day = today;
        else if (all.contains("ngay kia")) day = today.plusDays(2);
        else if (TOMORROW.matcher(all).find()) day = today.plusDays(1);

        if (day != null) q = TOMORROW.matcher(q).replaceAll(" ").replace("ngay kia", " ");
        q = q.replaceAll("\\b(hom nay|buoi (?:sang|trua|chieu|toi|dem)|(?:sang|trua|chieu|toi|dem) (?:mai|nay))\\b", " ").replaceAll(" +", " ").strip();
        return new When(day, start, end, q, VAGUE.matcher(q).find());
    }

    private static String or(String a, String b) { return a != null ? a : b; }
    private static String cut(String q, Matcher m) { return q.substring(0, m.start()) + " " + q.substring(m.end()); }

    /** "sau 18h", "sau 7h tối" là mốc giờ. "sau 2 giờ", "sau 48 giờ" là thời gian chờ. */
    private static boolean isClock(int hour, String unit, String part) {
        return hour < 24 && (part != null || hour > 12 || hour > 4 && unit.equals(" h"));
    }

    /** "7", "30", "toi" → 19:30 */
    private static int clock(String hour, String minute, String part) {
        int h = Integer.parseInt(hour), m = minute == null ? 0 : Integer.parseInt(minute);
        if (m > 59) throw invalid("HOURS", "Số phút phải từ 00 đến 59.");
        if (h < 12 && part != null && (part.equals("chieu") || part.equals("toi") || part.equals("trua") && h < 6 || part.equals("dem") && h > 5)) h += 12;
        return h * 60 + m;
    }

    /** Không ghi năm thì lấy lần tới gần nhất. */
    private static LocalDate date(Matcher m, LocalDate today) {
        try {
            var day = LocalDate.of(m.group(3) == null ? today.getYear() : Integer.parseInt(m.group(3)), Integer.parseInt(m.group(2)), Integer.parseInt(m.group(1)));
            return m.group(3) == null && day.isBefore(today) ? day.plusYears(1) : day;
        } catch (DateTimeException e) { throw invalid("DATE", "Ngày không có trong lịch."); }
    }
}
