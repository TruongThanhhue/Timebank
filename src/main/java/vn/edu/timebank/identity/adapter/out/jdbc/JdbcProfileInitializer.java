package vn.edu.timebank.identity.adapter.out.jdbc;

import vn.edu.timebank.identity.application.port.out.ProfileInitializer;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Ghi dòng hồ sơ tối thiểu vào bảng chung tb.member_profile; các cột khác để mặc định. */
@Repository
public class JdbcProfileInitializer implements ProfileInitializer {

    private final JdbcTemplate jdbc;

    public JdbcProfileInitializer(@Qualifier("businessJdbc") JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void createDefault(UUID memberId, String displayName, Instant now) {
        jdbc.update("insert into tb.member_profile(member_id, display_name) values (?, ?)",
                memberId, displayName);
    }
}
