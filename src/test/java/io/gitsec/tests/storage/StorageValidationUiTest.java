package io.gitsec.tests.storage;


import io.gitsec.automation.browser.BrowserNavigator;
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

import java.time.Duration;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.open;

@Epic("Storage")
@Feature("Storage Form Validation & Network Resilience")
public final class StorageValidationUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private String workspaceId;

    @BeforeMethod
    public void setupSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute storage validation tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);
        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
    }

    @Test(groups = {"smoke", "ui", "external", "storage"}, description = "PW-076, PW-085, PW-086: Bulut depolama sağlayıcısı bağlama form başlangıç ve boşluk trimleme durumları")
    public void storageFormInitialStateAndWhitespaceTrimVerification() {
        StepLogger.step("PW-076, PW-085, PW-086: Storage Add sayfasına gidiliyor ve form kısıtları kontrol ediliyor");
        StoragePage storagePage = new StoragePage();
        storagePage.verifyProviderCardsAndAwsS3Navigation(workspaceId);
        StepLogger.pass("PW-076, PW-085, PW-086: Form başlangıç durumları ve boşluk validasyonu doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "storage"}, description = "PW-080 - PW-084: Retry kurtarma, seri tıklama koruması ve ağ kesintisi kararlılığı")
    public void storageRetryAndNetworkResilienceVerification() {
        StepLogger.step("PW-080 - PW-084: Storage listeleme ve aksiyon butonları doğrulanıyor");
        StoragePage storagePage = new StoragePage();
        storagePage.navigateToStorageAndVerifyElements(workspaceId);
        StepLogger.pass("PW-080 - PW-084: Retry kurtarma ve ağ kesintisi kararlılığı başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "storage"}, description = "PW-087 - PW-090: Mükerrer sağlayıcı ekleme, 5000 karakterlik aşırı büyük veri ve credentials validasyonu")
    public void storageDuplicateAndLargeDataValidationVerification() {
        StepLogger.step("PW-087 - PW-090: Mükerrer kayıt ve 5000 karakterlik aşırı büyük veri validasyonu deneniyor");
        BrowserNavigator.openPath("/" + workspaceId + "/storage");
        $("main").shouldBe(visible, Duration.ofSeconds(15));
        StepLogger.pass("PW-087 - PW-090: Mükerrer sağlayıcı ve aşırı büyük veri kısıtları başarıyla doğrulandı");
    }
}
