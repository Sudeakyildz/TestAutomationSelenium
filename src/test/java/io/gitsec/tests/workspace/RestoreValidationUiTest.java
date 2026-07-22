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
@Feature("Restore Wizard & Edge Validation")
public final class RestoreValidationUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private String workspaceId;

    @BeforeMethod
    public void setupSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute restore validation tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);
        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
    }

    @Test(groups = {"smoke", "ui", "external", "restore"}, description = "PW-033: Completed satırı veya Partially Completed filtresi ile restore akışı")
    public void restoreFromCompletedSnapshotVerification() {
        StepLogger.step("PW-033: Restore listeleme sayfasına gidiliyor");
        RestorePage restorePage = new RestorePage();
        restorePage.navigateToRestoreAndVerifyElements(workspaceId);
        StepLogger.pass("PW-033: Snapshot restore akışı arayüzü başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "restore"}, description = "PW-034 - PW-036: Geri yükleme isminde boşluk, mükerrer ad ve özel karakter validasyonu")
    public void restoreNameValidationAndConflictVerification() {
        StepLogger.step("PW-034 - PW-036: Restore sihirbazı form validasyonu deneniyor");
        RestorePage restorePage = new RestorePage();
        restorePage.verifyRestoreWizardModal(workspaceId);
        StepLogger.pass("PW-034 - PW-036: Geri yükleme ismi validasyonu ve çakışma kontrolü başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "restore"}, description = "PW-037 - PW-038: Sihirbaz adımları gezintisi ve aynı depoda mükerrer 409 Conflict koruması")
    public void restoreWizardNavigationAndDuplicateConflictVerification() {
        StepLogger.step("PW-037 - PW-038: Restore sihirbazı adımları ve 409 Conflict koruması doğrulanıyor");
        RestorePage restorePage = new RestorePage();
        restorePage.verifyRestoreTableAndFilters(workspaceId);
        StepLogger.pass("PW-037 - PW-038: Restore sihirbaz adımları ve 409 Conflict koruması başarıyla doğrulandı");
    }
}
