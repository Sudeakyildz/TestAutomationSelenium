package io.gitsec.automation.ui;

import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.WebDriverRunner;
import io.gitsec.automation.browser.BrowserNavigator;
import io.gitsec.automation.reporting.StepLogger;
import org.openqa.selenium.WebDriver;

import java.time.Duration;
import java.util.Set;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;

public final class ProviderPage {

    public ProviderPage goToAddProviderPage(String workspaceId) {
        StepLogger.step("Sağlayıcı Ekle (Add Provider) sayfasına yönlendiriliyor: /" + workspaceId + "/repositories/add");
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/add");
        
        $$("*").findBy(matchText("(?i).*(Add Provider|Sağlayıcı Ekle).*"))
            .shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    public SelenideElement getGithubProviderCard() {
        SelenideElement card = $$("[data-slot='card']")
            .filter(visible)
            .findBy(or("GitHub Card",
                matchText("(?is).*Install the GitSec.*"),
                matchText("(?is).*grant repository permissions.*"),
                matchText("(?is).*Configure App.*"),
                matchText("(?is).*Github.*")
            ));

        if (card.is(visible)) {
            return card;
        }

        SelenideElement paragraph = $$("p, h3, div")
            .filter(visible)
            .findBy(matchText("(?is).*Install the GitSec.*"));

        if (paragraph.is(visible)) {
            return paragraph;
        }

        return $$("svg[data-icon='github']").first().parent();
    }

    public SelenideElement getBitbucketProviderCard() {
        SelenideElement card = $$("[data-slot='card']")
            .filter(visible)
            .findBy(matchText("(?is).*Bitbucket.*"));

        if (card.is(visible)) {
            return card;
        }

        return $$("p, h3, div")
            .filter(visible)
            .findBy(matchText("(?is).*Bitbucket.*"));
    }

    public ProviderPage selectGithub() {
        StepLogger.step("GitHub sağlayıcı kartı/butonu tıklanıyor...");
        SelenideElement btn = getGithubProviderCard();
        btn.shouldBe(visible, Duration.ofSeconds(15)).scrollIntoView("{behavior: 'smooth', block: 'center'}");
        btn.click();
        return this;
    }

    public ProviderPage selectBitbucket() {
        StepLogger.step("Bitbucket sağlayıcı kartı/butonu tıklanıyor...");
        SelenideElement btn = getBitbucketProviderCard();
        btn.shouldBe(visible, Duration.ofSeconds(15)).scrollIntoView("{behavior: 'smooth', block: 'center'}");
        btn.click();
        return this;
    }

    public boolean isGithubConnected(String workspaceId) {
        if (webdriver().driver().url().contains("/repositories/github")) {
            return true;
        }
        SelenideElement activeBadge = $$("span, div, p, button, td, th")
            .filter(visible)
            .findBy(matchText("(?is).*Active.*"));
        return activeBadge.is(visible);
    }

    public void ensureGithubDisconnected(String workspaceId) {
        StepLogger.info("GitHub bağlantı durumu kontrol ediliyor...");
        
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
        try {
            Thread.sleep(1500);
        } catch (InterruptedException ignored) {}

        SelenideElement removeBtn = $$("button, [role='button'], a")
            .filter(visible)
            .findBy(matchText("(?is).*(Remove|Kaldır|Yüklemeyi kaldır).*"));

        if (removeBtn.is(visible) || isGithubConnected(workspaceId)) {
            StepLogger.info("GitHub aktif bağlı durumda. Temiz test için bağlantı kaldırılıyor...");
            if (removeBtn.is(visible)) {
                removeBtn.click();
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException ignored) {}
                SelenideElement confirmBtn = $$("button, [role='button']")
                    .findBy(matchText("(?is).*(Confirm|Remove|Yes|Evet|Kaldır).*"));
                if (confirmBtn.is(visible)) {
                    confirmBtn.click();
                } else {
                    confirm();
                }
                try {
                    Thread.sleep(3000);
                } catch (InterruptedException ignored) {}
            }
        }

        goToAddProviderPage(workspaceId);

        SelenideElement configureAppLink = $$("a, button")
            .filter(visible)
            .findBy(matchText("(?is).*(Configure App).*"));
        if (configureAppLink.is(visible)) {
            StepLogger.info("Add Provider sayfasında 'Configure App' bağlantısı bulundu. GitHub üzerinden Uninstall işlemi başlatılıyor...");
            String href = configureAppLink.getAttribute("href");
            if (href != null && href.contains("github.com/settings/installations")) {
                WebDriver driver = WebDriverRunner.getWebDriver();
                String original = driver.getWindowHandle();
                executeJavaScript("window.open(arguments[0], '_blank');", href);
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ignored) {}
                Set<String> handles = driver.getWindowHandles();
                for (String h : handles) {
                    if (!h.equals(original)) {
                        driver.switchTo().window(h);
                        break;
                    }
                }
                
                // Uninstall on GitHub settings
                SelenideElement uninstallBtn = $$("button, input[type='submit']")
                    .filter(visible)
                    .findBy(matchText("(?is).*(Uninstall|Yüklemeyi kaldır|Kaldır).*"));
                if (uninstallBtn.is(visible, Duration.ofSeconds(8))) {
                    uninstallBtn.click();
                    try {
                        driver.switchTo().alert().accept();
                    } catch (Exception ignored) {}
                    try {
                        Thread.sleep(3000);
                    } catch (InterruptedException ignored) {}
                }

                try {
                    driver.close();
                } catch (Exception ignored) {}
                driver.switchTo().window(original);
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException ignored) {}
                refresh();
            }
        }
    }
}
