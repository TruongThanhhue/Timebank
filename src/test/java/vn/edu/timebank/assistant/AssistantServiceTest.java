package vn.edu.timebank.assistant;

import java.text.Normalizer;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import vn.edu.timebank.assistant.application.port.out.*;
import vn.edu.timebank.assistant.application.service.AssistantService;
import vn.edu.timebank.assistant.domain.*;
import vn.edu.timebank.shared.domain.DomainException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AssistantServiceTest {
    final Speller spell=new Speller(Map.of(),List.of("tìm việc java online lịch rảnh giờ coin tối từ đến thôi theo giá dưới trên chỉ nhưng thêm bỏ lọc lại"),
            List.of("java,python,online,phí,ví"));
    final LocalDate today=LocalDate.of(2026,12,28);
    Search search(String text,Search old){ return Search.parse(text,spell,old,today,false); }

    @Test void keepsTheGoalAndStrictPriceBounds() {
        var first=search("Tìm việc Java trên 30 coin nhưng dưới 80 coin",null);
        assertEquals(31,first.min()); assertEquals(79,first.max());
        assertEquals("java",first.skill());
        var online=search("Chỉ online",first);
        assertEquals("ONLINE",online.mode()); assertEquals(31,online.min());
        assertNull(search("Ký quỹ là gì?",online));
        assertEquals(1,search("Xem thêm",online).page());
        assertNull(search("Bỏ lọc giá",online).min());
    }
    @Test void timetableIsNotAPrice() {
        var first=search("Tìm giúp mình việc từ 2 Coin trở lên theo lịch rảnh",null);
        assertEquals(2,first.min()); assertTrue(first.free());
        var next=search("Chỉ từ 19h đến 20h thôi",first);
        assertEquals(1140,next.start()); assertEquals(1200,next.end()); assertEquals(2,next.min());
        assertEquals(1170,search("19:30–20:30",first).start());
        assertThrows(DomainException.class,()->search("từ 22h đến 19h",first));
        assertEquals(3,search("Trên 2 Coin",next).min());
        assertTrue(search("Bỏ lọc giá",next).free());
    }
    @Test void newTargetClearsPriceAndOnlyOptedInTeachersQualify() {
        var first=search("Tìm việc Java trên 50 coin",null);
        var person=search("Gợi ý một người dạy mình Java trình độ Junior",first);
        assertEquals("TEACHERS",person.kind()); assertEquals(1,person.level()); assertNull(person.min());
        assertTrue(search("Junior trở lên",person).atLeast());
        assertEquals("EMPLOYERS",search("Ai đang thuê theo lịch của tôi?",person).kind());
        assertEquals(49,search("Rẻ hơn",person.priced(50L)).max());
    }
    @Test void neverSendsPreviousMessagesAndIgnoresInventedParametersAndAnswers() {
        var me=UUID.randomUUID(); var thread=UUID.randomUUID();
        var data=mock(DataPort.class); var history=mock(ConversationPort.class);
        var previous=new ConversationPort.Turn("Địa chỉ contact@example.test","Số dư 999",List.of(),List.of());
        when(history.read(me,thread)).thenReturn(new ConversationPort.History(thread,1,null,List.of(previous)));
        when(data.speller()).thenReturn(spell);
        when(data.rankHelp(any())).thenReturn(new DataPort.Ranked(List.of(),0));
        when(data.search(eq(me),any(),any())).thenReturn(new DataPort.Found("Tin đã kiểm tra",List.of()));
        var sent=new ArrayList<String>();
        AiPort ai=(rules,question)->{
            sent.add(question);
            return Optional.of(new AiPort.Call("jobs",Map.of("keywords","python")));
        };
        var bot=new AssistantService(ai,data,mock(MeaningPort.class),Clock.systemUTC(),true,history);
        var reply=bot.ask(me,"java",thread,1);
        assertEquals(List.of("java"),sent);
        assertEquals("Tin đã kiểm tra",reply.answer());
        assertTrue(reply.filters().contains("java"));
        assertFalse(reply.filters().contains("python"));
        bot.ask(me,"Tìm việc Java",null,0);
        assertEquals(1,sent.size());
    }
    /** Hỏi một câu khi xếp hạng cho điểm best, AI trả call. Trả về tên hướng dẫn đứng đầu. */
    private final List<String> sent=new ArrayList<>();
    private String first(double best,Optional<AiPort.Call> call,String question) {
        var ranked=UUID.randomUUID(); var chosen=UUID.randomUUID(); var data=mock(DataPort.class);
        when(data.speller()).thenReturn(new Speller(Map.of(),List.of("làm xong bao lâu thì nhận được coin hả"),List.of("coin")));
        when(data.rankHelp(any())).thenReturn(new DataPort.Ranked(List.of(List.of(ranked)),best));
        when(data.topics()).thenReturn(List.of(new DataPort.Topic(ranked,"Đổi quà thế nào?"),new DataPort.Topic(chosen,"Làm xong khi nào nhận được coin?")));
        when(data.help(any())).thenAnswer(i->new DataPort.Found(((List<?>)i.getArgument(0)).getFirst().equals(chosen)?"AI":"MÁY",List.of()));
        when(data.search(any(),any(),any())).thenReturn(new DataPort.Found("VIỆC",List.of()));
        AiPort ai=(rules,words)->{
            assertTrue(rules.contains("\n1. Đổi quà thế nào?\n2. Làm xong khi nào nhận được coin?"),rules);
            sent.add(words);
            return call;
        };
        return new AssistantService(ai,data,mock(MeaningPort.class),Clock.systemUTC(),true,mock(ConversationPort.class)).ask(UUID.randomUUID(),question,null,0).answer();
    }
    private static Optional<AiPort.Call> pick(String tool,Object topic) { return Optional.of(new AiPort.Call(tool,Map.of("topic",topic))); }

    @Test void theAiOnlyChoosesAPublishedAnswerWhenTheRankingIsUnsure() {
        String question="Làm xong bao lâu thì nhận được coin hả 0912345678 khuyen@example.test";
        assertEquals("AI",first(1,pick("help",2),question));
        assertEquals(List.of("Làm xong bao lâu thì nhận được coin hả"),sent);     // số điện thoại và email không rời máy chủ
        assertEquals("VIỆC",first(1,pick("jobs",0),question));
        assertTrue(first(1,pick("none",0),question).startsWith("Mình chưa có dữ liệu"));
        for(var made:List.of(pick("help",0),pick("help",3),pick("help","hai"),pick("wallet",2),Optional.<AiPort.Call>empty()))
            assertEquals("MÁY",first(1,made,question),made.toString());            // số hoặc công cụ bịa thì dùng kết quả của máy
        sent.clear();
        assertEquals("MÁY",first(9,pick("help",2),question));
        assertEquals(List.of(),sent);                                            // đã chắc thì không tốn lượt AI
        assertEquals("MÁY",first(1,pick("help",2),"Làm xong bao lâu thì nhận được coin hả Khuyên"));
        assertEquals(List.of(),sent);                                            // có tên riêng hoặc từ lạ thì máy tự trả lời
    }
    @Test void secretsReachNeitherTheAiNorTheHistory() {
        var data=mock(DataPort.class); var history=mock(ConversationPort.class); var ai=mock(AiPort.class); var saved=new ArrayList<ConversationPort.Turn>();
        when(data.speller()).thenReturn(new Speller(Map.of(),List.of("mk pass"),List.of()));      // hai từ này có trong hướng dẫn thật
        when(data.rankHelp(any())).thenReturn(new DataPort.Ranked(List.of(),0));
        when(history.save(any(),any(),anyInt(),any(),any())).thenAnswer(i->{ saved.add(i.getArgument(4)); return UUID.randomUUID(); });
        when(ai.choose(any(),any())).thenReturn(Optional.empty());
        for(String secret:List.of("Bearer lan","bearer\nlan","mật khẩu của tôi là lan","Mật khẩu mình là lan","mat khau cua minh la lan","mật khẩu: lan","mk: lan","mk=lan",
                "mk của mình là lan","password là lan","pass wifi nhà mình là lan","mã xác nhận là lan","token = lan",Normalizer.normalize("mật khẩu của tôi là lan",Normalizer.Form.NFD))) {
            new AssistantService(ai,data,mock(MeaningPort.class),Clock.systemUTC(),true,history).ask(UUID.randomUUID(),secret,null,0);
            assertEquals("Tra cứu riêng tư",saved.getLast().display(),secret);
        }
        verify(ai,never()).choose(any(),any());
        new AssistantService(ai,data,mock(MeaningPort.class),Clock.systemUTC(),true,history).ask(UUID.randomUUID(),"tìm eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiIxIn0.abc",null,0);
        assertEquals("Tra cứu riêng tư",saved.getLast().display());
        verify(ai).choose(any(),eq("tìm"));                                      // JWT, API key thì cắt khỏi câu, phần còn lại vẫn là câu hỏi
        for(String normal:List.of("mật khẩu là gì vậy","đổi mật khẩu ở đâu","mk là sinh viên","quên pass thì sao")) {     // hỏi về mật khẩu thì vẫn là câu hỏi thường
            new AssistantService(ai,data,mock(MeaningPort.class),Clock.systemUTC(),true,history).ask(UUID.randomUUID(),normal,null,0);
            assertEquals(normal,saved.getLast().display());
        }
        verify(ai,times(5)).choose(any(),any());
    }
    @Test void invalidQuestionsDoNotConsumeQuotaOrCallExternalServices() {
        var ai=mock(AiPort.class);var data=mock(DataPort.class);var vec=mock(MeaningPort.class);
        var bot=new AssistantService(ai,data,vec,Clock.systemUTC(),true,mock(ConversationPort.class));
        for(String bad:List.of(" ","\u200B","\u00A0","\uFEFF","\u3164","x".repeat(501)))
            assertThrows(DomainException.class,()->bot.ask(UUID.randomUUID(),bad,null,0));
        verifyNoInteractions(ai,data,vec);
    }
}
