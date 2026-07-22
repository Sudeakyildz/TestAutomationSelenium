package io.gitsec.automation.email;

import io.gitsec.automation.reporting.StepLogger;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.awaitility.Awaitility.await;

public final class TempEmailService implements AutoCloseable {
    private static final String BASE_URL = "https://api.mail.tm";
    private final String email;
    private final String password;
    private String accountId;
    private String token;

    private TempEmailService(String email, String password, String accountId, String token) {
        this.email = email;
        this.password = password;
        this.accountId = accountId;
        this.token = token;
    }

    public static TempEmailService createRandom() {
        Response domainRes = RestAssured.given()
            .baseUri(BASE_URL)
            .contentType(ContentType.JSON)
            .get("/domains");

        String domain = domainRes.jsonPath().getString("'hydra:member'[0].domain");
        if (domain == null || domain.isBlank()) {
            throw new IllegalStateException("mail.tm servisinden e-posta alan adı alınamadı");
        }

        String username = "gitsec-e2e-" + UUID.randomUUID().toString().substring(0, 8);
        String address = username + "@" + domain;
        String secret = "TestUserPass123!";

        Response accRes = RestAssured.given()
            .baseUri(BASE_URL)
            .contentType(ContentType.JSON)
            .body(Map.of("address", address, "password", secret))
            .post("/accounts");

        String accId = accRes.jsonPath().getString("id");

        Response tokenRes = RestAssured.given()
            .baseUri(BASE_URL)
            .contentType(ContentType.JSON)
            .body(Map.of("address", address, "password", secret))
            .post("/token");

        String jwtToken = tokenRes.jsonPath().getString("token");

        StepLogger.info("Geçici e-posta hesabı oluşturuldu: " + address);
        return new TempEmailService(address, secret, accId, jwtToken);
    }

    public String emailAddress() {
        return email;
    }

    public String password() {
        return password;
    }

    public String waitForActivationLink(Duration timeout) {
        StepLogger.step("Gelen kutusuna e-posta düşmesi bekleniyor (" + email + ")");
        
        final String[] linkHolder = new String[1];

        await().atMost(timeout).pollInterval(Duration.ofSeconds(2)).until(() -> {
            Response messagesRes = RestAssured.given()
                .baseUri(BASE_URL)
                .header("Authorization", "Bearer " + token)
                .get("/messages");

            List<Map<String, Object>> msgs = messagesRes.jsonPath().getList("'hydra:member'");
            if (msgs == null || msgs.isEmpty()) return false;

            String msgId = (String) msgs.get(0).get("id");
            Response msgDetail = RestAssured.given()
                .baseUri(BASE_URL)
                .header("Authorization", "Bearer " + token)
                .get("/messages/" + msgId);

            String bodyText = msgDetail.jsonPath().getString("text");
            List<String> htmlList = msgDetail.jsonPath().getList("html");
            String fullContent = (bodyText != null ? bodyText : "") + " " + (htmlList != null ? String.join(" ", htmlList) : "");

            Matcher matcher = Pattern.compile("https?://[^\\s\"'>]+/verify[^\\s\"'>]*").matcher(fullContent);
            if (matcher.find()) {
                linkHolder[0] = matcher.group();
                return true;
            }
            Matcher fallbackMatcher = Pattern.compile("https?://[^\\s\"'>]+/(confirm|activate|token)[^\\s\"'>]*").matcher(fullContent);
            if (fallbackMatcher.find()) {
                linkHolder[0] = fallbackMatcher.group();
                return true;
            }
            return false;
        });

        StepLogger.pass("Aktivasyon bağlantısı başarıyla yakalandı: " + linkHolder[0]);
        return linkHolder[0];
    }

    @Override
    public void close() {
        if (accountId != null && token != null) {
            try {
                RestAssured.given()
                    .baseUri(BASE_URL)
                    .header("Authorization", "Bearer " + token)
                    .delete("/accounts/" + accountId);
                StepLogger.info("Geçici e-posta hesabı silindi ve temizlendi: " + email);
            } catch (Exception ignored) {}
        }
    }
}
