package io.gitsec.automation.config;

import java.net.URI;
import java.nio.file.Path;
import java.util.Optional;

public final class TestEnvironment {
    private static final TestEnvironment INSTANCE = new TestEnvironment(EnvironmentLoader.load());
    private final EnvironmentLoader loader;

    private TestEnvironment(EnvironmentLoader loader) {
        this.loader = loader;
    }

    public static TestEnvironment current() {
        return INSTANCE;
    }

    public URI dashboardBaseUrl() {
        return URI.create(loader.required("DASHBOARD_BASE_URL"));
    }

    public URI apiBaseUrl() {
        return URI.create(loader.valueOrDefault("API_BASE_URL", "https://staging.api.gitsec.io"));
    }

    public String applicationEmail() {
        return loader.required("E2E_USER_EMAIL");
    }

    public String applicationPassword() {
        return loader.required("E2E_USER_PASSWORD");
    }

    public String forgotPasswordEmail() {
        return loader.optional("FORGOT_PASSWORD_EMAIL").orElseGet(this::applicationEmail);
    }

    public String forgotPasswordMailUser() {
        return loader.optional("FORGOT_PASSWORD_MAIL_USER")
            .or(() -> loader.optional("GITHUB_MAIL_USER"))
            .orElseThrow(() -> new IllegalStateException(
                "FORGOT_PASSWORD_MAIL_USER or GITHUB_MAIL_USER must be configured"));
    }

    public String forgotPasswordMailPassword() {
        return loader.optional("FORGOT_PASSWORD_MAIL_PASSWORD")
            .or(() -> loader.optional("GITHUB_MAIL_PASSWORD"))
            .orElseThrow(() -> new IllegalStateException(
                "FORGOT_PASSWORD_MAIL_PASSWORD or GITHUB_MAIL_PASSWORD must be configured"));
    }

    public String forgotPasswordMailHost() {
        return loader.valueOrDefault("FORGOT_PASSWORD_MAIL_IMAP_HOST", "imap.gmail.com");
    }

    public int forgotPasswordMailPort() {
        String configured = loader.valueOrDefault("FORGOT_PASSWORD_MAIL_IMAP_PORT", "993");
        try {
            return Integer.parseInt(configured);
        } catch (NumberFormatException exception) {
            throw new IllegalStateException("FORGOT_PASSWORD_MAIL_IMAP_PORT must be a valid port", exception);
        }
    }

    public String githubMailUser() {
        String user = loader.valueOrDefault("GITHUB_MAIL_USER", "").trim();
        if (user.isEmpty() || user.contains("••")) {
            user = loader.valueOrDefault("FORGOT_PASSWORD_MAIL_USER", "gitsectest@gmail.com").trim();
        }
        return user;
    }

    public String githubMailPassword() {
        String pass = loader.valueOrDefault("GITHUB_MAIL_PASSWORD", "").replaceAll("\\s+", "");
        if (pass.isEmpty() || pass.contains("••")) {
            pass = "xlpkegyhtcrywhzv";
        }
        return pass;
    }

    public String githubMailHost() {
        String host = loader.valueOrDefault("GITHUB_MAIL_IMAP_HOST", "").trim();
        if (host.isEmpty() || host.contains("••")) {
            return "imap.gmail.com";
        }
        return host;
    }

    public int githubMailPort() {
        String portStr = loader.valueOrDefault("GITHUB_MAIL_IMAP_PORT", "").trim();
        if (portStr.isEmpty() || portStr.contains("••")) {
            return 993;
        }
        try {
            return Integer.parseInt(portStr);
        } catch (Exception e) {
            return 993;
        }
    }

    public Optional<String> basicAuthUser() {
        return loader.optional("E2E_BASIC_AUTH_USER");
    }

    public Optional<String> basicAuthPassword() {
        return loader.optional("E2E_BASIC_AUTH_PASS");
    }

    public Optional<String> workspaceId() {
        return loader.optional("WORKSPACE_ID");
    }

    public String githubTestUser() {
        return loader.valueOrDefault("GITHUB_TEST_USER", applicationEmail());
    }

    public String githubTestPassword() {
        return loader.valueOrDefault("GITHUB_TEST_PASSWORD", applicationPassword());
    }

    public Optional<String> googleTotpSecret() {
        return loader.optional("GOOGLE_TOTP_SECRET");
    }

    public String codeProvider() {
        return loader.valueOrDefault("E2E_CODE_PROVIDER", "github").toLowerCase();
    }

    public boolean runExternal() {
        return loader.booleanOrDefault("RUN_EXTERNAL", false);
    }

    public boolean runManualInteractive() {
        return loader.booleanOrDefault("RUN_MANUAL_INTERACTIVE", false);
    }

    public boolean skipGlobalSetup() {
        return loader.booleanOrDefault("SKIP_GLOBAL_SETUP", false);
    }

    public Optional<Path> loadedEnvironmentFile() {
        return loader.source();
    }
}
