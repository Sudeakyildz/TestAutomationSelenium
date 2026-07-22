package io.gitsec.tests.authentication;

import io.gitsec.automation.browser.NetworkResponseObserver;
import io.gitsec.automation.browser.NetworkStub;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.email.ImapEmailService;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.ForgotPasswordPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.annotations.Test;
import org.testng.SkipException;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@Epic("Authentication")
@Feature("Forgot password")
public final class ForgotPasswordUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "regression", "ui", "mocked"})
    public void forgotPasswordRequestDispatchesResetEmail() {
        StepLogger.step("Şifre sıfırlama ekranı açılıyor (/forgot-password)");
        ForgotPasswordPage page = new ForgotPasswordPage()
            .openWithCaptchaTestDouble();

        StepLogger.step("Sıfırlama e-posta adresi giriliyor: forgot-password-e2e@gitsec.io");
        page.fillEmail("forgot-password-e2e@gitsec.io");

        String body = "{\"success\":true,\"errors\":[]," +
            "\"message\":\"Password reset link sent successfully.\"}";
            
        StepLogger.step("Sıfırlama e-postası gönderme isteği tetikleniyor");
        try (NetworkStub stub = NetworkStub.jsonPost("*forgot-password*", 200, body)) {
            page.forceSubmit();
            await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(stub.matchedPostCount()).isPositive());
            
            StepLogger.pass("Şifre sıfırlama e-posta talebinin başarıyla gönderildiği doğrulandı");
        }
    }

    @Test(groups = {"critical", "regression", "ui", "external", "email"})
    public void forgotPasswordRequestIsDeliveredByEmail() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute real forgot-password email delivery.");
        }

        String email = environment.forgotPasswordEmail();
        StepLogger.step("Gerçek şifre sıfırlama akışı açılıyor ve e-posta adresi giriliyor");
        ForgotPasswordPage page = new ForgotPasswordPage()
            .openFrom(new io.gitsec.automation.ui.LoginPage())
            .fillEmail(email);
        Instant requestedAt = Instant.now();

        try (NetworkResponseObserver observer = NetworkResponseObserver.postContaining("forgot-password")) {
            StepLogger.step("Gerçek şifre sıfırlama isteği gönderiliyor");
            page.forceSubmit().shouldShowSuccess();
            NetworkResponseObserver.ResponseEvidence response = observer.awaitResponse(Duration.ofSeconds(30));
            assertThat(response.statusCode()).isEqualTo(200);
            StepLogger.pass("Şifre sıfırlama servisi HTTP 200 yanıtı verdi");
        }

        ImapEmailService.ResetEmail delivered = new ImapEmailService(
            environment.forgotPasswordMailHost(),
            environment.forgotPasswordMailPort(),
            environment.forgotPasswordMailUser(),
            environment.forgotPasswordMailPassword())
            .waitForResetEmail(Duration.ofMinutes(2), requestedAt, email);

        assertThat(delivered.subject()).matches("(?is).*(reset|password|şifre|sıfırla).*");
        assertThat(delivered.receivedAt()).isAfterOrEqualTo(requestedAt.minusSeconds(10));
        StepLogger.pass("Şifre sıfırlama talebi arayüz, HTTP yanıtı ve e-posta teslimiyle doğrulandı");
    }
}
