package vn.edu.timebank.assistant.application.service;

import java.text.Normalizer;
import java.time.*;
import java.util.*;
import java.util.regex.Pattern;
import vn.edu.timebank.assistant.application.port.in.AssistantUseCase;
import vn.edu.timebank.assistant.application.port.out.*;
import vn.edu.timebank.assistant.application.port.out.DataPort.*;
import vn.edu.timebank.assistant.domain.*;
import vn.edu.timebank.shared.domain.AttemptLimiter;
import vn.edu.timebank.shared.domain.VisibleText;
import static vn.edu.timebank.shared.domain.DomainException.*;

public final class AssistantService implements AssistantUseCase {
    private static final ZoneId VIETNAM=ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String SCOPE="Mình có thể giải thích quy định, tìm việc, tìm người dạy và tra ví, hợp đồng hoặc quà của bạn.";
    /** Email, số điện thoại, dãy số dài và mã dài như JWT, API key: không đem đi tìm, không lưu, không gửi AI. */
    private static final Pattern SECRET=Pattern.compile("\\S+@\\S+|(?<!\\d)0\\d{2,3}[ .-]?\\d{3}[ .-]?\\d{3,4}(?!\\d)|\\d{7,}(?!\\d| ?(?:c|tc|xu|coin|timecoin)\\b)|(?<!\\S)(?=eyJ|(?:[^\\s\\d]*\\d){4})\\S{32,}",Pattern.CASE_INSENSITIVE);
    /** Câu có kèm mật khẩu hoặc mã đăng nhập: "Bearer …", "mk: …", "mật khẩu của mình là …". Hỏi "mật khẩu là gì" thì không tính. */
    private static final Pattern PASSWORD=Pattern.compile("(?U)\\bbearer\\s+\\S|\\b(mật khẩu|mat khau|pass|password|otp|token|mã pin|api key|mã xác nhận|mk(?=\\s*[:=]| của| cua))"
        +"(\\s+\\S+){0,3}?\\s*([:=]|\\b(là|la)\\b)\\s*(?!(gì|gi|sao|bao|mấy|như|phải)\\b)\\S",Pattern.CASE_INSENSITIVE);
    private static final Pattern COMMAND=Pattern.compile("\\b(chuyen (giup |ho )?(\\d+ )?coin (cho|den)|chuyen cho \\w+ \\d+ coin|doc tin nhan|tu dong ung tuyen|chuyen khoan giup)\\b");
    private static final Pattern OTHERS=Pattern.compile("\\b(xem vi cua (nguoi|ban)|vi cua [a-f0-9]{8}|(xem vi|so du) cua (?!minh|toi|tui|em|vi|tai)\\w+)\\b");
    /** Hướng dẫn đứng đầu dưới chừng này điểm là gần như không khớp từ nào. Chỉ khi đó mới hỏi AI: đo thử thì từ mức này máy đúng nhiều hơn AI. */
    private static final double UNSURE=1.5;
    private static final String RULES="Bạn phân loại câu hỏi cho TimeBank, nơi sinh viên trả công nhau bằng coin. Câu hỏi có thể gõ sai, viết tắt hoặc thiếu dấu. "
        +"Gọi đúng một công cụ: help với số của hướng dẫn trả lời được câu hỏi, jobs nếu người hỏi muốn tìm việc để làm, "
        +"none nếu câu nằm ngoài TimeBank. Các hướng dẫn:";
    private final DataPort data;
    private final ConversationPort history;
    private final AiPort ai;
    private final MeaningPort meaning;
    private final Clock clock;
    private final AttemptLimiter hourly;
    private final AttemptLimiter minute;
    private final boolean enabled;
    public AssistantService(AiPort ai,DataPort data,MeaningPort meaning,Clock clock,boolean enabled,ConversationPort history) {
        this.ai=ai; this.data=data; this.meaning=meaning; this.clock=clock; this.enabled=enabled; this.history=history;
        this.hourly=new AttemptLimiter(20,Duration.ofHours(1),clock);
        this.minute=new AttemptLimiter(10,Duration.ofMinutes(1),clock);
    }
    private record Result(Found found,Search context,boolean privateData,boolean classified) {}
    private static List<Card> cards(List<Row> rows) {
        return rows.stream().map(r->new Card(r.kind(),r.id(),r.title(),r.note())).toList();
    }
    @Override public Reply ask(UUID me,String question,UUID thread,int revision) {
        String q=question==null?"":Normalizer.normalize(question.strip(),Normalizer.Form.NFC);
        if (q.length()>500 || q.indexOf(0)>=0 || !VisibleText.ok(q) || Speller.fold(q).isEmpty())
            throw invalid("INVALID_QUESTION","Hãy nhập câu hỏi từ 1 đến 500 ký tự.");
        if (thread==null?revision!=0:revision<1) throw invalid("REVISION","Thiếu phiên bản hội thoại.");
        Search old=null;
        if (thread!=null) {
            var current=history.read(me,thread);
            if(current.revision()!=revision) throw conflict("STALE_THREAD","Hội thoại vừa có câu mới ở nơi khác. Hãy gửi lại câu hỏi.");
            old=current.context();
        }
        if(!minute.take(me.toString())) throw tooManyAttempts("ASSISTANT_LIMIT","Bạn đã hỏi 10 câu trong một phút. Hãy đợi một chút.");
        if(!hourly.take(me.toString())) throw tooManyAttempts("TOO_MANY_QUESTIONS","Bạn đã hỏi 20 câu trong một giờ.");
        String safe=SECRET.matcher(q).replaceAll(" ");
        boolean secret=PASSWORD.matcher(q).find();                              // xét trước khi gọi AI: câu này chỉ được xử lý trên máy chủ
        var result=answer(me,safe,old,enabled && !secret);
        var found=result.found();
        boolean searched=result.context()!=null && result.context()!=old;       // hỏi ví, hỏi luật thì không hiện thẻ lọc của lần tìm trước
        var labels=searched?result.context().labels():List.<String>of();
        boolean hide=result.privateData() || !safe.equals(q) || secret;
        var turn=hide?new ConversationPort.Turn("Tra cứu riêng tư","Hãy hỏi lại để xem dữ liệu mới nhất.",List.of(),List.of()):
            new ConversationPort.Turn(q,found.text(),found.rows(),labels);
        var id=history.save(me,thread,revision,secret?old:result.context(),turn);
        return new Reply(found.text(),cards(found.rows()),result.classified(),id,revision+1,labels,found.more(),found.status());
    }

    private Result answer(UUID me,String q,Search old,boolean askAi) {
        String plain=Speller.fold(q);
        if (OTHERS.matcher(plain).find() || COMMAND.matcher(plain).find() && !Wish.asksHow(plain))
            return new Result(new Found("Trợ lý chỉ tra cứu dữ liệu của bạn và không thực hiện giao dịch.",List.of(),"REJECTED",null,false),old,true,false);
        var spell=data.speller();
        String fixed=spell.fix(q);
        var personal=Tool.guess(fixed);
        if(personal.isPresent()) {
            Found found=switch(personal.get()) {
                case CONTRACTS->data.contracts(me);
                case WALLET->data.wallet(me);
                case GIFTS->data.gifts(me);
                default->throw new IllegalStateException();
            };
            return new Result(found,old,true,false);
        }
        LocalDate today=LocalDate.now(clock.withZone(VIETNAM));
        Search explicit=Search.parse(q,spell,old,today,false);
        if(explicit!=null) return find(me,q,explicit,spell,false);
        var wish=Wish.parse(fixed);
        if(spell.units(fixed).isEmpty()&&!wish.filtered())
            return new Result(new Found("Chào bạn! "+SCOPE,List.of()),old,false,false);
        var help=data.rankHelp(asked(spell,fixed));
        boolean rules=Wish.asksHow(fixed);
        boolean wants=wish.filtered() && help.best()==0;
        if (!wants && (help.best()==0 || !rules)) {
            double score=data.jobScore(me,asked(spell,wish.words()));
            wants=score>Math.max(help.best(),1.5);
        }
        var ids=new LinkedHashSet<>(Rrf.fuse(help.rankings()));
        boolean classified=false;
        if(!wants && help.best()<UNSURE && askAi) {
            var topics=data.topics();
            var call=classify(spell.withoutNames(q),topics);
            String tool=call.map(AiPort.Call::tool).orElse("");
            String topic=call.map(c->String.valueOf(c.args().get("topic"))).orElse("");
            wants=classified=tool.equals("jobs");
            if(tool.equals("none")) ids.clear();
            if(tool.equals("help") && topic.matches("[1-9]\\d?") && Integer.parseInt(topic)<=topics.size()) {     // số bịa thì bỏ qua
                ids.addFirst(topics.get(Integer.parseInt(topic)-1).id());
                classified=true;
            }
        }
        if(wants) return find(me,q,Search.parse(q,spell,null,today,true),spell,classified);
        var reply=ids.isEmpty()?new Found("Mình chưa có dữ liệu cho câu này. "+SCOPE,List.of(),"NO_MATCH",null,false):data.help(ids.stream().limit(3).toList());
        return new Result(reply,old,false,classified);
    }

    /** Chỉ gửi câu này sau khi bỏ email, số điện thoại, tên riêng, và các hướng dẫn công khai. Không gửi lượt trước, định danh hoặc kết quả tra cứu. */
    private Optional<AiPort.Call> classify(String words,List<Topic> topics) {
        if(words.isBlank()) return Optional.empty();
        var rules=new StringBuilder(RULES);
        for(var t:topics) rules.append('\n').append(topics.indexOf(t)+1).append(". ").append(t.text());
        try { return ai.choose(rules.toString(),words); }
        catch(AiPort.Down e) { return Optional.empty(); }
    }
    private Asked asked(Speller spell,String text) {
        return new Asked(text,spell.units(text),meaning.vector(spell.publicTerms(text)),meaning.model());
    }
    private Result find(UUID me,String q,Search search,Speller spell,boolean classified) {
        var found=data.search(me,search,asked(spell,search.words()));
        if(When.read(Speller.fold(q),LocalDate.now(clock.withZone(VIETNAM))).vague())
            found=new Found(found.text()+" Mình chưa lọc theo phần thời gian bạn nêu. Hãy ghi rõ ngày hoặc khung giờ, ví dụ “thứ 7 từ 19h đến 21h”.",found.rows(),found.status(),found.price(),found.more());
        return new Result(found,search.priced(found.price()==null?search.reference():found.price()),false,classified);
    }
    @Override public List<ThreadInfo> threads(UUID me) {
        return history.list(me).stream().map(h->new ThreadInfo(h.id(),h.title(),h.revision())).toList();
    }
    @Override public Conversation read(UUID me,UUID id) {
        var h=history.read(me,id);
        return new Conversation(id,h.revision(),h.turns().stream()
            .map(t->new Message(t.display(),t.answer(),cards(t.cards()),t.filters())).toList());
    }
    @Override public void delete(UUID me,UUID id) { history.delete(me,id); }
    @Override public List<Offer> offers(UUID me) {
        return history.offers(me).stream().map(o->new Offer(o.skill(),o.title(),o.mode(),o.price(),o.teaching(),o.published())).toList();
    }
    @Override public void offer(UUID me,Offer o) {
        if(o.skill()==null || !o.skill().matches("[a-z0-9-]{1,64}") || o.title()==null || !VisibleText.ok(o.title())
                || o.title().indexOf(0)>=0 || o.title().length()>160 || !Set.of("ONLINE","OFFLINE").contains(Objects.toString(o.mode(),""))
                || o.price()<1 || o.price()>1_000_000_000)
            throw invalid("OFFER","Kiểm tra kỹ năng, tiêu đề, hình thức và giá dịch vụ.");
        if(!history.offer(me,new ConversationPort.Listing(o.skill(),o.title().strip(),o.mode(),o.price(),o.teaching(),o.published())))
            throw invalid("OFFER","Hãy thêm kỹ năng vào hồ sơ trước khi công bố dịch vụ.");
    }
    @Override public Slot slot(UUID me,UUID job) {
        var s=history.slot(me,job);
        return new Slot(s.start(),s.end());
    }
    @Override public void slot(UUID me,UUID job,Instant start,Instant end) {
        var now=clock.instant();
        boolean valid=start==null&&end==null || start!=null&&end!=null&&start.isAfter(now)&&end.isAfter(start)&&end.isBefore(now.plus(Duration.ofDays(366)));
        if(!valid || !history.slot(me,job,start,end)) throw invalid("SLOT","Chỉ đặt ca sắp tới, tối đa 24 giờ, cho tin đang mở của bạn.");
    }
}
