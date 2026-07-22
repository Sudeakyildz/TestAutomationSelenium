package io.gitsec.tests.workspace;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.GlobalLayoutComponent;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Epic("Workspace")
@Feature("Global Layout & Common UI Components")
public final class GlobalLayoutUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private GlobalLayoutComponent layoutComponent;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute global layout UI tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        new DashboardPage().shouldBeLoaded(session.workspaceId());
        layoutComponent = new GlobalLayoutComponent();
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-103: Sidebar Daraltma ve Genişletme (Toggle Sidebar) Butonu")
    public void sidebarToggleStateAndCollapseVerification() {
        StepLogger.step("PW-103: Sidebar toggle mekanizması ve durum nitelikleri doğrulanıyor");
        layoutComponent.verifySidebarToggle();
        StepLogger.pass("PW-103: Sidebar toggle doğrulaması başarıyla tamamlandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-104: Global Arama (Search) Giriş Alanı Kontrolü")
    public void globalSearchInputWriteAndClearVerification() {
        StepLogger.step("PW-104: Global arama alanı yazma, temizleme ve blur davranışı doğrulanıyor");
        layoutComponent.verifyGlobalSearchInput();
        StepLogger.pass("PW-104: Global arama doğrulaması başarıyla tamamlandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-105: Kullanıcı Profil Dropdown Menüsü ve Çıkış Butonu Durumu")
    public void userProfileDropdownAndSignOutPresenceVerification() {
        StepLogger.step("PW-105: Profil dropdown menüsü ve Çıkış Yap butonu varlığı doğrulanıyor");
        layoutComponent.verifyUserProfileMenu();
        StepLogger.pass("PW-105: Profil dropdown ve çıkış seçeneği başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-106: Tema Değiştirme (Theme Toggle) Dropdown Bileşeni Kontrolü")
    public void themeToggleDropdownOptionsVerification() {
        StepLogger.step("PW-106: Tema değiştirici dropdown menü seçenekleri (Light/Dark) doğrulanıyor");
        layoutComponent.verifyThemeToggle();
        StepLogger.pass("PW-106: Tema değiştirici doğrulaması başarıyla tamamlandı");
    }
}
