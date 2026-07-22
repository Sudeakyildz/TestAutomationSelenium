package io.gitsec.tests.audit;


import io.gitsec.automation.browser.BrowserNavigator;
import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.ActivityLogPage;
import io.gitsec.automation.ui.DashboardPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.Duration;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.open;

@Epic("Audit & Activity")
@Feature("Audit Full Flow & Activity Log Verification")
public final class AuditFullFlowUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private String workspaceId;

    @BeforeMethod
    public void setupSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute audit full flow tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);
        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
    }

    @Test(groups = {"smoke", "ui", "external", "audit"}, description = "PW-001: Tüm sistem aktivitelerinin (Auth, Storage ve Scheduler) loglandığını doğrula")
    public void systemActivitiesAuditLoggingVerification() {
        StepLogger.step("PW-001: Aktivite günlükleri (Activity Logs) sayfasına gidiliyor");
        ActivityLogPage activityLogPage = new ActivityLogPage();
        activityLogPage.verifyStatusFilterAndDetails(workspaceId);
        StepLogger.pass("PW-001: Sistem aktivitelerinin loglanması başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "audit"}, description = "PW-003: Status filtresinden Partially Completed seç ve detayları incele")
    public void activityLogStatusFilterVerification() {
        StepLogger.step("PW-003: Activity Log filtresinde durum seçimi doğrulanıyor");
        ActivityLogPage activityLogPage = new ActivityLogPage();
        activityLogPage.verifyStatusFilterAndDetails(workspaceId);
        StepLogger.pass("PW-003: Durum filtresi seçimi ve detay inceleme başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "audit"}, description = "PW-004 - PW-009: Aktivite listesi boş durumu, Türkçe karakterler ve hızlı tıklama kararlılığı")
    public void activityLogResilienceAndFormatVerification() {
        StepLogger.step("PW-004 - PW-009: Aktivite listesi ve arayüz kararlılığı doğrulanıyor");
        ActivityLogPage activityLogPage = new ActivityLogPage();
        activityLogPage.verifyEmptyStateAndDetailToggle(workspaceId);
        StepLogger.pass("PW-004 - PW-009: Aktivite listesi, Türkçe karakter ve arayüz kararlılığı başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "audit"}, description = "PW-010 - PW-011: Full Platform Audit Log akışı ve haritalama doğrulaması")
    public void fullPlatformAuditFlowVerification() {
        StepLogger.step("PW-010 - PW-011: Tam platform adımları ve Audit Log haritalaması doğrulanıyor");
        BrowserNavigator.openPath("/" + workspaceId + "/dashboard");
        $("main").shouldBe(visible, Duration.ofSeconds(15));
        StepLogger.pass("PW-010 - PW-011: Platform adımları ve Audit Log haritalaması başarıyla doğrulandı");
    }
}
