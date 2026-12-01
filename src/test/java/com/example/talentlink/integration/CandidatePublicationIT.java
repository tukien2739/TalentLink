package com.example.talentlink.integration;

import java.io.IOException;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@ActiveProfiles("dev")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class CandidatePublicationIT {

    private static final Pattern CSRF = Pattern.compile("name=\"_csrf\" value=\"([^\"]+)\"");

    @Container
    static final MySQLContainer<?> MYSQL = new MySQLContainer<>("mysql:8.4");

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MYSQL::getJdbcUrl);
        registry.add("spring.datasource.username", MYSQL::getUsername);
        registry.add("spring.datasource.password", MYSQL::getPassword);
        registry.add("server.address", () -> "127.0.0.1");
    }

    @LocalServerPort int port;
    @Autowired JdbcClient jdbc;
    @Autowired PasswordEncoder passwordEncoder;

    @Test
    void registeredStudentCanPublishOnlyAfterAdminApproval() throws Exception {
        var student = browser();
        var admin = browser();
        var partner = browser();
        String name = "Ứng viên tích hợp " + UUID.randomUUID().toString().substring(0, 8);
        String email = UUID.randomUUID() + "@example.test";
        String password = UUID.randomUUID().toString();

        post(student, "/register", "/register", Map.of(
                "fullName", name, "email", email, "password", password, "passwordConfirmation", password));
        login(student, email, password);
        loginSeededRole(admin, "admin@talentlink.example");
        loginSeededRole(partner, "doitac01@talentlink.example");

        long profileId = jdbc.sql("""
                SELECT p.id FROM profiles p JOIN users u ON u.id = p.user_id WHERE u.email = :email
                """).param("email", email).query(Long.class).single();
        String result = "/partner/candidates?keyword=" + encode(name);
        assertEquals("PRIVATE", visibility(profileId));
        assertFalse(page(partner, result).contains(name));

        post(student, "/me/profile", "/me/profile", Map.of(
                "fullName", name, "birthDate", "2000-01-01", "phone", "0912345678",
                "summary", "Hồ sơ kiểm thử tích hợp", "desiredPosition", "Backend", "preferredLocation", "Hà Nội"));
        String education = "/me/profile/educations/new";
        post(student, education, education, Map.of(
                "institution", "Đại học mẫu", "fieldOfStudy", "CNTT", "startDate", "2021-09-01"));
        for (long skill : jdbc.sql("SELECT id FROM skills WHERE NOT hidden ORDER BY id LIMIT 3")
                .query(Long.class).list()) {
            post(student, "/me/profile", "/me/profile/skills",
                    Map.of("skillId", Long.toString(skill), "level", "3"));
        }
        post(student, "/me/profile", "/me/profile/submit", Map.of());
        assertEquals("PENDING", visibility(profileId));
        assertFalse(page(partner, result).contains(name));

        String review = "/admin/reviews/" + profileId;
        assertTrue(page(admin, review).contains(name));
        post(admin, review, review, Map.of("decision", "APPROVED"));
        assertEquals("PUBLIC", visibility(profileId));
        assertEquals(1L, jdbc.sql("""
                SELECT COUNT(*) FROM profile_reviews r JOIN users u ON u.id = r.reviewer_user_id
                WHERE r.profile_id = :id AND r.decision = 'APPROVED' AND u.role = 'ADMIN'
                """).param("id", profileId).query(Long.class).single());
        String publicPage = page(partner, result);
        assertTrue(publicPage.contains(name));
        assertFalse(publicPage.contains(email));
        assertFalse(publicPage.contains("0912345678"));
    }

    private String visibility(long id) {
        return jdbc.sql("SELECT visibility FROM profiles WHERE id = :id").param("id", id).query(String.class).single();
    }

    private void loginSeededRole(HttpClient client, String email) throws Exception {
        String password = UUID.randomUUID().toString();
        int changed = jdbc.sql("UPDATE users SET password_hash = :hash WHERE email = :email")
                .param("hash", passwordEncoder.encode(password)).param("email", email).update();
        assertEquals(1, changed);
        login(client, email, password);
    }

    private void login(HttpClient client, String email, String password) throws Exception {
        post(client, "/login", "/login", Map.of("email", email, "password", password));
    }

    private static HttpClient browser() {
        return HttpClient.newBuilder().cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .connectTimeout(Duration.ofSeconds(10)).build();
    }

    private String page(HttpClient client, String path) throws IOException, InterruptedException {
        var response = client.send(request(path).GET().build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(200, response.statusCode(), path);
        return response.body();
    }

    private void post(HttpClient client, String form, String path, Map<String, String> params)
            throws IOException, InterruptedException {
        var csrf = CSRF.matcher(page(client, form));
        assertTrue(csrf.find(), form);
        String fields = params.entrySet().stream().map(entry -> encode(entry.getKey()) + "=" + encode(entry.getValue()))
                .collect(Collectors.joining("&"));
        var response = client.send(request(path).header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(fields + "&_csrf=" + encode(csrf.group(1)))).build(),
                HttpResponse.BodyHandlers.discarding());
        assertEquals(302, response.statusCode(), path);
        assertFalse(response.headers().firstValue("Location").orElseThrow().contains("error"), path);
    }

    private HttpRequest.Builder request(String path) {
        return HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path)).timeout(Duration.ofSeconds(15));
    }

    private static String encode(String text) {
        return URLEncoder.encode(text, StandardCharsets.UTF_8);
    }
}
