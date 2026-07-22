package io.gitsec.tests.workspace;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.DashboardWidgetsPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Epic("Workspace")
@Feature("Dashboard UI & Widget Interactive Verification")
public final class DashboardWidgetsUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private DashboardWidgetsPage widgetsPage;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute dashboard widget UI tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        new DashboardPage().shouldBeLoaded(session.workspaceId());
        widgetsPage = new DashboardWidgetsPage();
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-098: Dinamik Lisans Butonu Kontrolü (A Yöntemi - Regex Filtreleme)")
    public void licenseButtonInteractionVerification() {
        StepLogger.step("PW-098: Dinamik Lisans butonu tıklama ve yönlendirme/modal doğrulaması");
        widgetsPage.verifyLicenseButton();
        StepLogger.pass("PW-098: Lisans butonu doğrulaması başarıyla tamamlandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-099: Take a Tour (Soru İşareti / Rehber Turu) Butonu Kontrolü")
    public void takeATourButtonInteractionVerification() {
        StepLogger.step("PW-099: Take a Tour butonu ve onboarding popover doğrulaması");
        widgetsPage.verifyTakeATourButton();
        StepLogger.pass("PW-099: Take a Tour butonu doğrulaması başarıyla tamamlandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-100: Active Tasks widget'ı ve View All Yönlendirmesi")
    public void activeTasksWidgetViewAllNavigationVerification() {
        StepLogger.step("PW-100: Active Tasks container ve View All yönlendirme doğrulaması");
        widgetsPage.verifyActiveTasksWidget();
        StepLogger.pass("PW-100: Active Tasks View All yönlendirmesi başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-101: Recently Completed widget'ı ve View All Yönlendirmesi")
    public void recentlyCompletedWidgetViewAllNavigationVerification() {
        StepLogger.step("PW-101: Recently Completed container ve View All yönlendirme doğrulaması");
        widgetsPage.verifyRecentlyCompletedWidget();
        StepLogger.pass("PW-101: Recently Completed View All yönlendirmesi başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-102: Recent Activities Listesi ve Detay Etkileşim Kontrolü")
    public void recentActivitiesListAndItemInteractionVerification() {
        StepLogger.step("PW-102: Recent Activities container ve liste öğeleri etkileşim doğrulaması");
        widgetsPage.verifyRecentActivitiesWidget();
        StepLogger.pass("PW-102: Recent Activities listesi ve etkileşimi başarıyla doğrulandı");
    }
}
