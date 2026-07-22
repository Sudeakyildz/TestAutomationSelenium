package io.gitsec.tests.workspace;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.StoragePage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Epic("Storage")
@Feature("Storage Providers UI Verification")
public final class StorageUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private StoragePage storagePage;
    private String workspaceId;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute storage UI tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
        storagePage = new StoragePage();
    }

    @Test(groups = {"smoke", "ui", "external", "storage"}, description = "PW-120: Kısım 1: Sidebar ve Listeleme Sayfası Yönlendirme Butonlarını Doğrula")
    public void sidebarAndPageNavigationButtonsVerification() {
        StepLogger.step("PW-120: Sidebar Storage navigasyonu ve sayfa butonları doğrulanıyor");
        storagePage.navigateToStorageAndVerifyElements(workspaceId);
        StepLogger.pass("PW-120: Storage navigasyonu ve sayfa butonları başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "storage"}, description = "PW-121: Kısım 2: Sağlayıcı Türü Seçim Kartlarının Görünürlüğünü ve AWS S3 Navigasyonunu Doğrula")
    public void providerCardsAndAwsS3NavigationVerification() {
        StepLogger.step("PW-121: Sağlayıcı türü seçim kartları ve AWS S3 yönlendirmesi doğrulanıyor");
        storagePage.verifyProviderCardsAndAwsS3Navigation(workspaceId);
        StepLogger.pass("PW-121: Sağlayıcı kartları ve AWS S3 yönlendirmesi başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "storage"}, description = "PW-122: Kısım 3: Form Butonlarının Başlangıç Durumu ve Navigasyon Kontrolü")
    public void formButtonsAndNavigationControlVerification() {
        StepLogger.step("PW-122: Depolama formu butonlarının başlangıç durumu ve navigasyonu doğrulanıyor");
        storagePage.verifyFormButtonsAndNavigationControl(workspaceId);
        StepLogger.pass("PW-122: Form butonları ve navigasyonu başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "storage"}, description = "PW-123: Kısım 4: Listeleme Sayfası Bileşenlerini (Tablo, Filtre, Sayfalama) Doğrula")
    public void storageTableComponentsAndFiltersVerification() {
        StepLogger.step("PW-123: Storage listeleme sayfası tablosu, başlık sütunları ve arama doğrulanıyor");
        storagePage.verifyStorageTableComponentsAndFilters(workspaceId);
        StepLogger.pass("PW-123: Storage tablo bileşenleri ve filtreleri başarıyla doğrulandı");
    }
}
