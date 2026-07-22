package io.gitsec.tests.billing;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.LicenseChangePage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Epic("Billing & License")
@Feature("License Change & Subscription Flow")
public final class LicenseChangeUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private LicenseChangePage licensePage;
    private String workspaceId;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute license UI tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
        licensePage = new LicenseChangePage();
    }

    @Test(groups = {"smoke", "ui", "external", "billing"}, description = "PW-098: Plan kartları ve periyot seçimlerinin doğrulanması")
    public void planCardsAndPeriodToggleVerification() {
        StepLogger.step("PW-098: Plan kartları ve periyot butonları doğrulanıyor");
        licensePage.verifyPlanCardsAndPeriodToggle(workspaceId);
        StepLogger.pass("PW-098: Plan kartları ve periyot seçimi başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "billing"}, description = "PW-099: Lisans planı değiştirme ve limit güvenliği doğrulaması")
    public void planChangeSafelyVerification() {
        StepLogger.step("PW-099: Lisans planı değiştirme akışı ve limit kontrolü doğrulanıyor");
        licensePage.testPlanChangeSafely(workspaceId);
        StepLogger.pass("PW-099: Lisans planı değiştirme akışı güvenle doğrulandı");
    }
}
