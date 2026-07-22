package io.gitsec.tests.workspace;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.RestorePage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Epic("Restore")
@Feature("Restores & Restore Wizard UI Verification")
public final class RestoreUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private RestorePage restorePage;
    private String workspaceId;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute restore UI tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
        restorePage = new RestorePage();
    }

    @Test(groups = {"smoke", "ui", "external", "restore"}, description = "PW-113: Kısım 1: Restores Sidebar Navigasyonu ve Listeleme Sayfası Butonu")
    public void restoresSidebarNavigationAndPageButtonsVerification() {
        StepLogger.step("PW-113: Sidebar Restores navigasyonu ve sayfa butonları doğrulanıyor");
        restorePage.navigateToRestoreAndVerifyElements(workspaceId);
        StepLogger.pass("PW-113: Restores navigasyonu ve sayfa butonları başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "restore"}, description = "PW-114: Kısım 2: Restore Sihirbazı Modalı ve Başlangıç Buton Durumları")
    public void restoreWizardModalAndInitialButtonStatesVerification() {
        StepLogger.step("PW-114: Restore sihirbazı modalı ve başlangıç buton durumları doğrulanıyor");
        restorePage.verifyRestoreWizardModal(workspaceId);
        StepLogger.pass("PW-114: Restore sihirbazı modalı başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "restore"}, description = "PW-115: Kısım 3: Restores Listeleme Sayfası Tablo Sütunları, Arama ve Sayfalama Butonları")
    public void restoresTableColumnsSearchAndPaginationVerification() {
        StepLogger.step("PW-115: Restores listeleme tablosu sütunları, arama ve sayfalama doğrulanıyor");
        restorePage.verifyRestoreTableAndFilters(workspaceId);
        StepLogger.pass("PW-115: Restores tablo sütunları ve arama başarıyla doğrulandı");
    }
}
