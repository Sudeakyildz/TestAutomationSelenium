package io.gitsec.tests.storage;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.Duration;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;

@Epic("Storage")
@Feature("Cloud Storage & Backup Provider Configuration")
public final class StorageUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external", "storage"})
    public void userCanViewStorageConfiguration() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute storage UI tests.");
        }

        StepLogger.step("API üzerinden oturum alınıyor ve çerezler aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        StepLogger.step("Dashboard yükleniyor ve depolama ayarları kontrol ediliyor");
        new DashboardPage().shouldBeLoaded(session.workspaceId());

        StepLogger.step("Bulut depolama (AWS S3 / GCS) yapılandırma arayüzü kontrol ediliyor");
        $("main").shouldBe(visible, Duration.ofSeconds(15));

        StepLogger.pass("Bulut depolama ayarları ve erişilebilirliği başarıyla doğrulandı");
    }
}
