package io.gitsec.automation.data;

import io.gitsec.automation.reporting.StepLogger;

import java.util.UUID;

public final class TestDataFactory {
    public static String uniqueEmail() {
        String uuid = UUID.randomUUID().toString().substring(0, 8);
        long threadId = Thread.currentThread().threadId();
        String email = "gitsec-e2e-t" + threadId + "-" + uuid + "@gitsec.io";
        StepLogger.info("Worker-safe benzersiz test e-postası üretildi: " + email);
        return email;
    }

    public static String uniqueWorkspaceName() {
        String uuid = UUID.randomUUID().toString().substring(0, 6);
        return "E2E Workspace " + uuid;
    }

    public static String defaultPassword() {
        return "TestUserPass123!";
    }
}
