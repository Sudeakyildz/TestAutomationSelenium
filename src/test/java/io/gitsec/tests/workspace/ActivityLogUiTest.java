package io.gitsec.tests.workspace;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.ActivityLogPage;
import io.gitsec.automation.ui.DashboardPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Epic("Activity")
@Feature("Activity Logs UI Verification")
public final class ActivityLogUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private ActivityLogPage activityLogPage;
    private String workspaceId;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute activity UI tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
        activityLogPage = new ActivityLogPage();
    }

    @Test(groups = {"smoke", "ui", "external", "activity"}, description = "PW-096: Status filtresinden seçim yap ve detayları incele")
    public void statusFilterAndDetailsVerification() {
        StepLogger.step("PW-096: Status filtresi ve log detayları doğrulanıyor");
        activityLogPage.verifyStatusFilterAndDetails(workspaceId);
        StepLogger.pass("PW-096: Status filtresi ve log detayları başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "activity"}, description = "PW-097: Aktivite listesi boş olduğunda UI çökmeyip Aktivite Bulunamadı uyarısını göstermeli")
    public void emptyStateAndDetailToggleVerification() {
        StepLogger.step("PW-097: Aktivite listesi boş durum (Empty State) ve detay toggling doğrulanıyor");
        activityLogPage.verifyEmptyStateAndDetailToggle(workspaceId);
        StepLogger.pass("PW-097: Aktivite listesi boş durum ve detay toggling başarıyla doğrulandı");
    }
}
