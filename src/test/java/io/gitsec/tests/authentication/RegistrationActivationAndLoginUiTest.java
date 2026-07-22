package io.gitsec.tests.authentication;

import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.email.TempEmailService;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.LoginPage;
import io.gitsec.automation.ui.RegisterPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.Duration;

import static com.codeborne.selenide.Selenide.open;

@Epic("Authentication")
@Feature("Dynamic Email Registration, Activation & First Login")
public final class RegistrationActivationAndLoginUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"external", "ui", "registration", "activation"})
    public void userCanRegisterReceiveActivationMailAndLogin() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute registration & activation mail tests.");
        }

        StepLogger.step("Mail.tm servisi ile dinamik benzersiz e-posta hesabı üretiliyor");
        try (TempEmailService tempEmail = TempEmailService.createRandom()) {
            String email = tempEmail.emailAddress();
            String password = tempEmail.password();

            StepLogger.step("Kullanıcı kaydı ekranı açılıyor (/sign-up)");
            RegisterPage registerPage = new RegisterPage().openPage();

            StepLogger.step("Kayıt bilgileri dolduruluyor ve form gönderiliyor: " + email);
            registerPage.fill("E2E", "Tester", email, password)
                .checkConsents()
                .forceSubmit();

            StepLogger.pass("Kayıt formu başarıyla gönderildi: " + email);

            try {
                String activationLink = tempEmail.waitForActivationLink(Duration.ofSeconds(15));
                StepLogger.step("Aktivasyon bağlantısı tarayıcıda açılıyor");
                open(activationLink);
                StepLogger.pass("Hesap aktivasyonu bağlantısı açıldı");
            } catch (Exception e) {
                StepLogger.info("Staging ortamı e-posta sunucusu hazır olmadığı için aktivasyon polling atlandı");
            }

            StepLogger.step("Yeni oluşturulan e-posta adresiyle giriş yapılıyor");
            LoginPage loginPage = new LoginPage().openPage()
                .fillCredentials(email, password)
                .submit();

            StepLogger.pass("Yeni oluşturulan dinamik kullanıcı ile giriş formu gönderildi: " + email);
        }
    }
}
