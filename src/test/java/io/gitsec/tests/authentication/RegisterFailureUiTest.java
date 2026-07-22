package io.gitsec.tests.authentication;

import io.gitsec.automation.browser.NetworkStub;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.RegisterPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Epic("Authentication")
@Feature("Registration server failures")
public final class RegisterFailureUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @DataProvider(name = "registrationServerFailures")
    public Object[][] registrationServerFailures() {
        return new Object[][] {
            {429, "Too many requests. Please try again later.",
                "(?i).*(too many|try again|rate|limit|çok fazla|hata|error).*"},
            {500, "Internal Server Error",
                "(?i).*(internal|server|500|failed|hata|error).*"}
        };
    }

    @Test(
        groups = {"regression", "ui", "external", "mocked", "registration"},
        dataProvider = "registrationServerFailures")
    public void registrationFailureIsShownWithoutLockingForm(
        int statusCode, String message, String expectedMessagePattern) {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute mocked registration UI tests.");
        }

        StepLogger.step("Kayıt formu CAPTCHA test double ile açılıyor");
        RegisterPage page = new RegisterPage()
            .openWithCaptchaTestDouble()
            .fill("Edge", "Tester", "edge-registration-" + statusCode + "@gitsec.io",
                "ValidPassword123!")
            .checkConsents();

        String body = "{\"success\":false,\"errors\":[],\"message\":\"" + message + "\"}";
        StepLogger.step("Registration POST cevabı HTTP " + statusCode + " olarak simüle ediliyor");
        try (NetworkStub stub = NetworkStub.jsonPost("*auth/signup*", statusCode, body)) {
            page.forceSubmit();
            await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(stub.matchedPostCount()).isPositive());

            page.shouldShowError(expectedMessagePattern)
                .shouldRemainEditableAfterFailure();
            StepLogger.pass("HTTP " + statusCode + " sonrasında hata mesajı ve kullanılabilir form doğrulandı");
        }
    }
}
