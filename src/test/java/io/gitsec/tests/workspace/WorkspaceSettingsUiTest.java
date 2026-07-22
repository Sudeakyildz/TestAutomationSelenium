package io.gitsec.tests.workspace;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.WorkspaceSettingsPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Epic("Workspace")
@Feature("Workspace Settings & Member Management")
public final class WorkspaceSettingsUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private WorkspaceSettingsPage settingsPage;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute workspace settings UI tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        new DashboardPage().shouldBeLoaded(session.workspaceId());
        settingsPage = new WorkspaceSettingsPage();
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-124: Kısım 1: Workspace Dropdown Menüsü Doğrulaması")
    public void workspaceDropdownMenuItemsVerification() {
        StepLogger.step("PW-124: Workspace dropdown menü öğeleri doğrulanıyor");
        settingsPage.verifyWorkspaceDropdownItems();
        StepLogger.pass("PW-124: Workspace dropdown menüsü başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-125: Kısım 2: Settings > General Sekmesi Doğrulaması")
    public void settingsGeneralTabVerification() {
        StepLogger.step("PW-125: Settings > General sekmesi ve güncelleme akışı doğrulanıyor");
        settingsPage.verifyGeneralTab();
        StepLogger.pass("PW-125: General sekmesi başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-126: Kısım 3: Settings > Members Sekmesi ve Davet Formu Doğrulaması")
    public void settingsMembersTabVerification() {
        StepLogger.step("PW-126: Settings > Members sekmesi ve davet alanları doğrulanıyor");
        settingsPage.verifyMembersTab();
        StepLogger.pass("PW-126: Members sekmesi başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-127: Kısım 4: Settings > Repositories Sekmesi Doğrulaması")
    public void settingsRepositoriesTabVerification() {
        StepLogger.step("PW-127: Settings > Repositories sekmesi bileşenleri doğrulanıyor");
        settingsPage.verifyRepositoriesTab();
        StepLogger.pass("PW-127: Repositories sekmesi başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-128: Kısım 5: Workspace Oluşturma ve Silme Akışı (Uçtan Uca)")
    public void createAndDeleteWorkspaceWizardVerification() {
        StepLogger.step("PW-128: Workspace oluşturma sihirbazı ve silme temizliği doğrulanıyor");
        settingsPage.verifyCreateAndDeleteWorkspaceWizard();
        StepLogger.pass("PW-128: Workspace oluşturma ve silme akışı başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-129: Kısım 6: Workspace Adı Güncelleme ve Geri Alma (Mutasyon)")
    public void workspaceNameMutationVerification() {
        StepLogger.step("PW-129: Workspace adı güncelleme ve geri alma mutasyonu doğrulanıyor");
        settingsPage.verifyWorkspaceNameMutation();
        StepLogger.pass("PW-129: Workspace adı mutasyonu başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-130: Kısım 7: Geçersiz E-posta Davet Validasyonu (Negatif Test)")
    public void invalidEmailInviteValidationVerification() {
        StepLogger.step("PW-130: Geçersiz e-posta davet negatif testi doğrulanıyor");
        settingsPage.verifyInvalidEmailInviteValidation();
        StepLogger.pass("PW-130: Geçersiz e-posta davet validasyonu başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-131: Kısım 8: Repositories Sekmesinde Depo Ekleme ve Kaldırma (Mutasyon)")
    public void repositoryAddAndRemoveMutationVerification() {
        StepLogger.step("PW-131: Repositories sekmesinde depo ekleme/kaldırma mutasyonu doğrulanıyor");
        settingsPage.verifyRepositoryAddAndRemoveMutation();
        StepLogger.pass("PW-131: Depo ekleme/kaldırma mutasyonu başarıyla doğrulandı");
    }
}
