package vn.edu.timebank.assistant.adapter.out.jdbc;

import java.util.*;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.timebank.assistant.application.port.out.DataPort;
import vn.edu.timebank.assistant.domain.*;
import vn.edu.timebank.community.application.port.in.RulingUseCase;
import vn.edu.timebank.job.application.port.in.JobUseCase;
import vn.edu.timebank.ledger.application.port.in.StatementUseCase;
import vn.edu.timebank.reward.application.port.in.RewardUseCase;

/** Khóa 4: giao dịch chỉ đọc. PostgreSQL từ chối mọi lệnh ghi phát ra từ đây, dù mã có sai hay AI có bị lừa. */
@Repository
@Transactional(transactionManager = "businessTx", readOnly = true)
public class JdbcData implements DataPort {
    private static final Map<String, String> STATES = Map.of("READY", "chờ ký quỹ", "HELD", "đã ký quỹ, chờ tới giờ làm",
            "STARTED", "đang làm", "SUBMITTED", "đã nộp, chờ duyệt", "FROZEN", "đóng băng do tranh chấp");
    private static final Row WALLET = new Row("WALLET", "", "Kí quỹ & Ví", "Xem sao kê, lịch sử giao dịch và hợp đồng");
    private final JdbcTemplate jdbc;
    private final StatementUseCase ledger;
    private final RulingUseCase summary;
    private final JobUseCase jobs;
    private final RewardUseCase gifts;

    public JdbcData(@Qualifier("businessJdbc") JdbcTemplate jdbc, StatementUseCase ledger, RulingUseCase summary,
                    JobUseCase jobs, RewardUseCase gifts) {
        this.jdbc = jdbc;
        this.ledger = ledger;
        this.summary = summary;
        this.jobs = jobs;
        this.gifts = gifts;
    }

    private record Ready(long titles, Speller speller) {}
    private volatile Ready ready = new Ready(-1, null);

    /** Dựng từ điển mất vài chục mili giây nên giữ lại dùng chung, chỉ dựng lại khi các tiêu đề tin đang mở thay đổi. */
    @Override public Speller speller() {
        long titles = jdbc.queryForObject("SELECT coalesce(sum(hashtext(title)),0) FROM tb.open_title", Long.class);
        var now = ready;
        if (now.speller() == null || now.titles() != titles) ready = now = new Ready(titles, learn());
        return now.speller();
    }
    private Speller learn() {
        Map<String, String> slang = new HashMap<>();
        jdbc.query("SELECT token, expansion FROM tb.dictionary", row -> { slang.put(row.getString(1), row.getString(2)); });
        return new Speller(slang, jdbc.queryForList("SELECT title||'. '||body FROM tb.help_doc UNION ALL SELECT title FROM tb.open_title", String.class),
                jdbc.queryForList("SELECT tags FROM tb.help_doc UNION ALL SELECT code||', '||terms FROM tb.skill", String.class));
    }

    @Override public List<Topic> topics() {
        return jdbc.query("SELECT id,title||' '||body FROM tb.help_doc ORDER BY title", (r, n) -> new Topic(r.getObject(1, UUID.class), r.getString(2)));
    }

    @Override public Ranked rankHelp(Asked asked) { return ranked("SELECT * FROM tb.rankings('FAQ',NULL,?,?,?,?,?)", List.of(), asked); }

    @Override public double jobScore(UUID me,Asked asked) {
        return ranked("""
            SELECT * FROM tb.rankings('JOB',ARRAY(SELECT id FROM tb.assistant_jobs(?,'{"kind":"JOBS","free":false}'::jsonb)),?,?,?,?,?)
            """,List.of(me),asked).best();
    }

    private Ranked ranked(String sql, List<Object> filter, Asked asked) {
        var rankings = new LinkedHashMap<String, List<UUID>>();
        double[] best = {0};
        jdbc.query(sql, ps -> {
            int i = 0;
            for (Object value : filter) ps.setObject(++i, value, value instanceof UUID ? java.sql.Types.OTHER
                    : i == 2 ? java.sql.Types.VARCHAR : java.sql.Types.INTEGER);
            var db = ps.getConnection();
            boolean meaning = asked.vector() != null;
            ps.setString(++i, asked.text());
            ps.setArray(++i, db.createArrayOf("text", asked.units().keySet().toArray()));
            ps.setArray(++i, db.createArrayOf("float8", asked.units().values().toArray()));
            ps.setString(++i, meaning ? asked.model() : null);
            ps.setArray(++i, meaning ? db.createArrayOf("float4", box(asked.vector())) : null);
        }, row -> {
            var ranking = rankings.computeIfAbsent(row.getString("branch"), b -> new ArrayList<>());
            if (ranking.isEmpty() && !row.getString("branch").equals("ALL")) best[0] += row.getDouble("score");    // dòng đầu là điểm cao nhất
            ranking.add(row.getObject("ref", UUID.class));
        });
        return new Ranked(rankings.values(), best[0]);
    }

    @Override public Found help(List<UUID> ids) {
        var rows = rows(ids, "SELECT id, title, body FROM tb.help_doc d", (r, n) ->
                new Row("HELP", r.getString("id"), r.getString("title"), r.getString("body")));
        return new Found(rows.get(0).note(), rows);
    }

    private static final com.fasterxml.jackson.databind.ObjectMapper JSON = new com.fasterxml.jackson.databind.ObjectMapper()
            .findAndRegisterModules().disable(com.fasterxml.jackson.databind.SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    private record Hit(Row row,long price) {}

    @Override public Found search(UUID me,Search search,Asked asked) {
        if (search.people() && search.skill()==null && !search.words().replaceAll(
                "\\b(nguoi|mot|giao vien|thay|gia su|day|kem|ho tro|huong dan|ai|junior|middle|senior|cap [123]|nao|biet|co|hieu|khong|hoc|trinh do)\\b"," ").isBlank())
            return new Found("Bạn muốn tìm người có kỹ năng nào? Hãy nêu một kỹ năng trong Hồ sơ, ví dụ “Tìm người dạy Java”.",
                    List.of(),"CLARIFY",null,false);
        if (search.free() && !jdbc.queryForObject("SELECT tb.assistant_calendar(?)",Boolean.class,me))
            return new Found("Bạn chưa có giờ rảnh sắp tới. Hãy thêm giờ rảnh rồi thử lại.",
                    List.of(new Row("CALENDAR","","Mở lịch","Thêm giờ rảnh trong Đặt lịch")),"NO_CALENDAR",null,false);
        String filter;
        try { filter=JSON.writeValueAsString(search); }
        catch(com.fasterxml.jackson.core.JsonProcessingException e) { throw new IllegalStateException(e); }
        String order=switch(Objects.toString(search.order(),"")) {
            case "HIGH" -> "price DESC,";
            case "CHEAP" -> "price ASC,";
            default -> "";
        };
        List<Hit> hits;
        if(search.people()) {
            hits=jdbc.query("SELECT * FROM tb.assistant_people(?,?::jsonb) "+(order.isEmpty()?"":"ORDER BY "+order+" id ")+
                    " LIMIT 6 OFFSET ?",(r,n)->new Hit(new Row("PERSON",r.getString("id"),r.getString("title"),r.getString("note")),r.getLong("price")),
                    me,filter,search.page()*5);
        } else {
            // RRF lấy hạng từng nhánh. Xếp lại trong tập đủ điều kiện, mỗi bên thuê lấy một tin.
            String sql="""
                WITH pool AS MATERIALIZED (SELECT * FROM tb.assistant_jobs(?,?::jsonb)),
                scores AS (
                    SELECT ref, sum(1.0/(60+n)) weight FROM (
                        SELECT ref,row_number() OVER(PARTITION BY branch ORDER BY score DESC,ordinality) n
                        FROM tb.rankings('JOB',ARRAY(SELECT id FROM pool),?,?,?,?,?) WITH ORDINALITY WHERE branch<>'ALL'
                    ) ranked GROUP BY ref
                ), chosen AS (
                    SELECT DISTINCT ON (boss) id,title,note,price,priority,weight FROM pool
                    LEFT JOIN scores ON ref=id WHERE weight IS NOT NULL OR ?
                    ORDER BY boss,%s weight DESC NULLS LAST,priority DESC,id
                )
                SELECT * FROM chosen ORDER BY %s weight DESC NULLS LAST,priority DESC,id LIMIT 6 OFFSET ?
                """.formatted(order,order);
            hits=jdbc.query(sql, ps->{
                var db=ps.getConnection();
                ps.setObject(1,me);
                ps.setString(2,filter);
                ps.setString(3,asked.text());
                ps.setArray(4,db.createArrayOf("text",asked.units().keySet().toArray()));
                ps.setArray(5,db.createArrayOf("float8",asked.units().values().toArray()));
                ps.setString(6,asked.vector()==null?null:asked.model());
                ps.setArray(7,asked.vector()==null?null:db.createArrayOf("float4",box(asked.vector())));
                ps.setBoolean(8,asked.units().isEmpty() || search.skill()!=null);
                ps.setInt(9,search.page()*5);
            },(r,n)->new Hit(new Row("JOBS",r.getString("id"),r.getString("title"),r.getString("note")),r.getLong("price")));
        }
        if(hits.isEmpty()) return new Found(search.page()>0?"Đã hết kết quả.":(search.people()?
                "Chưa có dịch vụ công khai nào khớp":"Chưa có việc đang mở nào khớp")+search.wish().filters()+". Bạn thử bớt điều kiện nhé."
                +(search.level()!=null&&!search.people()?" Việc cần chứng thực chỉ hiện khi bạn đã được duyệt đủ cấp.":""),
                List.of(),"NO_MATCH",null,false);
        String text=search.people()?"Dịch vụ đã công bố, giá cho một buổi 60 phút.":search.kind().equals("EMPLOYERS")?
                "Các chủ tin cho phép hiện tên, mỗi người một tin.":"Tin đang tuyển phù hợp với bạn.";
        if (!search.people()) {
            var quota=jobs.quota(me);
            if (quota.used()>=quota.dailyLimit()) text+=" Hôm nay bạn đã hết lượt ứng tuyển. Bạn vẫn có thể xem tin.";
        }
        return new Found(text,hits.stream().limit(5).map(Hit::row).toList(),"OK",hits.getFirst().price(),hits.size()>5);
    }

    /** Lấy theo danh sách mã và giữ nguyên thứ tự xếp hạng. */
    private List<Row> rows(List<UUID> ids, String select, RowMapper<Row> mapper) {
        return jdbc.query(select + " JOIN unnest(?::uuid[]) WITH ORDINALITY x(ref,n) ON x.ref=d.id ORDER BY x.n", mapper, array(ids));
    }
    private static String array(List<UUID> ids) { return ids.stream().map(UUID::toString).collect(Collectors.joining(",", "{", "}")); }

    @Override public Found wallet(UUID me) {
        var wallet = ledger.wallet(me);
        var sum = summary.summary(me);
        return new Found("Ví của bạn có " + wallet.balance() + " coin, đang ký quỹ " + sum.get("held") + " coin, đã kiếm được "
                + sum.get("earned") + " coin từ công việc. " + (wallet.creditLimit() > 0
                ? "Bạn được nợ tối đa " + wallet.creditLimit() + " coin khi thuê người." : "Bạn chưa được nợ coin khi thuê người."),
                List.of(WALLET));
    }

    @Override public Found contracts(UUID me) {
        var open=jdbc.queryForList("""
            SELECT *,count(*) OVER() AS total FROM tb.assistant_contracts
            WHERE ? IN (employer_id,worker_id) ORDER BY applied_at DESC,submission_id DESC LIMIT 6
            """,me);
        if(open.isEmpty()) return new Found("Bạn chưa có hợp đồng nào đang mở.",List.of(WALLET));
        long total=((Number)open.getFirst().get("total")).longValue();
        return new Found("Bạn có "+total+" hồ sơ đang mở, gồm cả đơn chờ ký quỹ."+(total>6?" Hiển thị 6 hồ sơ mới nhất.":""),
            open.stream().map(e->new Row("CONTRACTS",e.get("submission_id").toString(),(String)e.get("title"),
                (me.equals(e.get("employer_id"))?"Bạn thuê":"Bạn làm")+" • "+e.get("amount")+" coin • "+STATES.get(e.get("state")))).toList());
    }

    @Override public Found gifts(UUID me) {
        var shop=gifts.listAvailable(me);
        long coins=((Number)shop.get("coins")).longValue();
        var available=((List<?>)shop.get("items")).stream().map(item->(Map<?,?>)item)
            .filter(g->((Number)g.get("mine")).longValue()<((Number)g.get("perMember")).longValue()).toList();
        long count=available.stream().filter(g->((Number)g.get("cost")).longValue()<=coins).count();
        String text="Bạn có "+coins+" TimeCoin dùng được để đổi quà, đủ đổi "+count+" trong "+available.size()+" món.";
        if(available.isEmpty()) return new Found(text,List.of(new Row("GIFTS","","Ưu đãi","Xem phiếu quà của tôi")));
        return new Found(text,available.stream().limit(6).map(g->new Row("GIFTS",g.get("id").toString(),
            (String)g.get("name"),g.get("cost")+" coin • còn "+g.get("stock")+" phần")).toList());
    }

    private static Float[] box(float[] v) {
        var out = new Float[v.length];
        for (int i = 0; i < v.length; i++) out[i] = v[i];
        return out;
    }
}
