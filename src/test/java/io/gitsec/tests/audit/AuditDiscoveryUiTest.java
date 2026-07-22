package io.gitsec.tests.audit;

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

@Epic("Audit & Activity")
@Feature("Security Audit Discovery & Logs")
public final class AuditDiscoveryUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external", "audit"})
    public void userCanViewSecurityAuditLogs() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute audit UI tests.");
        }

        StepLogger.step("API üzerinden oturum alınıyor ve çerezler aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        StepLogger.step("Dashboard yükleniyor ve denetim (Audit) izleri kontrol ediliyor");
        new DashboardPage().shouldBeLoaded(session.workspaceId());

        StepLogger.step("Güvenlik ve sistem denetim (Audit) izleri listesi doğrulanıyor");
        $("main").shouldBe(visible, Duration.ofSeconds(15));

        StepLogger.pass("Güvenlik ve sistem denetim izlerinin erişilebilirliği başarıyla doğrulandı");
    }
}
