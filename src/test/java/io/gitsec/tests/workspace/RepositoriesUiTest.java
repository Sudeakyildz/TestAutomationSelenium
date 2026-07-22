package io.gitsec.tests.workspace;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.RepositoriesPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Epic("Repositories")
@Feature("Repositories & Provider Management UI Verification")
public final class RepositoriesUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private RepositoriesPage repositoriesPage;
    private String workspaceId;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute repositories UI tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
        repositoriesPage = new RepositoriesPage();
    }

    @Test(groups = {"smoke", "ui", "external", "repositories"}, description = "PW-107: Kısım 1: Repositories Sidebar Akordeonu ve GitHub Navigasyonu")
    public void repositoriesSidebarAccordionAndGithubNavigationVerification() {
        StepLogger.step("PW-107: Sidebar Repositories akordeonu ve GitHub yönlendirmesi doğrulanıyor");
        repositoriesPage.navigateToGithubRepositories(workspaceId);
        StepLogger.pass("PW-107: Repositories akordeon navigasyonu başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "repositories"}, description = "PW-108: Kısım 2: Repositories Sayfası Arama, Görünüm Modları ve Refresh Kontrolleri")
    public void searchGridListAndRefreshControlsVerification() {
        StepLogger.step("PW-108: Repositories Arama, Grid/List görünüm modları ve Sync/Refresh kontrolleri doğrulanıyor");
        repositoriesPage.verifySearchGridListAndRefreshControls(workspaceId);
        StepLogger.pass("PW-108: Arama, görünüm modları ve refresh kontrolleri başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "repositories"}, description = "PW-109: Kısım 3: Filtre Dropdown (Visibility, Status, Archive) Kontrolleri")
    public void filterDropdownsVerification() {
        StepLogger.step("PW-109: Filtre dropdown menüleri (Visibility, Status, Archive) doğrulanıyor");
        repositoriesPage.verifyFilterDropdowns(workspaceId);
        StepLogger.pass("PW-109: Filtre dropdown'ları başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "repositories"}, description = "PW-110: Kısım 4: Tablo Seçimleri ve Satır İçi Aksiyon Butonları (Licensed, Backup, Link)")
    public void tableSelectionsAndRowActionsVerification() {
        StepLogger.step("PW-110: Tablo seçimleri ve satır içi aksiyon butonları doğrulanıyor");
        repositoriesPage.verifyTableSelectionsAndRowActions(workspaceId);
        StepLogger.pass("PW-110: Tablo seçimleri ve aksiyon butonları başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "repositories"}, description = "PW-111: Kısım 5: Sayfalama (Pagination) Alt Kontrolleri")
    public void paginationControlsVerification() {
        StepLogger.step("PW-111: Sayfalama alt kontrolleri ve sayfa geçişleri doğrulanıyor");
        repositoriesPage.verifyPaginationControls(workspaceId);
        StepLogger.pass("PW-111: Sayfalama alt kontrolleri başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "repositories"}, description = "PW-112: Kısım 6: Add Provider (Sağlayıcı Ekleme) Sayfası ve Bağlantı Butonları")
    public void addProviderPageVerification() {
        StepLogger.step("PW-112: Add Provider (Sağlayıcı Ekleme) sayfası ve bağlantı butonları doğrulanıyor");
        repositoriesPage.verifyAddProviderPage(workspaceId);
        StepLogger.pass("PW-112: Add Provider sayfası başarıyla doğrulandı");
    }
}
