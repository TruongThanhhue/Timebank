package vn.edu.timebank.assistant.domain;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Bài toán 2: hiểu câu gõ sai, dính chữ, viết tắt, teencode, Telex chưa bật bộ gõ. Kết quả là các từ chuẩn không dấu.
 * Cách làm: thử mọi cách cắt một cụm chữ thành các đoạn, chọn cách RẺ NHẤT. Từ đã biết thì rẻ, từ phải đoán thì đắt.
 */
public final class Speller {
    private static final Pattern SYLLABLE = Pattern.compile("(b|ch?|d|gh?|gi|h|kh?|l|m|ngh?|nh?|ph?|qu|r|s|th?|tr|v|x)?"
            + "[aeiouy]{1,3}(ch?|m|ng?|nh|p|t)?");              // phụ âm đầu + nguyên âm + phụ âm cuối
    private record Word(String text, int cost) {}

    private final Map<String, String> slang;                    // "hok" → "khong". Giá trị rỗng là từ đệm
    private final Map<String, Integer> words = new HashMap<>(); // từ đã biết và số lần gặp
    private final Map<Integer, Map<String, Integer>> letters = new HashMap<>(); // độ dài → từ → các chữ cái có trong từ, mỗi chữ một bit
    private final Set<String> pairs = new HashSet<>();          // hai từ đi liền nhau trong dữ liệu: "ky nang", "xong thi"
    private final Set<String> keys = new HashSet<>();           // từ khóa một từ ("phi") và hai từ liền nhau trong từ khóa ("sao ke")

    /** Từ vựng học từ database. texts: các câu hướng dẫn và tiêu đề tin đang mở. keywords: từ khóa ngăn bằng dấu phẩy của hướng dẫn và kỹ năng. */
    public Speller(Map<String, String> slang, Collection<String> texts, Collection<String> keywords) {
        this.slang = slang;
        for (String text : texts) learn(text, pairs);
        for (String text : slang.values()) learn(text, pairs);
        for (String list : keywords)
            for (String phrase : list.split(",")) {
                learn(phrase, keys);
                keys.add(fold(phrase));
            }
        pairs.addAll(keys);
    }

    private void learn(String text, Set<String> pairs) {
        String before = "";
        for (String w : fold(text).split(" ")) {
            words.merge(w, 1, Integer::sum);
            letters.computeIfAbsent(w.length(), n -> new HashMap<>()).put(w, letters(w));
            if (!before.isEmpty()) pairs.add(before + " " + w);
            before = w;
        }
    }

    /** "timvieclm logo onl" → "tim viec lam logo online" */
    public String fix(String text) {
        String out = "";
        for (String token : fold(text).split(" ")) out = split(out, token);
        return out;
    }

    /** Từ và cặp từ để đem đi tìm, kèm độ nặng. Tiếng Việt nhiều từ ghép nên cặp từ nặng 1, âm tiết đứng lẻ chỉ nặng 0,2
        trừ khi nó là từ khóa ("phí"). Từ đệm ("ạ", "nha", "sao") thì bỏ, trừ khi thuộc một từ khóa: "sao" trong "sao kê". */
    public Map<String, Double> units(String fixed) {
        String[] w = (" " + fixed + " ").split(" ", -1);
        var units = new LinkedHashMap<String, Double>();
        for (int i = 1; i < w.length - 1; i++) {
            boolean compound = !filler(w[i - 1]) && keys.contains(w[i - 1] + " " + w[i])
                    || !filler(w[i + 1]) && keys.contains(w[i] + " " + w[i + 1]);
            if (filler(w[i]) && !compound) w[i] = "";
            else units.put(w[i], !keys.contains(w[i]) && (SYLLABLE.matcher(w[i]).matches() || w[i].matches("\\d+")) ? 0.2 : 1);
            if (!w[i].isEmpty() && !w[i - 1].isEmpty()) units.put(w[i - 1] + " " + w[i], 1.0);
        }
        return units;
    }

    /** Câu này có được gửi cho AI không. Không gửi khi có số từ 4 chữ số, đường dẫn, mã lẫn chữ và số, từ viết hoa lạ (tên riêng) hoặc từ
        không đọc được. Chữ đầu câu và từ có trong hướng dẫn, kỹ năng, tin công khai như "Java", "Mình" thì được. Không cắt từ lạ rồi gửi
        phần còn lại, vì câu cụt làm AI đoán sai: "tổng thống Mỹ là ai" thành "tổng thống là ai" thì ra hướng dẫn tranh chấp. */
    public boolean sendable(String text) {
        boolean start = true;
        for (String w : text.strip().split("\\s+")) {
            boolean name = !w.isEmpty() && Character.isUpperCase(w.charAt(0)) && !start && !words.containsKey(fold(w));
            boolean code = w.matches(".*(\\d{4}|[/\\\\@]).*|(?=.*\\d)(?=.*\\p{L}).{8,}");
            if (name || code || !Stream.of(fold(w).split(" ")).allMatch(this::readable)) return false;
            start = w.matches(".*[.!?]");
        }
        return true;
    }
    private boolean readable(String w) { return words.containsKey(w) || slang.containsKey(w) || SYLLABLE.matcher(w).matches() || w.matches("[a-z]?|\\d+"); }

    public String publicTerms(String fixed) {
        return String.join(" ", units(fixed).keySet().stream().filter(k -> keys.contains(k) && k.matches("[a-z ]{2,40}")).limit(12).toList());
    }

    private boolean filler(String w) { return w.isEmpty() || "".equals(slang.get(w)); }

    /** "hỗ trợ 24/7" là suốt ngày đêm. "ngày 24/7", "tối 24/7" và "24/7/2027" là ngày 24 tháng 7. */
    private static final String ALWAYS = "(?<!(?<!c[ảa] )ng[àa]y |h[ôo]m |v[àa]o |sáng |chiều |tối )(?<![\\d/])24/7(?![\\d/])";

    /** Chữ thường, không dấu, chỉ còn chữ và số. "50c" → "50 coin", "30/12" → "ngay 30 thang 12".
        Trước khi bỏ dấu phải xử lý các chữ sẽ bị lẫn: "vì mình" với "ví mình", "tôi" với "tối", "mãi" với "mai", "tới" với "tối", "xu" với "xử". */
    public static String fold(String text) {
        text = Normalizer.normalize(text, Normalizer.Form.NFC).toLowerCase(Locale.ROOT)
                .replaceAll("(?U)(?<!phan )\\bxu\\b(?! (ly|li|phat|huong|hướng|th[eế](?! n[aà]o)))", "coin")     // "còn mấy xu", trừ "xu ly", "xu phat" gõ thiếu dấu
                .replaceAll("(?U)\\bvì (?=tôi|mình|em|tui)", " ").replaceAll("(?U)\\btôi\\b", "mình").replaceAll("(?U)(?<!khuyến )\\bmãi\\b", " ")
                .replaceAll("(?U)\\b(tới|sang) (?=thứ|chủ nhật|ngày|\\d)", "đến ")          // không phải "tối thứ 7", "sáng thứ 7"
                .replaceAll("(?<=\\d)[.,](?=\\d{3}(?!\\d))", "")            // "1.000" → "1000"
                .replaceAll("(?<![\\d/.-])(\\d{1,2})([/.-])(\\d{1,2})\\2(\\d{4})(?!\\d)", " ngày $1 tháng $3 năm $4 ")
                .replaceAll("(?<![\\d/])(\\d{1,2})/(\\d{1,2})/(\\d{2})(?![\\d/])", " ngày $1 tháng $2 năm 20$3 ")
                .replaceAll(ALWAYS, " ")
                .replaceAll("(?<![\\d/])(\\d{1,2})/(\\d{1,2})(?![\\d/])(?! *(?:điểm|phần))", " ngày $1 tháng $2 ");
        return Normalizer.normalize(text.replace('đ', 'd'), Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .replaceAll("%", " phan tram ").replaceAll("\\bcam on\\b", " ")
                .replaceAll("\\btime (coin|bank)", "time$1")
                .replaceAll("(\\d)\\s*(c|k|tc|xu|coins?|timecoins?)\\b", "$1 coin")
                .replaceAll("\\bcoin (?=la (gi|j)\\b|dung (de|lam))", "timecoin ")   // "xu là gì", "coin dùng để làm gì"
                .replaceAll("(?<=[a-z])(?=\\d)|(?<=\\d)(?=[a-z])", " ")
                .replaceAll("[^a-z0-9]+", " ").strip();
    }

    /** Nối cụm chữ s vào câu đã đọc. best[i]: chi phí nhỏ nhất để đọc i chữ cái đầu. text[i]: câu ứng với chi phí đó. */
    private String split(String sentence, String s) {
        if (s.length() > 60) return sentence;                   // chuỗi quá dài là rác
        int[] best = new int[s.length() + 1];
        String[] text = new String[s.length() + 1];
        text[0] = sentence;
        for (int end = 1; end <= s.length(); end++) {
            best[end] = Integer.MAX_VALUE;
            for (int start = 0; start < end; start++) {
                String before = text[start].substring(text[start].lastIndexOf(' ') + 1);
                Word w = read(before, s.substring(start, end), end - start == s.length());
                if (best[start] + w.cost() >= best[end]) continue;
                best[end] = best[start] + w.cost();
                text[end] = (text[start] + " " + w.text()).strip();
            }
        }
        return text[s.length()];
    }

    /** Đoạn s đứng sau từ before là từ gì, đoán như vậy tốn bao nhiêu. alone: cả cụm chữ chỉ là một từ này. */
    private Word read(String before, String s, boolean alone) {
        if (s.length() == 1 && !alone) return new Word(s, 1000);
        if (pairs.contains(before + " " + s)) return new Word(s, 1);        // "hoa hong" thì "hong" không phải teencode
        String full = slang.get(s);
        if (full != null) return new Word(full.isEmpty() ? s : full, alone ? 2 : 3);
        if (words.containsKey(s) || s.matches("\\d+")) return new Word(s, 2);
        String plain = telex(s);
        if (words.containsKey(plain)) return new Word(plain, 3);
        if (SYLLABLE.matcher(s).matches()) return new Word(s, 3);
        String near = nearest(before, s);
        if (near != null) return new Word(near, alone ? 4 : 8);                   // vừa cắt vừa đoán thì đắt gấp đôi: "postman" không thành "post man"
        return new Word(s, alone ? 2 + s.length() : 1000);                  // không đoán được: giữ nguyên cả cụm
    }

    /** "vieecj" → "viec", "nguwowif" → "nguoi": bỏ chữ lặp, chữ w, và chữ dấu s f r x j đứng sau nguyên âm. */
    static String telex(String s) {
        return s.replaceAll("(.)\\1+", "$1").replace("w", "").replaceAll("(?<=[aeiouy][a-z]{0,3})[sfrxj]", "");
    }

    /** Từ đã biết sai ít lỗi gõ nhất. Bằng nhau thì ưu tiên từ hay đi sau before, rồi tới từ hay gặp. */
    private String nearest(String before, String s) {
        if (s.length() < 3 || s.length() > 12) return null;     // ngắn quá thì giống từ nào cũng được, dài quá thì không phải một từ
        int limit = s.length() < 7 ? 1 : 2;
        int mine = letters(s);
        var close = new ArrayList<String>();                    // mỗi lỗi gõ đổi nhiều nhất hai chữ cái, nên loại nhanh từ khác chữ trước khi tính distance
        for (int n = Math.max(3, s.length() - limit); n <= s.length() + limit; n++)
            letters.getOrDefault(n, Map.of()).forEach((w, bits) -> { if (Integer.bitCount(mine ^ bits) <= 2 * limit && distance(s, w) <= limit) close.add(w); });
        return close.stream().min(Comparator.comparingInt((String w) -> distance(s, w))
                        .thenComparing(w -> !pairs.contains(before + " " + w))
                        .thenComparing(w -> -words.get(w)).thenComparing(w -> w)).orElse(null);
    }

    private static int letters(String s) { return s.chars().filter(c -> c >= 'a').reduce(0, (bits, c) -> bits | 1 << c - 'a'); }

    /** Số lần gõ sai ít nhất để biến a thành b: thừa, thiếu, nhầm một chữ, hoặc gõ ngược hai chữ kề nhau. */
    static int distance(String a, String b) {
        if (Math.abs(a.length() - b.length()) > 2) return 9;
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++)
            for (int j = 0; j <= b.length(); j++) {
                if (i == 0 || j == 0) { d[i][j] = i + j; continue; }
                int wrong = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(d[i - 1][j - 1] + wrong, Math.min(d[i - 1][j], d[i][j - 1]) + 1);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1))
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
            }
        return d[a.length()][b.length()];
    }
}
