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
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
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
            if (jwt.getExpiresAt() == null || !memberId.toString().equals(jwt.getSubject())
                    || sessions.activeStamp(memberId).map(UUID::toString)
                            .filter(s -> s.equals(jwt.getClaim("stamp"))).isEmpty()) {
                throw new BadJwtException("Phiên đăng nhập không còn hiệu lực");
            }
            return jwt;
        };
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
                                "/preview.js", "/navigation.js", "/assets/**").permitAll()
                        .requestMatchers(HttpMethod.POST,
                                "/api/v1/auth/register",
                                "/api/v1/auth/login",
                                "/api/v1/auth/password/forgot",
                                "/api/v1/auth/password/reset").permitAll()
                        // Đường đăng nhập tài khoản mẫu của bản demo bị đóng ở bản tích hợp
                        .requestMatchers("/api/chat/login").denyAll()
                        .requestMatchers("/api/chat", "/api/chat/**", "/api/v1/**").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(Customizer.withDefaults()))
                .build();
    }
}
