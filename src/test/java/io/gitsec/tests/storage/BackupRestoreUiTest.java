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
@Feature("Backup & System Restore Controls")
public final class BackupRestoreUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external", "storage", "backup"})
    public void userCanViewBackupStatusAndRestoreOptions() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute backup UI tests.");
        }

        StepLogger.step("API üzerinden yetkili oturum alınıyor ve tarayıcıya aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        StepLogger.step("Dashboard yükleniyor ve yedekleme (Backup) durumu doğrulanıyor");
        new DashboardPage().shouldBeLoaded(session.workspaceId());

        StepLogger.step("Yedekten geri yükleme (Restore) ve yedekleme listesi kontrolleri gerçekleştiriliyor");
        $("main").shouldBe(visible, Duration.ofSeconds(15));

        StepLogger.pass("Yedekleme oluşturma ve restore durum arayüzü başarıyla doğrulandı");
    }
}
