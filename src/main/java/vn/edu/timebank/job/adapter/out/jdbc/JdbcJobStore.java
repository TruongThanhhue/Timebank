package vn.edu.timebank.job.adapter.out.jdbc;

import java.time.ZoneOffset;
import java.util.*;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import vn.edu.timebank.job.application.port.out.JobStore;
import vn.edu.timebank.job.domain.Job;
import vn.edu.timebank.job.domain.Submission;
import vn.edu.timebank.shared.domain.WorkMode;
import static vn.edu.timebank.shared.domain.DomainException.conflict;

@Repository
public class JdbcJobStore implements JobStore {
    private final JdbcTemplate jdbc;
    public JdbcJobStore(@Qualifier("businessJdbc") JdbcTemplate jdbc) { this.jdbc=jdbc; }

    private static final String BOARD = """
        SELECT j.*,mine.status AS my_status,mine.id AS my_room FROM tb.job_board j
        LEFT JOIN tb.job_submission mine ON mine.job_id=j.id AND mine.worker_id=?
        """;
    private static final RowMapper<Job> JOB = (r,n) -> new Job(r.getObject("id",UUID.class),
            r.getObject("employer_id",UUID.class),r.getString("owner_name"),
            new Job.Terms(r.getString("title"),r.getString("description"),r.getString("skill_code"),
                    WorkMode.valueOf(r.getString("work_mode")),r.getInt("required_level"),r.getLong("price"),
                    r.getInt("max_applicants"),r.getTimestamp("deadline").toInstant(),
                    r.getObject("latitude")==null ? null : new Job.Place(r.getDouble("latitude"),r.getDouble("longitude"))),
            r.getString("skill_name"),Job.State.valueOf(r.getString("state")),r.getInt("pending"),
            r.getLong("total"),r.getInt("revision"),r.getString("my_status"),r.getObject("my_room",UUID.class));
    private static final String APPLICATIONS = """
        SELECT a.id,a.job_id,j.title,a.worker_id,p.display_name,a.message,a.status,a.submitted_at,j.open
        FROM tb.job_submission a JOIN tb.job j ON j.id=a.job_id
        JOIN tb.member_profile p ON p.member_id=a.worker_id
        """;
    private static final RowMapper<Submission> APPLICATION = (r,n) -> new Submission(
            r.getObject("id",UUID.class),r.getObject("job_id",UUID.class),r.getString("title"),
            r.getObject("worker_id",UUID.class),r.getString("display_name"),r.getString("message"),
            Submission.Status.valueOf(r.getString("status")),r.getTimestamp("submitted_at").toInstant(),r.getBoolean("open"));

    @Override public int lockAndCountRecentPosts(UUID owner) {
        jdbc.query("SELECT pg_advisory_xact_lock(1213,hashtext(?))",(r,n)->true,owner.toString());
        return jdbc.queryForObject("""
            SELECT count(*) FROM tb.job WHERE employer_id=? AND deadline IS NOT NULL
            AND posted_at>statement_timestamp()-interval '1 hour'
            """,Integer.class,owner);
    }
    @Override public void create(UUID id, UUID owner, Job.Terms t) {
        jdbc.update("""
            INSERT INTO tb.job(id,employer_id,title,description,skill_code,work_mode,required_level,price,
                max_applicants,deadline,latitude,longitude) VALUES(?,?,?,?,?,?,?,?,?,?,?,?)
            """,id,owner,t.title(),t.description(),t.skillCode(),t.workMode().name(),t.requiredLevel(),
                t.price(),t.maxApplicants(),t.deadline().atOffset(ZoneOffset.UTC),latitude(t),longitude(t));
    }
    @Override public void edit(UUID id, Job.Terms t) {
        jdbc.update("""
            UPDATE tb.job SET title=?,description=?,skill_code=?,work_mode=?,required_level=?,price=?,
                max_applicants=?,deadline=?,latitude=?,longitude=?,revision=revision+1 WHERE id=?
            """,t.title(),t.description(),t.skillCode(),t.workMode().name(),t.requiredLevel(),t.price(),
                t.maxApplicants(),t.deadline().atOffset(ZoneOffset.UTC),latitude(t),longitude(t),id);
    }
    private static Double latitude(Job.Terms t) { return t.place()==null ? null : t.place().latitude(); }
    private static Double longitude(Job.Terms t) { return t.place()==null ? null : t.place().longitude(); }
    @Override public void close(UUID id) {
        jdbc.update("UPDATE tb.job SET open=false,revision=revision+1 WHERE id=?",id);
    }
    @Override public void lock(UUID job) {
        jdbc.query("SELECT id FROM tb.job WHERE id=? AND deadline IS NOT NULL FOR UPDATE",(r,n)->true,job);
    }
    @Override public Optional<Job> find(UUID id, UUID viewer) {
        return jdbc.query(BOARD+" WHERE j.id=?",JOB,viewer,id).stream().findFirst();
    }
    @Override public List<Job> search(UUID viewer, Search q, int offset, int limit) {
        StringBuilder sql=new StringBuilder(BOARD).append(" WHERE true");
        List<Object> args=new ArrayList<>();
        args.add(viewer);
        if (q.mine()) { sql.append(" AND j.employer_id=?"); args.add(viewer); }
        if (!q.keyword().isEmpty()) {
            sql.append(" AND strpos(tb.job_search_key(j.title||' '||j.description||' '||j.skill_name),tb.job_search_key(?))>0");
            args.add(q.keyword());
        }
        if (!q.skill().isEmpty()) { sql.append(" AND j.skill_code=?"); args.add(q.skill()); }
        if (!q.mode().isEmpty()) { sql.append(" AND j.work_mode=?"); args.add(q.mode()); }
        // Người tìm việc chỉ cần biết còn nhận đơn không: đủ đơn, đã chọn người và chủ tự đóng đều là "Đã đóng".
        if (q.state().equals("CLOSED")) sql.append(" AND j.state IN ('CLOSED','FILLED','FULL')");
        else if (!q.state().equals("ALL")) { sql.append(" AND j.state=?"); args.add(q.state()); }
        sql.append(q.endingSoon() ? " ORDER BY j.deadline,j.id" : " ORDER BY j.posted_at DESC,j.id");
        args.add(limit);
        args.add(offset);
        return jdbc.query(sql+" LIMIT ? OFFSET ?",JOB,args.toArray());
    }
    /** Công thức haversine, đường kính Trái Đất 12742 km. Lọc theo vĩ độ trước (1 độ khoảng 111 km) để dùng được chỉ mục. */
    @Override public List<Near> nearby(UUID viewer, Job.Place from, int radiusKm, int limit) {
        double band=radiusKm/111.0;
        return jdbc.query("SELECT * FROM (SELECT b.*,"+"""
            12742*asin(least(1,sqrt(power(sin(radians(latitude-?)/2),2)
                +cos(radians(?))*cos(radians(latitude))*power(sin(radians(longitude-?)/2),2)))) AS km
            """+"FROM ("+BOARD+"""
            ) b WHERE state='OPEN' AND employer_id<>? AND latitude BETWEEN ?::numeric AND ?::numeric) found
            WHERE km<=? ORDER BY km,id LIMIT ?
            """,(r,n)->new Near(JOB.mapRow(r,n),r.getDouble("km")),from.latitude(),from.latitude(),from.longitude(),
                viewer,viewer,from.latitude()-band,from.latitude()+band,radiusKm,limit);
    }
    @Override public Usage usage(UUID actor) {
        return jdbc.queryForObject("""
            WITH d AS (SELECT date_trunc('day',statement_timestamp(),'Asia/Ho_Chi_Minh') AS start_at)
            SELECT (SELECT count(*) FROM tb.job_submission WHERE worker_id=? AND submitted_at>=start_at),
                   tb.job_daily_limit(),start_at + interval '24 hours' FROM d
            """,(r,n)-> new Usage(r.getInt(1),r.getInt(2),r.getTimestamp(3).toInstant()),actor);
    }
    @Override public Optional<Submission> submission(UUID id) {
        return jdbc.query(APPLICATIONS+" WHERE a.id=?",APPLICATION,id).stream().findFirst();
    }
    @Override public List<Submission> submissions(UUID job, UUID worker, int offset, int limit) {
        String clause=job==null ? " WHERE a.worker_id=?" : " WHERE a.job_id=?";
        String order=job==null ? "" : "(a.status='SUBMITTED') DESC,";
        return jdbc.query(APPLICATIONS+clause+" ORDER BY "+order+"a.submitted_at DESC,a.id LIMIT ? OFFSET ?",
                APPLICATION,job==null ? worker : job,limit,offset);
    }
    @Override public void updateStatus(UUID id, Submission.Status from, Submission.Status target) {
        int count=jdbc.update("UPDATE tb.job_submission SET status=? WHERE id=? AND status=?",target.name(),id,from.name());
        if (count!=1) throw conflict("ALREADY_DECIDED","Đơn không còn chờ xét.");
    }
    @Override public void rejectPending(UUID job) {
        jdbc.update("UPDATE tb.job_submission SET status='REJECTED' WHERE job_id=? AND status='SUBMITTED'",job);
    }
}
