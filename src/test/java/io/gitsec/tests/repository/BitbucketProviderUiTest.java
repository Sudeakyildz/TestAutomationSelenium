package io.gitsec.tests.repository;

import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.ProviderPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static org.assertj.core.api.Assertions.assertThat;

@Epic("Repository")
@Feature("Bitbucket Provider Integration")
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

    @Test(groups = {"smoke", "ui", "external", "provider", "bitbucket"}, description = "PW-109: Bitbucket Kurulum Modalı Açma ve İptal Etme Doğrulaması")
    public void userCanOpenAndCancelBitbucketConnectionModal() {
        StepLogger.step("Add Provider sayfasına gidiliyor ve Bitbucket kartı seçiliyor...");
        providerPage.goToAddProviderPage(workspaceId);

        providerPage.selectBitbucket();

        StepLogger.step("Bitbucket entegrasyon modalının açıldığı doğrulanıyor...");
        SelenideElement modal = $("[role='dialog'], [data-slot='dialog-content']")
            .shouldBe(visible, Duration.ofSeconds(12));

        assertThat(modal.text()).withFailMessage("Bitbucket modalı açıldı ancak içerik 'Bitbucket' metnini içermiyor!").containsIgnoringCase("Bitbucket");
        StepLogger.pass("Bitbucket kurulum modalı başarıyla açıldı.");

        StepLogger.step("Modal 'Vazgeç / İptal' butonuna tıklanarak kapatılıyor...");
        SelenideElement cancelBtn = modal.$$("button")
            .findBy(matchText("(?i).*(Cancel|Kapat|Vazgeç|İptal).*"));
        
        cancelBtn.shouldBe(visible, enabled).click();
        modal.shouldBe(hidden, Duration.ofSeconds(8));

        StepLogger.pass("PW-109: Bitbucket entegrasyon modalı başarıyla açılıp iptal edilerek kapatıldı.");
    }
}
