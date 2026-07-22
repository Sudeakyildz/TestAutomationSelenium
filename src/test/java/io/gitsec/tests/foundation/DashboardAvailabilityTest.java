package io.gitsec.tests.foundation;

import io.gitsec.automation.api.GitSecApi;
import io.gitsec.automation.config.TestEnvironment;
import org.testng.SkipException;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

public final class DashboardAvailabilityTest {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "api", "external"})
    public void apiEndpointIsReachable() {
        if (!environment.runExternal()) {
            throw new SkipException("External checks are disabled. Set RUN_EXTERNAL=true to enable them.");
        }
        int status = new GitSecApi(environment).get("/").statusCode();
        assertThat(status).as("API root status").isBetween(200, 499);
    }
}

