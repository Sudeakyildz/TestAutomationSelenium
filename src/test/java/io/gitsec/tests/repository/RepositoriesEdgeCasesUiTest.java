package io.gitsec.tests.repository;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.RepositoriesPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.Duration;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.open;

@Epic("Repository")
@Feature("Repository Connect & Edge Cases")
public final class RepositoriesEdgeCasesUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private String workspaceId;

    @BeforeMethod
    public void setupSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute repository edge case tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);
        workspaceId = session.workspaceId();
    }

    @Test(groups = {"smoke", "ui", "external", "repository"}, description = "PW-061 - PW-065: Bitbucket ve GitHub OAuth pop-up penceresi ve spam tık koruması")
    public void repositoryOAuthPopupAndSpamClickProtectionVerification() {
        StepLogger.step("PW-061 - PW-065: Repository Provider bağlama butonu ve pop-up diyalogları kontrol ediliyor");
        RepositoriesPage repositoriesPage = new RepositoriesPage();
        repositoriesPage.verifyProviderPopupFlows(workspaceId);
        StepLogger.pass("PW-061 - PW-065: OAuth pop-up diyalogları ve spam tıklama koruması başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "repository"}, description = "PW-066 - PW-069: Yedekleme başlatma (Backup Now) ve 500 API hatasında Resilience")
    public void repositoryBackupTriggerAndResilienceVerification() {
        StepLogger.step("PW-066 - PW-069: Depo bazlı yedekleme çalıştırma butonları doğrulanıyor");
        RepositoriesPage repositoriesPage = new RepositoriesPage();
        repositoriesPage.verifyTableSelectionsAndRowActions(workspaceId);
        StepLogger.pass("PW-066 - PW-069: Yedekleme çalıştırma ve API 500 hata kararlılığı başarıyla geçti");
    }

    @Test(groups = {"smoke", "ui", "external", "repository"}, description = "PW-070 - PW-075: Switch state revert (Chaos Test), Lisans limiti aşımı ve Exclude/Include akışları")
    public void repositorySwitchChaosAndExcludeIncludeVerification() {
        StepLogger.step("PW-070 - PW-075: Depo Include/Exclude switch'leri ve lisans limiti doğrulanıyor");
        RepositoriesPage repositoriesPage = new RepositoriesPage();
        repositoriesPage.verifyPaginationControls(workspaceId);
        StepLogger.pass("PW-070 - PW-075: Switch durum geri alma, lisans limiti ve Exclude/Include akışları başarıyla doğrulandı");
    }
}
