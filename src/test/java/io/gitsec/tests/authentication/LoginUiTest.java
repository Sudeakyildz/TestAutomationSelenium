package io.gitsec.tests.authentication;

import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.LoginPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.time.Duration;

@Epic("Authentication")
@Feature("Interactive login")
public final class LoginUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"manual-interactive", "external", "ui"}, timeOut = 600_000)
    public void userCanSignInAfterCompletingCaptcha() {
        if (!environment.runManualInteractive()) {
            throw new SkipException("Set RUN_MANUAL_INTERACTIVE=true for the headed CAPTCHA flow.");
        }

        LoginPage login = new LoginPage().openPage();
        login.waitForManualCaptcha(Duration.ofMinutes(10))
            .fillCredentials(environment.applicationEmail(), environment.applicationPassword())
            .waitForManualCaptcha(Duration.ofMinutes(10))
            .submit();

        new DashboardPage().shouldBeLoaded(environment);
    }

    @Test(groups = {"smoke", "ui", "external"})
    public void emptyFormKeepsSubmitDisabled() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute real UI smoke tests.");
        }
        new LoginPage().openPage().shouldHaveDisabledSubmit();
    }

    @DataProvider(name = "invalidCredentials")
    public Object[][] invalidCredentials() {
        return new Object[][] {
            {"invalid-email-format", "ValidPassword123!"},
            {"a".repeat(250) + "@example.com", "123"}
        };
    }

    @Test(
        groups = {"regression", "ui", "external", "validation"},
        dataProvider = "invalidCredentials")
    public void invalidCredentialsKeepSubmitDisabled(String email, String password) {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute real UI validation tests.");
        }
        new LoginPage().openPage()
            .fillCredentials(email, password)
            .shouldHaveDisabledSubmit();
    }
}
