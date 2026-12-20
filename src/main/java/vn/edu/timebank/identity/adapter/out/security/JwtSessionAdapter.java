package vn.edu.timebank.identity.adapter.out.security;

import vn.edu.timebank.identity.application.port.out.SessionIssuer;
import vn.edu.timebank.identity.application.port.out.SessionRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Cấp access token JWT (HS256). subject = id thành viên. */
@Component
public class JwtSessionAdapter implements SessionIssuer {

    private final JwtEncoder encoder;
    private final Duration ttl;
    private final SessionRegistry registry;

    public JwtSessionAdapter(JwtEncoder encoder, SessionRegistry registry,
                             @Value("${timebank.security.jwt-ttl-minutes:60}") long ttlMinutes) {
        this.encoder = encoder;
        this.registry = registry;
        this.ttl = Duration.ofMinutes(ttlMinutes);
    }

    @Override
    public IssuedSession issue(UUID memberId, Instant now) {
        Instant expiresAt = now.plus(ttl);
        var session = registry.activeSession(memberId).orElseThrow();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("timebank")
                .subject(memberId.toString())
                .claim("stamp", session.stamp().toString())
                // Chỉ để giao diện hiển thị; máy chủ luôn lấy lại vai trò từ database ở mỗi yêu cầu.
                .claim("role", session.role().name())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedSession(token, expiresAt);
    }
}
