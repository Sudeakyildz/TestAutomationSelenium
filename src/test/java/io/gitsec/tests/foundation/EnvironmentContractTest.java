package io.gitsec.tests.foundation;

import io.gitsec.automation.config.TestEnvironment;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

public final class EnvironmentContractTest {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"foundation", "smoke"})
    public void existingPlaywrightEnvironmentCanBeLoadedWithoutExposingSecrets() {
        assertThat(environment.loadedEnvironmentFile())
            .as("A .env source must be discoverable")
            .isPresent();
        assertThat(environment.dashboardBaseUrl()).hasScheme("https");
        assertThat(environment.apiBaseUrl()).hasScheme("https");
        assertThat(environment.applicationEmail()).contains("@");
        assertThat(environment.applicationPassword()).isNotBlank();
        assertThat(environment.codeProvider()).isIn("github", "bitbucket");
    }
}

