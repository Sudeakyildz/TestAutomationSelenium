package io.gitsec.tests.authentication;

import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.RegisterPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.Duration;

@Epic("Authentication")
@Feature("Duplicate registration")
public final class DuplicateRegistrationUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"manual-interactive", "external", "ui", "registration"}, timeOut = 600_000)
    public void existingEmailIsRejected() {
        if (!environment.runExternal() || !environment.runManualInteractive()) {
            throw new SkipException(
                "Set RUN_EXTERNAL=true and RUN_MANUAL_INTERACTIVE=true for duplicate registration.");
        }

        StepLogger.step("Kayıt formu mevcut test kullanıcısının e-postasıyla dolduruluyor");
        RegisterPage page = new RegisterPage()
            .openPage()
            .fill("Duplicate", "TestUser", environment.applicationEmail(), "Password123!")
            .checkConsents()
            .waitForManualCaptcha(Duration.ofMinutes(10));

        StepLogger.step("Kayıt formu gönderiliyor ve duplicate-account sonucu bekleniyor");
        page.forceSubmit()
            .shouldShowError("(?i).*(exists|already|registered|in use|kayıtlı|kullanımda|credentials).*")
            .shouldRemainEditableAfterFailure();

        StepLogger.pass("Mevcut e-posta ile ikinci kayıt işleminin reddedildiği doğrulandı");
    }
}
