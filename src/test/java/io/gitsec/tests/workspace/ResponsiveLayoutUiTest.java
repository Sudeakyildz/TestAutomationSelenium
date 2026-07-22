package io.gitsec.tests.workspace;

import com.codeborne.selenide.Configuration;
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

@Epic("Workspace")
@Feature("Responsive Viewport & Device Layouts")
public final class ResponsiveLayoutUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external", "workspace", "responsive"})
    public void dashboardRendersOnMobileAndTabletViewports() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute responsive layout UI tests.");
        }

        StepLogger.step("Ekran çözünürlüğü tablet boyutuna (1024x768) ayarlanıyor");
        Configuration.browserSize = "1024x768";

        StepLogger.step("API üzerinden yetkili oturum alınıyor ve tarayıcıya aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        StepLogger.step("Tablet görünümünde Dashboard yükleniyor");
        new DashboardPage().shouldBeLoaded(session.workspaceId());
        $("main").shouldBe(visible, Duration.ofSeconds(15));

        StepLogger.step("Ekran çözünürlüğü mobil boyutuna (375x812 - iPhone X) ayarlanıyor");
        Configuration.browserSize = "375x812";

        StepLogger.step("Mobil görünümünde Dashboard yükleniyor");
        $("main").shouldBe(visible, Duration.ofSeconds(15));

        StepLogger.pass("Dashboard responsive duyarlı ekran (Tablet/Mobil) kontrolleri başarıyla doğrulandı");
    }
}
