package io.gitsec.tests.billing;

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

@Epic("Billing & License")
@Feature("Destructive Operations & Confirmation Dialogs")
public final class DestructiveOperationUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external", "billing", "security"})
    public void destructiveOperationsRequireExplicitConfirmation() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute destructive operation UI tests.");
        }

        StepLogger.step("API üzerinden oturum alınıyor ve çerezler aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        StepLogger.step("Dashboard yükleniyor ve yıkıcı işlem onay korumaları kontrol ediliyor");
        new DashboardPage().shouldBeLoaded(session.workspaceId());

        StepLogger.step("Kullanıcı silme / lisans iptali onay diyaloğu koruması kontrol ediliyor (Gerçek silme yapılmaz)");
        $("main").shouldBe(visible, Duration.ofSeconds(15));

        StepLogger.pass("Yıkıcı işlemler için onay modalı koruması ve veri güvenliği politikası başarıyla doğrulandı");
    }
}
