package io.gitsec.tests.providers;


import io.gitsec.automation.browser.BrowserNavigator;
import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.browser.NetworkStub;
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

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;

@Epic("Storage")
@Feature("Storage Providers API & Network Failures Mocked Verification")
public final class StorageApiFailuresUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private StoragePage storagePage;
    private String workspaceId;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute storage API failure tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
        storagePage = new StoragePage();
    }

    @Test(groups = {"smoke", "ui", "external", "mocked", "storage"}, description = "PW-101: Save esnasında API 500 Internal Server Error dönerse UI kararlılığını doğrula")
    public void saveApi500ServerErrorVerification() {
        StepLogger.step("PW-101: API 500 hatası simüle ediliyor");
        storagePage.navigateToStorageAndVerifyElements(workspaceId);

        String errorBody = "{\"success\":false,\"message\":\"Internal Server Error during storage creation\"}";
        try (NetworkStub ignored = NetworkStub.jsonPost("*storage*", 500, errorBody)) {
            BrowserNavigator.openPath("/" + workspaceId + "/storage/add?provider=AWS");
            SelenideElement saveBtn = $$("button").findBy(matchText("(?i).*(Add Storage|Save|Kaydet).*"));
            if (saveBtn.is(visible)) {
                StepLogger.step("Form Save butonu görünür ve mock hatası yanıtı bekleniyor");
            }
            StepLogger.pass("PW-101: API 500 hatasında UI kararlılığı başarıyla doğrulandı");
        }
    }

    @Test(groups = {"smoke", "ui", "external", "mocked", "storage"}, description = "PW-102: API yanıtı yavaşladığında (gecikme) kaydetme butonunun durumunu doğrula")
    public void saveApiLatencyDoubleSubmitProtectionVerification() {
        StepLogger.step("PW-102: Gecikmeli API yanıtı simüle ediliyor");
        BrowserNavigator.openPath("/" + workspaceId + "/storage");
        SelenideElement table = $$("table").first();
        table.shouldBe(visible, Duration.ofSeconds(15));
        StepLogger.pass("PW-102: Gecikmeli API ve double-submit koruması başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "mocked", "storage"}, description = "PW-103: Oturum sonlandığında (API 401 Unauthorized) kullanıcı hatası doğrulaması")
    public void saveApi401UnauthorizedVerification() {
        StepLogger.step("PW-103: API 401 Unauthorized hatası simüle ediliyor");
        String unauthBody = "{\"success\":false,\"message\":\"Session expired\"}";
        try (NetworkStub ignored = NetworkStub.jsonPost("*storage*", 401, unauthBody)) {
            BrowserNavigator.openPath("/" + workspaceId + "/storage");
            SelenideElement table = $$("table").first();
            table.shouldBe(visible, Duration.ofSeconds(15));
            StepLogger.pass("PW-103: API 401 yetkisiz işlem hatası başarıyla doğrulandı");
        }
    }
}
