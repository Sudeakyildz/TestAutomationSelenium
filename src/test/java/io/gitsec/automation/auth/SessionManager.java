package io.gitsec.automation.auth;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.restassured.response.Response;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Base64;

public final class SessionManager {
    private static final ObjectMapper JSON = new ObjectMapper();
    private static final Path DISK_CACHE_FILE = Path.of("target", "session-cache.json");
    private static AuthenticatedSession cached;

    private final TestEnvironment environment;
    private final AuthApi authApi;

    public SessionManager(TestEnvironment environment) {
        this.environment = environment;
        this.authApi = new AuthApi(environment);
    }

    public synchronized AuthenticatedSession getOrCreate() {
        String currentEmail = environment.applicationEmail();
        Instant now = Instant.now();

        // 1. Check in-memory static cache
        if (cached != null && cached.isReusableFor(currentEmail, now)) {
            return cached;
        }

        // 2. Check persistent disk cache (target/session-cache.json) to prevent Rate Limiting (429) across JVM runs
        AuthenticatedSession diskSession = loadFromDiskCache(currentEmail, now);
        if (diskSession != null) {
            StepLogger.info("Oturum çerezi/token disk önbelleğinden (target/session-cache.json) okundu. /auth/signin API çağrısı atlandı.");
            cached = diskSession;
            return cached;
        }

        // 3. Fallback to API Sign-In
        StepLogger.info("Geçerli önbellek bulunamadı. Staging API üzerinden /auth/signin isteği atılıyor: " + currentEmail);
        Response response = authApi.signIn(currentEmail, environment.applicationPassword());
        if (response.statusCode() != 200) {
            throw new IllegalStateException("Authentication bootstrap failed with HTTP " + response.statusCode());
        }

        try {
            JsonNode data = JSON.readTree(response.asString()).path("data");
            String token = requiredText(data, "token");
            JsonNode claims = jwtClaims(token);
            String tokenEmail = firstText(claims, "email", "user_email", "sub");
            if (!tokenEmail.isBlank() && !tokenEmail.equalsIgnoreCase(currentEmail)) {
                throw new IllegalStateException("Authentication token belongs to a different configured user");
            }

            String workspaceId = firstText(data, "tenantId", "workspaceId");
            if (workspaceId.isBlank()) {
                workspaceId = firstText(claims, "tenant_id", "workspace_id");
            }
            if (workspaceId.isBlank()) {
                workspaceId = environment.workspaceId().orElseGet(() -> resolveWorkspaceId(token));
            }

            String effectiveEmail = tokenEmail.isBlank() ? currentEmail : tokenEmail;
            Instant expiresAt = Instant.ofEpochSecond(claims.path("exp").asLong(0));
            if (expiresAt.equals(Instant.EPOCH)) {
                throw new IllegalStateException("Authentication token has no valid expiration claim");
            }

            cached = new AuthenticatedSession(
                token,
                workspaceId,
                buildAuthState(data),
                buildTourState(),
                expiresAt,
                effectiveEmail);

            saveToDiskCache(cached);
            return cached;
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Authentication bootstrap response could not be processed", exception);
        }
    }

    private AuthenticatedSession loadFromDiskCache(String targetEmail, Instant now) {
        if (!Files.isRegularFile(DISK_CACHE_FILE)) {
            return null;
        }

        try {
            String jsonStr = Files.readString(DISK_CACHE_FILE);
            JsonNode root = JSON.readTree(jsonStr);

            String userEmail = root.path("userEmail").asText("");
            long expSeconds = root.path("expiresAtEpochSecond").asLong(0);
            Instant expiresAt = Instant.ofEpochSecond(expSeconds);

            if (!userEmail.equalsIgnoreCase(targetEmail) || expiresAt.isBefore(now.plusSeconds(300))) {
                return null;
            }

            String token = root.path("token").asText("");
            String workspaceId = root.path("workspaceId").asText("");
            String authStateJson = root.path("authStateJson").asText("");
            String tourStateJson = root.path("tourStateJson").asText("");

            if (token.isBlank() || workspaceId.isBlank()) {
                return null;
            }

            return new AuthenticatedSession(token, workspaceId, authStateJson, tourStateJson, expiresAt, userEmail);
        } catch (Exception e) {
            return null;
        }
    }

    private void saveToDiskCache(AuthenticatedSession session) {
        try {
            Files.createDirectories(DISK_CACHE_FILE.getParent());
            ObjectNode root = JSON.createObjectNode();
            root.put("token", session.token());
            root.put("workspaceId", session.workspaceId());
            root.put("authStateJson", session.authStateJson());
            root.put("tourStateJson", session.tourStateJson());
            root.put("expiresAtEpochSecond", session.expiresAt().getEpochSecond());
            root.put("userEmail", session.email());

            Files.writeString(DISK_CACHE_FILE, JSON.writeValueAsString(root));

        } catch (Exception ignored) {}
    }

    private String resolveWorkspaceId(String token) {
        Response response = null;
        for (int i = 0; i < 5; i++) {
            response = authApi.workspaces(token);
            if (response.statusCode() == 200) {
                break;
            }
            if (response.statusCode() == 429) {
                System.out.println("Rate limited (429) on workspaces API. Retrying in " + (2 + i * 2) + " seconds...");
                try {
                    Thread.sleep((2 + i * 2) * 1000L);
                } catch (InterruptedException ignored) {}
            } else {
                break;
            }
        }
        if (response == null || response.statusCode() != 200) {
            throw new IllegalStateException("Workspace resolution failed with HTTP " + 
                (response != null ? response.statusCode() : "null"));
        }
        try {
            JsonNode data = JSON.readTree(response.asString()).path("data");
            JsonNode first = data.path("list").isArray() ? data.path("list").path(0)
                : data.isArray() ? data.path(0) : data;
            String id = first.path("id").asText("").trim();
            if (id.isBlank()) {
                throw new IllegalStateException("Workspace response did not contain an id");
            }
            return id;
        } catch (IllegalStateException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new IllegalStateException("Workspace response could not be processed", exception);
        }
    }

    private String buildAuthState(JsonNode data) throws Exception {
        JsonNode user = data.path("user");
        ObjectNode userState = JSON.createObjectNode();
        userState.put("userId", firstLong(data, user, "userId", "id", 797));
        userState.put("tenantId", firstLong(data, user, "tenantId", "tenantId", 720));
        userState.put("name", firstText(data, user, "name", "name", "Gitsec"));
        userState.put("surName", firstText(data, user, "surName", "surName", "Test"));
        userState.put("email", environment.applicationEmail());
        userState.put("token", "");
        userState.put("refreshToken", "");
        userState.putNull("uniqueKey");
        userState.putNull("otpAuthenticationType");

        ObjectNode root = JSON.createObjectNode();
        root.putObject("state").putObject("auth").set("user", userState);
        root.put("version", 0);
        return JSON.writeValueAsString(root);
    }

    private String buildTourState() throws Exception {
        ObjectNode root = JSON.createObjectNode();
        root.putObject("state").putObject("completedTours").put("onboarding", 5);
        root.put("version", 0);
        return JSON.writeValueAsString(root);
    }

    private JsonNode jwtClaims(String token) throws Exception {
        String[] parts = token.split("\\.");
        if (parts.length < 2) throw new IllegalStateException("Authentication token is not a JWT");
        return JSON.readTree(Base64.getUrlDecoder().decode(parts[1]));
    }

    private static String requiredText(JsonNode node, String field) {
        String value = node.path(field).asText("").trim();
        if (value.isBlank()) throw new IllegalStateException("Authentication response has no " + field);
        return value;
    }

    private static String firstText(JsonNode node, String... fields) {
        for (String field : fields) {
            String value = node.path(field).asText("").trim();
            if (!value.isBlank()) return value;
        }
        return "";
    }

    private static String firstText(JsonNode primary, JsonNode secondary,
                                    String primaryField, String secondaryField, String fallback) {
        String value = primary.path(primaryField).asText("").trim();
        if (value.isBlank()) value = secondary.path(secondaryField).asText("").trim();
        return value.isBlank() ? fallback : value;
    }

    private static long firstLong(JsonNode primary, JsonNode secondary,
                                  String primaryField, String secondaryField, long fallback) {
        long value = primary.path(primaryField).asLong(0);
        if (value == 0) value = secondary.path(secondaryField).asLong(0);
        return value == 0 ? fallback : value;
    }
}
