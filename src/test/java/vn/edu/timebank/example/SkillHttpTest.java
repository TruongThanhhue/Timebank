package vn.edu.timebank.example;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import vn.edu.timebank.TimeBankApplication;

import static org.junit.jupiter.api.Assertions.*;

class SkillHttpTest {
    private static final HttpClient HTTP = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5)).build();

    @Test
    void sampleRouteIsAbsentWithoutAnExampleProfile() throws Exception {
        try (var app = start("test")) {
            assertEquals(404, get(app, "java").statusCode());
        }
    }

    @Test
    void memoryExampleExposesTheHttpContract() throws Exception {
        try (var app = start("example")) {
            verifyContract(app, "Java");
        }
    }

    @Test
    @EnabledIfSystemProperty(named = "timebank.test.postgres", matches = "true")
    void postgresExampleUsesTheDatabaseWhenRequested() throws Exception {
        try (var app = start("example-postgres")) {
            verifyContract(app, "Java (PostgreSQL)");
        }
    }

    private void verifyContract(ServletWebServerApplicationContext app, String expectedLabel)
            throws Exception {
        var response = get(app, "JAVA");
        assertEquals(200, response.statusCode(), response.body());
        var body = app.getBean(ObjectMapper.class).readTree(response.body());
        assertEquals("java", body.path("code").asText());
        assertEquals(expectedLabel, body.path("label").asText());
        assertEquals(404, get(app, "absent-example-skill").statusCode());
        assertEquals(400, get(app, "123").statusCode());
    }

    private String bearerToken(ServletWebServerApplicationContext app) {
        var now = java.time.Instant.now();
        var claims = org.springframework.security.oauth2.jwt.JwtClaimsSet.builder()
                .subject("skill-http-test")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .build();
        var header = org.springframework.security.oauth2.jwt.JwsHeader
                .with(org.springframework.security.oauth2.jose.jws.MacAlgorithm.HS256).build();
        return app.getBean(org.springframework.security.oauth2.jwt.JwtEncoder.class)
                .encode(org.springframework.security.oauth2.jwt.JwtEncoderParameters.from(header, claims))
                .getTokenValue();
    }

    private ServletWebServerApplicationContext start(String profile) {
        return (ServletWebServerApplicationContext) new SpringApplicationBuilder(TimeBankApplication.class)
                .run("--spring.profiles.active=" + profile, "--server.port=0", "--server.address=127.0.0.1");
    }

    private HttpResponse<String> get(ServletWebServerApplicationContext app, String code)
            throws IOException, InterruptedException {
        var uri = URI.create("http://127.0.0.1:" + app.getWebServer().getPort()
                + "/api/v1/examples/skills/" + code);
        var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(10)).GET().header("Authorization", "Bearer " + bearerToken(app)).build();
        return HTTP.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
