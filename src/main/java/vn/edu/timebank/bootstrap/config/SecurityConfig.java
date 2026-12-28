package vn.edu.timebank.bootstrap.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import vn.edu.timebank.identity.application.port.out.SessionRegistry;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import java.util.ArrayList;
import java.util.Collection;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecretKey jwtSecretKey(@Value("${timebank.security.jwt-secret}") String secret) {
        byte[] bytes = secret.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < 32) {
            throw new IllegalStateException("JWT_SECRET phải dài tối thiểu 32 byte");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSecretKey) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(jwtSecretKey));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSecretKey, SessionRegistry sessions) {
        var signed = NimbusJwtDecoder.withSecretKey(jwtSecretKey).macAlgorithm(MacAlgorithm.HS256).build();
        signed.setJwtValidator(JwtValidators.createDefaultWithIssuer("timebank"));
        return token -> {
            var jwt = signed.decode(token);
            UUID memberId;
            try {
                memberId = UUID.fromString(jwt.getSubject());
            } catch (IllegalArgumentException | NullPointerException e) {
                throw new BadJwtException("Thiếu mã thành viên hợp lệ");
            }
            // Một truy vấn lấy cả dấu phiên và vai trò hiện tại của tài khoản đang hoạt động.
            var session = sessions.activeSession(memberId)
                    .filter(a -> a.stamp().toString().equals(jwt.getClaim("stamp"))).orElse(null);
            if (jwt.getExpiresAt() == null || !memberId.toString().equals(jwt.getSubject()) || session == null) {
                throw new BadJwtException("Phiên đăng nhập không còn hiệu lực");
            }
            // Vai trò lấy từ database, ghi đè claim "role" trong token: không tin dữ liệu phía client.
            return Jwt.withTokenValue(jwt.getTokenValue())
                    .headers(h -> h.putAll(jwt.getHeaders()))
                    .claims(c -> {
                        c.putAll(jwt.getClaims());
                        c.put("role", session.role().name());
                    }).build();
        };
    }

    /** ROLE_USER / ROLE_ADMIN từ claim "role" mà decoder vừa đối chiếu với database. */
    private static JwtAuthenticationConverter roleConverter() {
        var converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(jwt -> {
            Collection<GrantedAuthority> authorities = new ArrayList<>();
            String role = jwt.getClaimAsString("role");
            if (role != null) {
                authorities.add(new SimpleGrantedAuthority("ROLE_" + role));
            }
            return authorities;
        });
        return converter;
    }

    @Bean
    SecurityFilterChain chain(HttpSecurity http) throws Exception {
        // API stateless dùng Bearer JWT, không cookie => tắt CSRF là hợp lý.
        return http
                .csrf(csrf -> csrf.disable())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ERROR).permitAll()
                        // Trang tĩnh của giao diện (tải trước khi đăng nhập)
                        .requestMatchers(HttpMethod.GET,
                                "/", "/index.html", "/identity.js", "/identity.css",
                                "/notifications.js", "/notifications.css",
                                "/preview.js", "/navigation.js", "/credentials.js", "/credentials.css",
                                "/review.js", "/review.css", "/sharing.js", "/sharing.css", "/scheduling.js", "/scheduling.css",
                                "/disputes.js", "/disputes.css",
                                "/jobs.js", "/jobs.css", "/wallet.html", "/wallet.js", "/negotiation.js", "/escrow.js",
                                "/assistant.js", "/assistant.css", "/matching.js", "/matching.css", "/rewards.js",
                                "/ratings.js", "/ratings.css", "/clock.js", "/place.js", "/home.js", "/portfolio.js", "/display.js", "/member.css",
                                "/assets/**").permitAll()
                        // Danh mục kỹ năng cho biểu mẫu đăng ký
                        .requestMatchers(HttpMethod.GET, "/api/v1/skills").permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/password/forgot",
                                "/api/v1/auth/password/reset",
                                "/api/v1/auth/email/verify").permitAll()
                        // Đường đăng nhập tài khoản mẫu của bản demo bị đóng ở bản tích hợp
                        .requestMatchers("/api/chat/login").denyAll()
                        // Chỉ ADMIN: chưa đăng nhập => 401, USER => 403
                        .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/chat", "/api/chat/**", "/api/v1/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(roleConverter())))
                .build();
    }
}
