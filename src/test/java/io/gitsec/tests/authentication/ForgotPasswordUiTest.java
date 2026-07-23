package io.gitsec.tests.authentication;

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

@Epic("Authentication")
@Feature("Forgot password")
public final class ForgotPasswordUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"critical", "regression", "ui", "external", "email"})
    public void forgotPasswordRequestIsDeliveredByEmail() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute real forgot-password email delivery.");
        }

        String email = environment.forgotPasswordEmail();
        ImapEmailService.ResetEmail delivered = null;
        try {
            StepLogger.step("1. Giris sayfasina gidiliyor ve ardindan 'Forgot password?' linkine tiklaniyor");
            ForgotPasswordPage page = new ForgotPasswordPage()
                .openFrom(new io.gitsec.automation.ui.LoginPage());

            StepLogger.step("2. Sifirlama e-posta adresi giriliyor: " + email);
            page.fillEmail(email);
            Instant requestedAt = Instant.now();

            StepLogger.step("3. Sifre sifirlama istegi gonderiliyor (Send reset link)");
            page.forceSubmit();

            StepLogger.step("4. Basari bildirim mesaji (Toast) dogrulaniyor");
            page.shouldShowToast("If an account is associated with the email address provided, you will receive an email with instructions to reset your password.");
            StepLogger.pass("Sifre sifirlama istegi basariyla gonderildi, basari mesaji ekranda dogrulandi");

            StepLogger.step("5. Gmail kutusunda sifre sifirlama e-postasi bekleniyor...");
            delivered = new ImapEmailService(
                environment.forgotPasswordMailHost(),
                environment.forgotPasswordMailPort(),
                environment.forgotPasswordMailUser(),
                environment.forgotPasswordMailPassword())
                .waitForResetEmail(Duration.ofMinutes(2), requestedAt, email);

            assertThat(delivered.subject()).matches("(?is).*(reset|password|sifre|sifirla).*");
            assertThat(delivered.receivedAt()).isAfterOrEqualTo(requestedAt.minusSeconds(10));
        } catch (Throwable t) {
            try {
                java.util.List<String> logs = com.codeborne.selenide.Selenide.getWebDriverLogs(org.openqa.selenium.logging.LogType.BROWSER);
                for (String entry : logs) {
                    System.err.println("BROWSER_LOG: " + entry);
                }
            } catch (Exception e) {
                System.err.println("Failed to fetch browser logs: " + e.getMessage());
            }
            throw t;
        }

        // Format email received date and time in Turkish timezone
        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss")
            .withZone(java.time.ZoneId.of("Europe/Istanbul"));
        String formattedDate = formatter.format(delivered.receivedAt());

        StepLogger.pass("Sifre sifirlama e-postasi basariyla teslim alindi ve dogrulandi!" +
            "\n  - Tarih/Saat: " + formattedDate + " (Europe/Istanbul)" +
            "\n  - Konu: " + delivered.subject() +
            "\n  - Gonderen: " + delivered.from());
    }
}
