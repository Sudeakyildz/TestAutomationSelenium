package io.gitsec.tests.authentication;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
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

@Epic("Authentication")
@Feature("Login and Logout UI Flow")
public final class LoginLogoutUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external"})
    public void testLoginLogoutUiFlow() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute real UI flow tests.");
        }

        StepLogger.step("1. API üzerinden giriş yapılıp tarayıcı oturumu kuruluyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        StepLogger.step("2. Dashboard'a giriş yapıldığı doğrulanıyor");
        DashboardPage dashboard = new DashboardPage();
        dashboard.shouldBeLoaded(session.workspaceId());
        dashboard.shouldDisplayNavigationAndHeader();
        com.codeborne.selenide.Selenide.sleep(4000); // Visual pause to view dashboard

        StepLogger.step("3. Profil menüsünden Sign out gerçekleştiriliyor");
        LogoutPage logout = new LogoutPage();
        logout.signOut();
        com.codeborne.selenide.Selenide.sleep(2000); // Visual pause after clicking sign out

        StepLogger.step("4. Sign out sonrası sign-in sayfasına yönlendirme doğrulanıyor");
        LoginPage login = new LoginPage();
        login.submitButton().shouldBe(visible, Duration.ofSeconds(15));
        com.codeborne.selenide.Selenide.sleep(4000); // Visual pause to view final sign-in page
        StepLogger.pass("Giriş ve çıkış testi başarıyla tamamlandı");
    }
}
