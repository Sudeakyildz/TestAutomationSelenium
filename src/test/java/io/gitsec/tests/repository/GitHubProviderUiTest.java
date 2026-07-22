package io.gitsec.tests.repository;

import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.WebDriverRunner;
import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.thirdparty.GithubLoginPage;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.ProviderPage;
import io.gitsec.automation.ui.RepositoriesPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.Set;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;
import static org.assertj.core.api.Assertions.assertThat;
import static org.openqa.selenium.support.ui.ExpectedConditions.numberOfWindowsToBe;
import static org.openqa.selenium.support.ui.ExpectedConditions.urlContains;

@Epic("Repository")
@Feature("GitHub Provider Integration & Repository Management")
public final class GitHubProviderUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private ProviderPage providerPage;
    private RepositoriesPage repositoriesPage;
    private String workspaceId;

    @BeforeMethod
    public void setupSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute GitHub provider UI tests.");
        }

        StepLogger.step("API üzerinden yetkili oturum alınıyor ve tarayıcıya aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);
        this.workspaceId = session.workspaceId();

        new DashboardPage().shouldBeLoaded(workspaceId);
        this.providerPage = new ProviderPage();
        this.repositoriesPage = new RepositoriesPage();
    }

    @Test(groups = {"smoke", "ui", "external", "provider", "github"}, description = "PW-107: GitHub Sağlayıcı Bağlantısı, OAuth Pop-up ve Yetkilendirme Akışı")
    public void githubProviderConnectionAndOAuthFlowVerification() {
        StepLogger.step("1. Aşama: Temiz bir test için varsa mevcut GitHub bağlantısı kaldırılıyor");
        providerPage.ensureGithubDisconnected(workspaceId);

        StepLogger.step("2. Aşama: Add Provider sayfasına gidiliyor ve GitHub seçiliyor");
        providerPage.goToAddProviderPage(workspaceId);

        WebDriver driver = WebDriverRunner.getWebDriver();
        String originalWindow = driver.getWindowHandle();
        Set<String> beforeWindows = driver.getWindowHandles();

        providerPage.selectGithub();

        StepLogger.step("3. Aşama: GitHub OAuth pop-up penceresinin açılması bekleniyor (github.com)");
        new WebDriverWait(driver, Duration.ofSeconds(20))
            .until(numberOfWindowsToBe(beforeWindows.size() + 1));

        String popupWindow = driver.getWindowHandles().stream()
            .filter(handle -> !beforeWindows.contains(handle))
            .findFirst()
            .orElseThrow(() -> new AssertionError("GitHub OAuth pop-up penceresi açılmadı!"));

        driver.switchTo().window(popupWindow);
        new WebDriverWait(driver, Duration.ofSeconds(30)).until(urlContains("github.com"));
        StepLogger.pass("GitHub OAuth pop-up penceresi açıldı (URL: " + driver.getCurrentUrl() + ")");

        StepLogger.step("4. Aşama: Pop-up içinde GitHub Kullanıcı Girişi, 2FA/IMAP ve İzinler tamamlanıyor");
        GithubLoginPage githubPopup = new GithubLoginPage(driver);
        boolean loginOk = githubPopup.loginAndHandleTwoFactor(environment.githubTestUser(), environment.githubTestPassword());
        assertThat(loginOk).withFailMessage("GitHub login veya 2FA doğrulaması geçilemedi!").isTrue();

        boolean installOk = githubPopup.completePermissionsInstallFlow();
        assertThat(installOk).withFailMessage("GitHub Uygulama izin/yükleme akışı tamamlanamadı!").isTrue();

        // Switch back to main dashboard window
        driver.switchTo().window(originalWindow);

        StepLogger.step("5. Aşama: GitSec paneli üzerinde GitHub bağlantısının aktifleştiği doğrulanıyor");
        providerPage.goToAddProviderPage(workspaceId);
        boolean isConnected = providerPage.isGithubConnected(workspaceId);
        assertThat(isConnected).withFailMessage("GitHub entegrasyonu tamamlandıktan sonra GitSec panelinde Active olarak görünmedi!").isTrue();

        StepLogger.pass("PW-107: GitHub Sağlayıcı bağlantısı, OAuth Pop-up ve İzin akışı başarıyla doğrulandı.");
    }

    @Test(groups = {"edge-cases", "ui", "external", "provider", "github"}, description = "PW-061: GitHub Bağla butonuna çoklu spam tıklama yapıldığında en fazla 1 OAuth penceresi açılmalı")
    public void githubConnectButtonSpamClickPrevention() {
        providerPage.goToAddProviderPage(workspaceId);
        StepLogger.step("GitHub Bağla butonuna çoklu spam tıklama testi yapılıyor...");

        SelenideElement githubButton = providerPage.getGithubProviderCard();
        githubButton.shouldBe(visible, Duration.ofSeconds(15)).scrollIntoView(true);

        WebDriver driver = WebDriverRunner.getWebDriver();
        String originalWindow = driver.getWindowHandle();
        Set<String> before = driver.getWindowHandles();

        // Spam click 5 times
        for (int i = 0; i < 5; i++) {
            executeJavaScript("arguments[0].click();", githubButton);
        }
        try {
            Thread.sleep(2500);
        } catch (InterruptedException ignored) {}

        Set<String> after = driver.getWindowHandles();
        int popupCount = after.size() - before.size();

        StepLogger.info("Çoklu spam tıklama sonrası açılan pop-up sayısı: " + popupCount);
        assertThat(popupCount).withFailMessage("Spam tık koruması çalışmadı! Birden fazla popup açıldı: " + popupCount).isLessThanOrEqualTo(1);

        // Cleanup popups
        for (String handle : after) {
            if (!handle.equals(originalWindow)) {
                driver.switchTo().window(handle);
                driver.close();
            }
        }
        driver.switchTo().window(originalWindow);
        StepLogger.pass("PW-061: GitHub Spam tıklama koruması başarıyla doğrulandı (en fazla 1 popup açıldı).");
    }

    @Test(groups = {"smoke", "ui", "external", "repositories"}, description = "PW-108: GitHub Repositories Sayfası Arama, Filtreleme ve Tablo Kontrolleri")
    public void githubRepositoryFilteringAndSearchVerification() {
        StepLogger.step("GitHub Depoları sayfasına gidiliyor ve kontroller doğrulanıyor");
        repositoriesPage.navigateToGithubRepositories(workspaceId);
        repositoriesPage.verifySearchGridListAndRefreshControls(workspaceId);
        repositoriesPage.verifyFilterDropdowns(workspaceId);
        repositoriesPage.verifyTableSelectionsAndRowActions(workspaceId);
        repositoriesPage.verifyPaginationControls(workspaceId);
        StepLogger.pass("PW-108: GitHub Depo arama, filtreleme ve tablo aksiyonları başarıyla doğrulandı.");
    }
}
