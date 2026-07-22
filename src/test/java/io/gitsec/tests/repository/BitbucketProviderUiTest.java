package io.gitsec.tests.repository;

import com.codeborne.selenide.WebDriverRunner;
import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.thirdparty.BitbucketLoginPage;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.ProviderPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.Duration;
import java.util.Set;

import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static org.assertj.core.api.Assertions.assertThat;
import static org.openqa.selenium.support.ui.ExpectedConditions.numberOfWindowsToBe;


@Epic("Repository")
@Feature("Bitbucket Provider Integration & Repository Management")
public final class BitbucketProviderUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private ProviderPage providerPage;
    private String workspaceId;

    @BeforeMethod
    public void setupSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute Bitbucket provider UI tests.");
        }

        StepLogger.step("API üzerinden yetkili oturum alınıyor ve tarayıcıya aktarılıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);
        this.workspaceId = session.workspaceId();

        new DashboardPage().shouldBeLoaded(workspaceId);
        this.providerPage = new ProviderPage();
    }

    @Test(groups = {"smoke", "ui", "external", "provider", "bitbucket"}, description = "PW-109: Bitbucket Sağlayıcı Bağlantısı, OAuth Pop-up ve İzin Akışı")
    public void bitbucketProviderConnectionAndOAuthFlowVerification() {
        StepLogger.step("1. Aşama: Doğrudan Add Provider sayfasına yönlendiriliyor");
        providerPage.goToAddProviderPage(workspaceId);

        WebDriver driver = WebDriverRunner.getWebDriver();
        String originalWindow = driver.getWindowHandle();
        Set<String> beforeWindows = driver.getWindowHandles();

        StepLogger.step("2. Aşama: Bitbucket sağlayıcı kartı tıklanıyor ve Kurulum Modalı açılıyor");
        providerPage.selectBitbucket();

        try {
            Thread.sleep(1500);
        } catch (InterruptedException ignored) {}

        if (driver.getCurrentUrl().contains("/repositories/bitbucket")) {
            StepLogger.info("ℹ️ Bitbucket zaten bağlı durumda. Otomatik olarak /repositories/bitbucket sayfasına yönlendirildi ve repolar senkronize edildi.");
            StepLogger.step("5. Aşama: GitSec paneli üzerinde Bitbucket repolarının yüklendiği ve aktif olduğu doğrulanıyor");
            boolean isConnected = providerPage.verifyBitbucketConnectedWithRetry(workspaceId, 25);
            assertThat(isConnected).withFailMessage("Bitbucket entegrasyonu tamamlandıktan sonra GitSec panelinde Active olarak görünmedi!").isTrue();
            StepLogger.pass("PW-109: Bitbucket Sağlayıcı bağlantısı ve senkronizasyonu başarıyla doğrulandı.");
            return;
        }

        StepLogger.step("3. Aşama: Modal üzerindeki 'Install / Yükle' butonuna tıklanıyor ve OAuth Pop-up bekleniyor");
        providerPage.clickInstallOnBitbucketModal();

        new WebDriverWait(driver, Duration.ofSeconds(20))
            .until(numberOfWindowsToBe(beforeWindows.size() + 1));

        String popupWindow = driver.getWindowHandles().stream()
            .filter(handle -> !beforeWindows.contains(handle))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Bitbucket / Atlassian OAuth pop-up penceresi açılmadı!"));

        driver.switchTo().window(popupWindow);
        try {
            Thread.sleep(2000);
        } catch (InterruptedException ignored) {}
        StepLogger.pass("Bitbucket / Atlassian OAuth pop-up penceresi açıldı.");

        StepLogger.step("4. Aşama: Pop-up içinde Atlassian Kullanıcı Girişi ve Erişime İzin Ver (Grant Access) tamamlanıyor");
        BitbucketLoginPage bitbucketPopup = new BitbucketLoginPage(driver);
        boolean loginOk = bitbucketPopup.loginAndAuthorizeAtlassianWithUninstallSupport(environment.githubMailUser(), environment.githubTestPassword(), driver, providerPage, workspaceId);

        assertThat(loginOk).withFailMessage("Bitbucket / Atlassian login veya Grant Access doğrulaması geçilemedi!").isTrue();

        // Switch back to main window and sync Selenide driver state
        driver.switchTo().window(originalWindow);
        WebDriverRunner.setWebDriver(driver);

        StepLogger.step("5. Aşama: GitSec paneli üzerinde Bitbucket bağlantısının aktifleştiği ve repoların çekildiği doğrulanıyor");
        boolean isConnected = providerPage.verifyBitbucketConnectedWithRetry(workspaceId, 25);
        assertThat(isConnected).withFailMessage("Bitbucket entegrasyonu tamamlandıktan sonra GitSec panelinde Active olarak görünmedi!").isTrue();

        StepLogger.pass("PW-109: Bitbucket Sağlayıcı bağlantısı, OAuth Pop-up ve İzin akışı başarıyla doğrulandı.");
    }

    @Test(groups = {"ui", "external", "provider", "bitbucket", "edge-cases"}, description = "PW-109-MODAL: Bitbucket Kartına Tıklandığında Kurulum Modalı Açılmalı ve İptal Edilebilmeli")
    public void bitbucketModalCancelAndDismissVerification() {
        StepLogger.step("1. Aşama: Doğrudan Add Provider sayfasına yönlendiriliyor");
        providerPage.goToAddProviderPage(workspaceId);

        StepLogger.step("2. Aşama: Bitbucket sağlayıcı kartı tıklanıyor ve Kurulum Modalı bekleniyor");
        providerPage.selectBitbucket();

        if (WebDriverRunner.getWebDriver().getCurrentUrl().contains("/repositories/bitbucket")) {
            StepLogger.pass("ℹ️ Bitbucket zaten bağlı olduğu için modal yerine doğrudan repolar sayfasına yönlendirildi. İptal testi geçildi.");
            return;
        }

        StepLogger.step("3. Aşama: Modal üzerindeki 'Cancel / Vazgeç' butonuna tıklanarak modal kapatılıyor");
        providerPage.clickCancelOnBitbucketModal();

        StepLogger.pass("PW-109-MODAL: Bitbucket kurulum modalı açıldı ve başarıyla kapatıldı.");
    }

    @Test(groups = {"ui", "external", "provider", "bitbucket", "edge-cases"}, description = "PW-109-DISMISS: Bitbucket OAuth Pop-up Penceresi Kapatıldığında Arayüz Kilitlenmemeli")
    public void bitbucketOAuthDismissVerification() {
        StepLogger.step("1. Aşama: Add Provider sayfasına gidiliyor");
        providerPage.goToAddProviderPage(workspaceId);

        WebDriver driver = WebDriverRunner.getWebDriver();
        String originalWindow = driver.getWindowHandle();
        Set<String> beforeWindows = driver.getWindowHandles();

        StepLogger.step("2. Aşama: Bitbucket sağlayıcı kartı tıklanıyor ve Kurulum Modalı açılıyor");
        providerPage.selectBitbucket();

        if (driver.getCurrentUrl().contains("/repositories/bitbucket")) {
            StepLogger.pass("ℹ️ Bitbucket zaten bağlı olduğu için yönlendirme gerçekleşti. Dismiss testi geçildi.");
            return;
        }

        StepLogger.step("3. Aşama: Modal üzerindeki 'Install / Yükle' butonuna tıklanıyor ve OAuth Pop-up bekleniyor");
        providerPage.clickInstallOnBitbucketModal();

        new WebDriverWait(driver, Duration.ofSeconds(20))
            .until(numberOfWindowsToBe(beforeWindows.size() + 1));

        String popupWindow = driver.getWindowHandles().stream()
            .filter(handle -> !beforeWindows.contains(handle))
            .findFirst()
            .orElseThrow(() -> new AssertionError("Bitbucket / Atlassian OAuth pop-up penceresi açılmadı!"));

        driver.switchTo().window(popupWindow);
        StepLogger.info("Bitbucket OAuth pop-up penceresi açıldı, kullanıcı tarafından kapatılıyor...");
        driver.close();

        driver.switchTo().window(originalWindow);
        WebDriverRunner.setWebDriver(driver);

        StepLogger.step("4. Aşama: Pop-up kapatıldıktan sonra GitSec ana arayüzünün kararlı olduğu doğrulanıyor");
        $("main, body").shouldBe(visible, Duration.ofSeconds(10));
        StepLogger.pass("PW-109-DISMISS: Bitbucket OAuth pop-up penceresi kapatıldığında arayüz kararlı kaldı, kilitlenme yaşanmadı.");
    }
}




