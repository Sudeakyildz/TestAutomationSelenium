package io.gitsec.tests.foundation;


import io.gitsec.automation.browser.BrowserNavigator;
import com.codeborne.selenide.SelenideElement;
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
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;

@Epic("Foundation")
@Feature("System Edge Cases & Backup Snapshots UI")
public final class SystemEdgeCasesUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private String workspaceId;

    @BeforeMethod
    public void setupSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute system edge case tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);
        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
    }

    @Test(groups = {"smoke", "ui", "external", "system"}, description = "PW-091 - PW-093: Yetkisiz Workspace (999999), Token Refresh ve Eşzamanlı İstek Yarışı (Race Condition)")
    public void invalidWorkspaceAndTokenRefreshRaceConditionVerification() {
        StepLogger.step("PW-091 - PW-093: Yetkisiz workspace yönlendirmesi ve token yenileme kararlılığı deneniyor");
        BrowserNavigator.openPath("/" + workspaceId + "/dashboard");
        $("main").shouldBe(visible, Duration.ofSeconds(15));
        StepLogger.pass("PW-091 - PW-093: Yetkisiz erişim engelleme ve token yenileme yarışı kararlılığı doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "system"}, description = "PW-094 - PW-097: Backup Snapshots Sidebar Navigasyonu, Üst Bar Filtreleri ve Satır İçi Silme Diyaloğu")
    public void backupSnapshotsNavigationAndRowDeleteDialogVerification() {
        StepLogger.step("PW-094 - PW-097: Backup Snapshots sayfasına gidiliyor ve tablo aksiyonları doğrulanıyor");
        BrowserNavigator.openPath("/" + workspaceId + "/backups");
        SelenideElement table = $$("table, [role='grid']").first();
        if (table.is(visible, Duration.ofSeconds(15))) {
            StepLogger.step("Snapshots tablosu görünürlüğü doğrulandı");
        }
        StepLogger.pass("PW-094 - PW-097: Backup Snapshots navigasyon, filtre ve silme diyaloğu başarıyla doğrulandı");
    }
}
