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

@Epic("Workspace")
@Feature("Dashboard Global Layout & Navigation")
public final class DashboardLayoutUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external", "workspace"})
    public void dashboardDisplaysNavigationAndHeader() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute dashboard layout UI tests.");
        }

        StepLogger.step("API üzerinden oturum alınıyor ve çerezler aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        DashboardPage dashboard = new DashboardPage();

        StepLogger.step("Dashboard ana görünümü, navigasyon menüsü ve header doğrulanıyor");
        dashboard.shouldBeLoaded(session.workspaceId())
                 .shouldDisplayNavigationAndHeader();
        StepLogger.pass("Temel layout bileşenleri (Main, Sidebar, Header) başarıyla görüntülendi");

        StepLogger.step("Sidebar Toggle (daralt/genişlet) mekanizması test ediliyor");
        dashboard.shouldToggleSidebar();

        StepLogger.step("Global arama (Search) input'u doğrulanıyor");
        dashboard.shouldInteractWithSearchInput();

        StepLogger.step("Kullanıcı profil dropdown menüsü doğrulanıyor");
        dashboard.shouldOpenProfileDropdown();

        StepLogger.step("Tema değiştirici (Theme Toggle) doğrulanıyor");
        dashboard.shouldCheckThemeToggle();

        StepLogger.pass("Tüm ortak arayüz bileşenleri (Sidebar Toggle, Search, Profil Dropdown, Theme Toggle) başarıyla doğrulandı");
    }
}
