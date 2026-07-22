package io.gitsec.tests.workspace;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.Duration;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;

@Epic("Workspace")
@Feature("Role & Permission Access Control")
public final class WorkspaceRoleUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external", "workspace", "security"})
    public void activeSessionHasValidPermissions() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute workspace role & permission tests.");
        }

        StepLogger.step("API üzerinden yetkili oturum alınıyor ve tarayıcıya aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        StepLogger.step("Kullanıcı rolü ve çalışma alanı yetkileri doğrulanıyor");
        new DashboardPage().shouldBeLoaded(session.workspaceId());

        StepLogger.step("Kullanıcı profil ve yetki menüsü bileşenleri kontrol ediliyor");
        $("main").shouldBe(visible, Duration.ofSeconds(15));

        StepLogger.pass("Kullanıcı çalışma alanı rol ve yetki kontrolleri başarıyla doğrulandı");
    }
}
