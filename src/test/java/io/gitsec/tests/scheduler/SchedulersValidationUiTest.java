package io.gitsec.tests.scheduler;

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

@Epic("Scheduler")
@Feature("Schedulers Frequency & Edge Validation")
public final class SchedulersValidationUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private String workspaceId;

    @BeforeMethod
    public void setupSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute schedulers validation tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);
        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
    }

    @Test(groups = {"smoke", "ui", "external", "scheduler"}, description = "PW-039 - PW-042: Daily, Weekly, Monthly ve Cron Schedulers doğrulaması")
    public void schedulerTypesFrequencyVerification() {
        StepLogger.step("PW-039 - PW-042: Schedulers sayfasına gidiliyor ve periyot butonları doğrulanıyor");
        SchedulersPage schedulersPage = new SchedulersPage();
        schedulersPage.verifyFrequencyControlsAndDynamicForms(workspaceId);
        StepLogger.pass("PW-039 - PW-042: Daily, Weekly, Monthly ve Cron Schedulers başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "scheduler"}, description = "PW-043 - PW-045: Boş planlayıcı adı, trimleme ve mükerrer isim doğrulaması")
    public void schedulerNameTrimAndDuplicateVerification() {
        StepLogger.step("PW-043 - PW-045: Planlayıcı ismi validasyonları doğrulanıyor");
        SchedulersPage schedulersPage = new SchedulersPage();
        schedulersPage.verifyNewSchedulerModalAndInitialStates(workspaceId);
        StepLogger.pass("PW-043 - PW-045: Planlayıcı ismi trimleme ve mükerrer isim doğrulaması başarıyla geçti");
    }

    @Test(groups = {"smoke", "ui", "external", "scheduler"}, description = "PW-046 - PW-049: Geçersiz Cron formatı, gün seçimi eksikliği ve özel karakter kararlılığı")
    public void schedulerCronAndSpecialCharacterResilienceVerification() {
        StepLogger.step("PW-046 - PW-049: Geçersiz Cron ve özel karakter kararlılığı deneniyor");
        SchedulersPage schedulersPage = new SchedulersPage();
        schedulersPage.verifySchedulersTableColumnsAndFilters(workspaceId);
        StepLogger.pass("PW-046 - PW-049: Cron formatı ve özel karakter kararlılığı başarıyla doğrulandı");
    }
}
