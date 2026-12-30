package vn.edu.timebank.assistant.domain;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.*;
import static vn.edu.timebank.shared.domain.DomainException.invalid;

/** Chỉ giữ điều kiện đã hiểu. Không dùng văn bản của các câu cũ làm lệnh cho lượt mới. */
public record Search(String kind, String words, String skill, String mode, Integer min, Integer max,
                     boolean free, LocalDate day, Integer start, Integer end, Integer level, boolean atLeast,
                     String order, int page, Long reference) {
    private static final Pattern DECIMAL = Pattern.compile("\\d[.,]\\d{1,2} ?(coin|timecoin|xu|tc)", Pattern.CASE_INSENSITIVE);
    private static final Pattern LEVEL = Pattern.compile(          // "toán cấp 3" là bậc học, không phải cấp chứng thực
            "\\b(junior|middle|senior|(?<!\\b(?:toan|van|ly|hoa|anh|sinh|su|dia|truong|hoc) )cap [123])( tro len)?\\b");
    /** Phải nói rõ là lịch rảnh. Chữ "lịch" đứng một mình còn có trong "du lịch", "lịch sử". */
    private static final Pattern FREE = Pattern.compile("\\b(?:(?:theo|khop|trung|dung|hop|phu hop) (?:voi )?lich(?! su)(?: ranh)?|lich (?:ranh|trong)|(?:gio |luc )?ranh(?: chung)?)(?: cua (?:toi|minh|ca hai))?\\b");
    private static final Pattern PERSON = Pattern.compile("\\b((?:tim|goi y|can|kiem|thue) (?:mot |1 )?(?:giao vien|gia su|(?:thay|co|anh|chi|ban|nguoi) (?:giao )?day)"
            + "|(?:tim|goi y) (?:mot |1 )?nguoi|nguoi day|ai day)\\b");
    private static final String CHEAP="re nhat|gia (thap|tang dan)( nhat)?";
    private static final String HIGH="((?<!danh )gia|luong|tra) cao( nhat)?|(tra )?nhieu (coin|tien) nhat|tra nhieu (coin|tien)|gia giam dan";
    private static final Map<String,String> SKILLS = Map.ofEntries(
            Map.entry("java","java"), Map.entry("python","python"), Map.entry("web|javascript|html|css","web-design"),
            Map.entry("tieng anh|anh van|english","english"), Map.entry("ielts","ielts"), Map.entry("(?<!\\b(?:ke|thanh|an|tinh|hoan|bao) )toan(?! (?:thoi|quoc|bo|phan|cau))|math","math"),
            Map.entry("excel","excel"), Map.entry("cv","cv"), Map.entry("video","video"), Map.entry("chup anh","photography"),
            Map.entry("guitar","guitar"), Map.entry("do hoa|thiet ke poster|design","design"));

    public boolean people() { return kind.equals("TEACHERS") || kind.equals("PEOPLE"); }
    public Wish wish() { return new Wish(words,mode,min,max); }
    public Search priced(Long first) {
        return new Search(kind,words,skill,mode,min,max,free,day,start,end,level,atLeast,order,page,first);
    }
    public List<String> labels() {
        var labels=new ArrayList<String>();
        if (skill!=null) labels.add(skill);
        if (mode!=null) labels.add(mode.equals("ONLINE")?"Trực tuyến":"Tại chỗ");
        if (min!=null) labels.add("Từ "+min+" coin");
        if (max!=null) labels.add("Tối đa "+max+" coin");
        if (free) labels.add(people()?"Rảnh chung 60 phút":"Rảnh trọn ca");
        if (day!=null) labels.add(day.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
        if (start!=null) labels.add(hour(start)+"–"+hour(end));
        if (level!=null) labels.add("Cấp "+level+(atLeast?" trở lên":""));
        if (order!=null) labels.add(order.equals("CHEAP")?"Giá tăng dần":"Giá giảm dần");
        return labels;
    }
    private static String hour(int min) { return "%02d:%02d".formatted(min/60,min%60); }

    /** Trả null nếu câu này là hỏi đáp thông thường, để giữ nguyên lần tìm trước. */
    public static Search parse(String raw, Speller spell, Search old, LocalDate today, boolean implicit) {
        if (DECIMAL.matcher(raw).find()) throw invalid("PRICE","TimeCoin là số nguyên, ví dụ “từ 2 coin”.");
        var when=When.read(Speller.fold(raw.replaceAll("(?<=\\d):(?=\\d)","h").replaceAll("(?i)(?<=[0-9hH])\\s*[-–]\\s*(?=\\d)"," den ")),today);
        String normalized=when.rest();
        LocalDate day=when.day();
        Integer start=when.start(),end=when.end();
        boolean more=normalized.matches("(xem )?them( nua)?|trang sau|tiep theo");
        boolean cheaper=normalized.matches("(con )?re hon( nua)?");
        boolean retry=normalized.matches("thu lai|tim lai|cap nhat");
        boolean clearPrice=normalized.contains("bo loc gia"), clearTime=normalized.contains("bo loc gio");
        boolean clearMode=normalized.contains("bo hinh thuc"), clearFree=normalized.contains("bo loc lich");
        boolean clearLevel=normalized.contains("bo loc cap"), clearSkill=normalized.contains("bo loc ky nang");
        boolean clearSort=normalized.contains("bo sap xep");
        boolean employers=normalized.matches(".*\\b(ai dang thue|tim (ben|nguoi) (dang )?thue|chu tin dang thue)\\b.*");
        boolean person=PERSON.matcher(normalized).find() && !normalized.contains("dang tin");
        String kind=employers?"EMPLOYERS":person?(normalized.matches(".*\\b(day|gia su|giao vien|kem|huong dan)\\b.*")?"TEACHERS":"PEOPLE"):"JOBS";
        boolean free=FREE.matcher(normalized).find() && !clearFree && !raw.toLowerCase(Locale.ROOT).contains("rành");
        var lvl=LEVEL.matcher(normalized);
        Integer level=lvl.find()?switch(lvl.group(1)){case "junior","cap 1"->1;case "middle","cap 2"->2;default->3;}:null;
        boolean atLeast=level!=null && lvl.group(2)!=null;
        String order=normalized.matches(".*\\b("+CHEAP+")\\b.*")?"CHEAP":normalized.matches(".*\\b("+HIGH+")\\b.*")?"HIGH":null;
        String q=FREE.matcher(LEVEL.matcher(normalized).replaceAll(" ")).replaceAll(" ").replaceAll("\\b("+CHEAP+"|"+HIGH+"|tro len|nhung|thoi(?! gian))\\b"," ");
        if (employers) q=q.replaceAll("ai dang thue|tim (ben|nguoi) (dang )?thue|chu tin dang thue","tim viec");
        var w=Wish.parse(spell.fix(q));
        if (w.min()!=null && w.max()!=null && w.min()>w.max() && w.max()>0) throw invalid("PRICE","Giá thấp nhất đang lớn hơn giá cao nhất. Hãy nêu lại khoảng giá.");
        if (!implicit && Wish.asksHow(normalized) && !w.filtered() && !person && !employers) return null;
        boolean explicit=person || employers || w.wanted() || normalized.matches(".*\\b(tim|kiem|goi y) (cong )?viec\\b.*");
        boolean refine=more||retry||cheaper||clearPrice||clearTime||clearFree||clearMode||clearLevel||clearSkill||clearSort||order!=null||level!=null||day!=null||start!=null||free||w.filtered();
        if (!explicit && !implicit && (old==null || !refine || Wish.asksHow(normalized) && !w.filtered())) return null;
        if (!explicit && old!=null && refine) {
            if (cheaper && old.reference==null) throw invalid("PRICE","Chưa có giá tham chiếu. Bạn muốn mức tối đa bao nhiêu coin?");
            boolean priced=w.min()!=null||w.max()!=null||cheaper;
            Integer newMax=cheaper?Integer.valueOf(old.reference.intValue()-1):w.max();
            boolean removeTime=clearTime || (old.people() && clearFree);
            return new Search(old.kind,clearSkill?"":old.words,clearSkill?null:old.skill,clearMode?null:w.mode()!=null?w.mode():old.mode,
                clearPrice?null:priced?w.min():old.min,clearPrice?null:priced?newMax:old.max,
                !clearFree&&(free||old.free||old.people()&&(day!=null||start!=null)),removeTime?null:day!=null?day:old.day,
                removeTime?null:start!=null?start:old.start,removeTime?null:end!=null?end:old.end,
                clearLevel?null:level!=null?level:old.level,!clearLevel&&(level!=null?atLeast:old.atLeast),clearSort?null:order!=null?order:old.order,
                more?Math.min(10000,old.page+1):0,old.reference);
        }
        if ((kind.equals("TEACHERS") || kind.equals("PEOPLE")) && (day!=null || start!=null)) free=true;
        var matched=SKILLS.entrySet().stream().filter(e->w.words().matches(".*\\b("+e.getKey()+")\\b.*")).map(Map.Entry::getValue).distinct().toList();
        String skill=matched.size()==1?matched.getFirst():null;
        if ("english".equals(skill) && normalized.contains("du hoc")) skill=null;
        String words=w.words().replaceAll("\\b(tim|viec|giup|minh|cho|toi|goi y|theo|cong viec|chi|lam)\\b"," ").replaceAll(" +"," ").strip();
        return new Search(kind,words,skill,w.mode(),w.min(),w.max(),free,day,start,end,level,atLeast,order,0,null);
    }
}
