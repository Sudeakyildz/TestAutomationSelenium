package io.gitsec.tests.workspace;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.SchedulersPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Epic("Schedulers")
@Feature("Backup Schedulers UI Verification")
public final class SchedulersUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private SchedulersPage schedulersPage;
    private String workspaceId;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute schedulers UI tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
        schedulersPage = new SchedulersPage();
    }

    @Test(groups = {"smoke", "ui", "external", "schedulers"}, description = "PW-116: Kısım 1: Schedulers Sidebar Navigasyonu ve Listeleme Sayfası Butonu")
    public void schedulersSidebarNavigationAndPageButtonsVerification() {
        StepLogger.step("PW-116: Sidebar Schedulers navigasyonu ve sayfa butonları doğrulanıyor");
        schedulersPage.navigateToSchedulersAndVerifyElements(workspaceId);
        StepLogger.pass("PW-116: Schedulers navigasyonu ve sayfa butonları başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "schedulers"}, description = "PW-117: Kısım 2: New Scheduler Modalı, Başlangıç Buton Durumları ve Form Kısıtları")
    public void newSchedulerModalAndInitialButtonStatesVerification() {
        StepLogger.step("PW-117: New Scheduler modalı ve başlangıç buton durumları doğrulanıyor");
        schedulersPage.verifyNewSchedulerModalAndInitialStates(workspaceId);
        StepLogger.pass("PW-117: New Scheduler modalı başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "schedulers"}, description = "PW-118: Kısım 3: Sıklık Türü (Frequency) Seçim Butonları ve Dinamik Form Alanları")
    public void frequencyControlsAndDynamicFormsVerification() {
        StepLogger.step("PW-118: Sıklık türü seçim butonları ve dinamik form alanları doğrulanıyor");
        schedulersPage.verifyFrequencyControlsAndDynamicForms(workspaceId);
        StepLogger.pass("PW-118: Sıklık türü seçim butonları başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "schedulers"}, description = "PW-119: Kısım 4: Schedulers Listeleme Sayfası Tablo Sütunları, Arama ve Sayfalama Butonları")
    public void schedulersTableColumnsSearchAndPaginationVerification() {
        StepLogger.step("PW-119: Schedulers listeleme tablosu sütunları, arama ve sayfalama doğrulanıyor");
        schedulersPage.verifySchedulersTableColumnsAndFilters(workspaceId);
        StepLogger.pass("PW-119: Schedulers tablo sütunları ve arama başarıyla doğrulandı");
    }
}
