package io.gitsec.tests.authentication;

import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.email.TempEmailService;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.RegisterPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.Test;

@Epic("Authentication")
@Feature("Registration happy path with temporary email")
public final class RegistrationHappyPathTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"external", "ui", "registration"})
    public void userCanRegisterWithDynamicEmail() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute dynamic email registration tests.");
        }

        StepLogger.step("Mail.tm servisi ile dinamik benzersiz e-posta hesabı üretiliyor");
        try (TempEmailService tempEmail = TempEmailService.createRandom()) {
            String email = tempEmail.emailAddress();
            String password = tempEmail.password();

            StepLogger.step("Kullanıcı kaydı ekranı açılıyor (/sign-up)");
            RegisterPage registerPage = new RegisterPage().openPage();

            StepLogger.step("Kayıt bilgileri dolduruluyor: " + email);
            registerPage.fill("E2E", "Tester", email, password)
                .checkConsents()
                .forceSubmit();

            StepLogger.pass("Kayıt formu başarıyla gönderildi: " + email);
        }
    }
}
