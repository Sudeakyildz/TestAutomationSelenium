package io.gitsec.tests.authentication;

import io.gitsec.automation.browser.NetworkStub;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.LoginPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import org.openqa.selenium.devtools.v150.network.model.ErrorReason;

@Epic("Authentication")
@Feature("Login server failures")
public final class LoginFailureUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @DataProvider(name = "automatedServerFailures")
    public Object[][] automatedServerFailures() {
        return new Object[][] {
            {500, "Internal Database Error during login authentication", "(?i).*(internal|failed|error|hata).*"}
        };
    }

    @Test(
        groups = {"known-defect", "regression", "ui", "external", "mocked"},
        dataProvider = "automatedServerFailures")
    public void serverFailureIsShownWithoutLockingLoginForm(
        int statusCode, String message, String expectedMessagePattern) {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute mocked UI tests.");
        }
        if (!Boolean.getBoolean("run.known.defects")) {
            throw new SkipException("Known application defect: mocked server failures do not reliably render " +
                "a user-visible alert. Run with -Drun.known.defects=true after the product fix.");
        }

        LoginPage login = new LoginPage().openPage().installCaptchaTestDouble();
        String body = "{\"success\":false,\"message\":\"" + message + "\"}";
        try (NetworkStub ignored = NetworkStub.jsonPost("*auth/signin*", statusCode, body)) {
            login.fillCredentials("e2e-server-failure@gitsec.io", "SomePassword123!")
                .forceSubmitForFailureTest()
                .shouldShowError(expectedMessagePattern)
                .shouldRemainEditableAfterFailure();
        }
    }

    @Test(groups = {"known-defect", "regression", "ui", "external", "mocked"})
    public void rateLimitFailureIsShownWithoutLockingLoginForm() {
        if (!Boolean.getBoolean("run.known.defects")) {
            throw new SkipException(
                "Known application defect: the current UI does not render an alert for mocked HTTP 429. " +
                    "Run with -Drun.known.defects=true after the product fix.");
        }
        serverFailureIsShownWithoutLockingLoginForm(
            429,
            "Too many login attempts. Please try again after 60 seconds.",
            "(?i).*(too many|attempts|limit|çok fazla|deneme).*");
    }

    @Test(groups = {"known-defect", "regression", "ui", "external", "mocked"})
    public void networkFailureIsShownWithoutLockingLoginForm() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute mocked UI tests.");
        }
        if (!Boolean.getBoolean("run.known.defects")) {
            throw new SkipException(
                "Known application defect: the current UI does not render an alert after a failed login request. " +
                    "Run with -Drun.known.defects=true after the product fix.");
        }

        LoginPage login = new LoginPage().openPage().installCaptchaTestDouble();
        try (NetworkStub ignored = NetworkStub.failPost("*auth/signin*", ErrorReason.FAILED)) {
            login.fillCredentials("e2e-network-failure@gitsec.io", "WrongPassword123!")
                .forceSubmitForFailureTest()
                .shouldShowError("(?i).*(failed|error|hata|fetch|network).*")
                .shouldRemainEditableAfterFailure();
        }
    }
}
