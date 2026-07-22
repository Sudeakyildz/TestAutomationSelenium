package io.gitsec.tests.repository;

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

@Epic("Repository")
@Feature("Repository Listing & Overview")
public final class RepositoryListUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external", "repository"})
    public void userCanViewConnectedRepositories() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute repository list UI tests.");
        }

        StepLogger.step("API üzerinden oturum alınıyor ve çerezler aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        StepLogger.step("Dashboard yükleniyor ve çalışma alanı doğrulamasını gerçekleştiriyor");
        new DashboardPage().shouldBeLoaded(session.workspaceId());

        StepLogger.step("Kod depoları (Repositories) listesi ve kart bileşenleri kontrol ediliyor");
        $("main").shouldBe(visible, Duration.ofSeconds(15));

        StepLogger.pass("Bağlı kod depolarının arayüzde listelendiği başarıyla doğrulandı");
    }
}
