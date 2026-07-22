package io.gitsec.automation.auth;

import java.time.Instant;

public record AuthenticatedSession(
    String token,
    String workspaceId,
    String authStateJson,
    String tourStateJson,
    Instant expiresAt,
    String email
) {
    public boolean isReusableFor(String expectedEmail, Instant now) {
        return email.equalsIgnoreCase(expectedEmail)
            && expiresAt.isAfter(now.plusSeconds(300));
    }
}
