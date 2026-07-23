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
        StepLogger.step("1. Aşama: Doğrudan Add Provider sayfasına yönlendiriliyor: /" + workspaceId + "/repositories/add");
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

        boolean installOk = githubPopup.completePermissionsInstallFlow(driver, providerPage, workspaceId);

        assertThat(installOk).withFailMessage("GitHub Uygulama izin/yükleme akışı tamamlanamadı!").isTrue();

        // Switch back to main dashboard window cleanly and sync Selenide driver state
        driver.switchTo().window(originalWindow);
        WebDriverRunner.setWebDriver(driver);


        StepLogger.step("5. Aşama: GitSec paneli üzerinde GitHub bağlantısının aktifleştiği doğrulanıyor");
        boolean isConnected = providerPage.verifyGithubConnectedWithRetry(workspaceId, 25);
        assertThat(isConnected).withFailMessage("GitHub entegrasyonu tamamlandıktan sonra GitSec panelinde Active olarak görünmedi!").isTrue();


        StepLogger.pass("PW-107: GitHub Sağlayıcı bağlantısı, OAuth Pop-up ve İzin akışı başarıyla doğrulandı.");
    }

    @Test(groups = {"ui", "external", "provider", "github", "edge-cases"}, description = "PW-108-SPAM: GitHub Bağlantı Butonuna Çoklu Spam Tıklama Yapıldığında Tek Bir OAuth Penceresi Açılmalı")
    public void githubProviderConnectionSpamClickVerification() {
        StepLogger.step("1. Aşama: Add Provider sayfasına gidiliyor");
        providerPage.goToAddProviderPage(workspaceId);

        WebDriver driver = WebDriverRunner.getWebDriver();
        Set<String> beforeWindows = driver.getWindowHandles();

        StepLogger.step("2. Aşama: GitHub 'Bağla' butonuna 5 kez üst üste çoklu spam tıklama yapılıyor");
        for (int i = 0; i < 5; i++) {
            try {
                providerPage.selectGithub();
            } catch (Exception ignored) {}
        }

        try {
            Thread.sleep(3000);
        } catch (InterruptedException ignored) {}

        Set<String> afterWindows = driver.getWindowHandles();
        int newlyOpenedPopups = afterWindows.size() - beforeWindows.size();
        StepLogger.info("Spam tıklamalar sonrası açılan yeni pop-up pencere sayısı: " + newlyOpenedPopups);

        assertThat(newlyOpenedPopups).withFailMessage("Mükerrer tıklamada birden fazla pop-up açıldı! Açılan pop-up: " + newlyOpenedPopups).isLessThanOrEqualTo(1);

        for (String handle : afterWindows) {
            if (!beforeWindows.contains(handle)) {
                try {
                    driver.switchTo().window(handle);
                    driver.close();
                } catch (Exception ignored) {}
            }
        }
        driver.switchTo().window(beforeWindows.iterator().next());
        WebDriverRunner.setWebDriver(driver);

        StepLogger.pass("PW-108-SPAM: Spam tıklama koruması doğrulandı. Birden fazla OAuth penceresi açılması engellendi.");
    }

    @Test(groups = {"ui", "external", "provider", "github", "edge-cases"}, description = "PW-108-DISMISS: GitHub OAuth Pop-up Penceresi Kapatıldığında Arayüz Kilitlenmemeli")
    public void githubProviderOAuthDismissVerification() {
        StepLogger.step("1. Aşama: Add Provider sayfasına gidiliyor");
        providerPage.goToAddProviderPage(workspaceId);

        WebDriver driver = WebDriverRunner.getWebDriver();
        String originalWindow = driver.getWindowHandle();
        Set<String> beforeWindows = driver.getWindowHandles();

        StepLogger.step("2. Aşama: GitHub sağlayıcı kartına tıklanarak OAuth pop-up açılması sağlanıyor");
        providerPage.selectGithub();

        new WebDriverWait(driver, Duration.ofSeconds(20))
            .until(numberOfWindowsToBe(beforeWindows.size() + 1));

        String popupWindow = driver.getWindowHandles().stream()
            .filter(handle -> !beforeWindows.contains(handle))
            .findFirst()
            .orElseThrow(() -> new AssertionError("GitHub OAuth pop-up penceresi açılmadı!"));

        driver.switchTo().window(popupWindow);
        StepLogger.info("OAuth pop-up penceresi açıldı, kullanıcı tarafından kapatılıyor...");
        driver.close();

        driver.switchTo().window(originalWindow);
        WebDriverRunner.setWebDriver(driver);

        StepLogger.step("3. Aşama: Pop-up kapatıldıktan sonra GitSec ana arayüzünün kararlı olduğu doğrulanıyor");
        $("main, body").shouldBe(visible, Duration.ofSeconds(10));
        StepLogger.pass("PW-108-DISMISS: OAuth pop-up penceresi kapatıldığında arayüz kararlı kaldı, kilitlenme yaşanmadı.");
    }
}


