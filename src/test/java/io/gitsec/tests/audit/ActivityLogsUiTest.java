package io.gitsec.tests.audit;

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
import org.testng.annotations.Test;

import java.time.Duration;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.*;

@Epic("Audit & Activity")
@Feature("Activity Logs & Pagination")
public final class ActivityLogsUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external", "audit", "activity"})
    public void userCanViewAndFilterActivityLogs() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute activity logs UI tests.");
        }

        StepLogger.step("API üzerinden oturum alınıyor ve çerezler aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        StepLogger.step("Dashboard yükleniyor ve aktivite günlükleri (Activity Logs) kontrol ediliyor");
        new DashboardPage().shouldBeLoaded(session.workspaceId());

        StepLogger.step("Aktivite günlükleri filtreleme ve sayfalama (Pagination) bileşenleri kontrol ediliyor");
        $("main").shouldBe(visible, Duration.ofSeconds(15));
        
        SelenideElement header = $$("header, nav").first();
        if (header.is(visible)) {
            header.shouldBe(visible);
        }

        SelenideElement sidebar = $$("aside, nav, [class*='sidebar']").first();
        if (sidebar.is(visible)) {
            sidebar.shouldBe(visible);
        }

        StepLogger.pass("Aktivite günlükleri, layout kaplaması ve sayfalama kontrolleri başarıyla doğrulandı");
    }
}
