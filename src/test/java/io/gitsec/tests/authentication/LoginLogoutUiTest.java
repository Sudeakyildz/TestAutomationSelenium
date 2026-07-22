package io.gitsec.tests.authentication;

import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.LoginPage;
import io.gitsec.automation.ui.LogoutPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.Duration;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.sleep;

@Epic("Authentication")
@Feature("Login and Logout UI Flow")
public final class LoginLogoutUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external"})
    public void testLoginLogoutUiFlow() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute real UI flow tests.");
        }

        StepLogger.step("1. Sign-in sayfasına gidiliyor (Basic Auth otomatik işlenecektir)");
        LoginPage login = new LoginPage().openWithCaptchaTestDouble();

        StepLogger.step("2. E-posta ve şifre giriliyor");
        login.fillCredentials(environment.applicationEmail(), environment.applicationPassword());

        StepLogger.step("3. CAPTCHA için test double kuruluyor");
        login.installCaptchaTestDouble();
        
        StepLogger.step("Giriş formundaki 'Sign in' butonuna tıklanıyor");
        login.forceSubmitForFailureTest();

        StepLogger.step("4. Onboarding rehberi / tur popup'ı varsa atlanıyor");
        sleep(2000);
        var tourPopup = $$("[class*='tour'], [class*='driver-popover'], [role='dialog'], [class*='step']").first();
        if (tourPopup.is(visible)) {
            StepLogger.step("Rehber tur popup'ı tespit edildi, kapatılıyor");
            var skipBtn = $$("button").findBy(com.codeborne.selenide.Condition.matchText("(?i).*(skip|atla|close|kapat).*"));
            if (skipBtn.is(visible)) {
                skipBtn.click();
                StepLogger.pass("Rehber tur popup'ı kapatıldı");
            }
        }

        StepLogger.step("5. Dashboard'a giriş yapıldığı doğrulanıyor");
        DashboardPage dashboard = new DashboardPage();
        dashboard.shouldBeLoaded(environment);
        dashboard.shouldDisplayNavigationAndHeader();

        StepLogger.step("6. Profil menüsünden Sign out gerçekleştiriliyor");
        LogoutPage logout = new LogoutPage();
        logout.signOut();

        StepLogger.step("Sign out sonrası sign-in sayfasına yönlendirme doğrulanıyor");
        logout.shouldReachLoggedOutRoute();
        StepLogger.pass("Giriş ve çıkış testi başarıyla tamamlandı");
    }
}
