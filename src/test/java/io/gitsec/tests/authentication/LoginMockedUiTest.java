package io.gitsec.tests.authentication;

import io.gitsec.automation.browser.NetworkStub;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.LoginPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Epic("Authentication")
@Feature("Mocked login client session")
public final class LoginMockedUiTest extends UiTestLifecycle {
    private static final String MOCK_EMAIL = "mock-e2e-user@gitsec.io";
    private static final String MOCK_PASSWORD = "MockPassword123!";

    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "critical", "ui", "external", "mocked"})
    public void successfulMockedLoginCreatesClientSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute mocked login UI tests.");
        }

        StepLogger.step("Login formu CAPTCHA test double ile açılıyor");
        LoginPage login = new LoginPage()
            .openWithCaptchaTestDouble()
            .fillCredentials(MOCK_EMAIL, MOCK_PASSWORD);

        String responseBody = """
            {
              "success": true,
              "errors": [],
              "message": "Process Successful.",
              "data": {
                "userId": 34,
                "tenantId": 37,
                "name": "Gitsec",
                "surName": "Test",
                "email": "mock-e2e-user@gitsec.io",
                "token": "mock-jwt-token",
                "refreshToken": "mock-refresh-token",
                "uniqueKey": null,
                "otpAuthenticationType": null
              }
            }
            """;

        StepLogger.step("Sign-in POST cevabı HTTP 200 olarak simüle ediliyor");
        try (NetworkStub stub = NetworkStub.jsonPost("*auth/signin*", 200, responseBody)) {
            login.forceSubmitForFailureTest();

            await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(stub.matchedPostCount()).isPositive());
            login.shouldHaveClientSessionFor(MOCK_EMAIL);

            StepLogger.pass("Mock login POST'u ve gs-auth istemci oturumu doğrulandı");
        }
    }
}
