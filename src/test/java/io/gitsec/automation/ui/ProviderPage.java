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

    public String getActiveWorkspaceId(String fallbackWorkspaceId) {
        String currentUrl = webdriver().driver().url();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("/(\\d+)/").matcher(currentUrl);
        if (m.find()) {
            return m.group(1);
        }
        return fallbackWorkspaceId;
    }

    public ProviderPage goToAddProviderPage(String workspaceId) {
        String activeWsId = getActiveWorkspaceId(workspaceId);
        StepLogger.step("Sağlayıcı Ekle (Add Provider) sayfasına yönlendiriliyor: /" + activeWsId + "/repositories/add");
        BrowserNavigator.openPath("/" + activeWsId + "/repositories/add");
        
        $$("*").findBy(matchText("(?i).*(Add Provider|Sağlayıcı Ekle).*"))
            .shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    public SelenideElement getGithubProviderCard() {
        SelenideElement cardInMain = $$("main button, main a, main [role='button'], main [data-slot='card'], [role='main'] button, [role='main'] a, [role='main'] [data-slot='card']")
            .filter(visible)
            .findBy(matchText("(?is).*GitHub.*"));

        if (cardInMain.exists() && cardInMain.is(visible)) {
            return cardInMain;
        }

        return $$("main button, main a, [data-slot='card']").filter(visible).findBy(matchText("(?is).*GitHub.*"));
    }

    public SelenideElement getBitbucketProviderCard() {
        SelenideElement cardInMain = $$("main button, main a, main [role='button'], main [data-slot='card'], [role='main'] button, [role='main'] a, [role='main'] [data-slot='card']")
            .filter(visible)
            .findBy(matchText("(?is).*Bitbucket.*"));

        if (cardInMain.exists() && cardInMain.is(visible)) {
            return cardInMain;
        }

        return $$("main button, main a, [data-slot='card']").filter(visible).findBy(matchText("(?is).*Bitbucket.*"));
    }




    public ProviderPage selectGithub() {
        StepLogger.step("GitHub sağlayıcı kartı/butonu tıklanıyor...");
        SelenideElement btn = getGithubProviderCard();
        btn.shouldBe(visible, Duration.ofSeconds(20));

        try {
            btn.scrollIntoView(true);
        } catch (Exception ignored) {}

        String href = null;
        if ("a".equalsIgnoreCase(btn.getTagName())) {
            href = btn.getAttribute("href");
        } else {
            SelenideElement childLink = btn.$("a");
            if (childLink.exists()) {
                href = childLink.getAttribute("href");
            }
        }

        if (href != null && href.contains("github.com")) {
            StepLogger.info("GitHub OAuth bağlantısı pencere olarak açılıyor: " + href);
            executeJavaScript("window.open(arguments[0], '_blank');", href);
            return this;
        }

        try {
            btn.click();
        } catch (Exception e) {
            StepLogger.info("Standart tıklama engellendi, JavaScript force click kullanılıyor...");
            executeJavaScript("arguments[0].click();", btn);
        }
        return this;
    }

    public ProviderPage selectBitbucket() {
        StepLogger.step("Bitbucket sağlayıcı kartı/butonu tıklanıyor...");
        SelenideElement btn = getBitbucketProviderCard();
        btn.shouldBe(visible, Duration.ofSeconds(15));
        try {
            btn.scrollIntoView(true);
            btn.click();
        } catch (Exception e) {
            executeJavaScript("arguments[0].click();", btn);
        }
        return this;
    }


    public boolean isGithubConnected(String workspaceId) {
        if (webdriver().driver().url().contains("/repositories/github")) {
            return true;
        }
        SelenideElement activeBadge = $$("span, div, p, button, td, th")
            .filter(visible)
            .findBy(matchText("(?is).*(Active|Aktif|Connected|Bağlı).*"));
        return activeBadge.is(visible);
    }

    public boolean verifyGithubConnectedWithRetry(String workspaceId, int timeoutSeconds) {
        String activeWsId = getActiveWorkspaceId(workspaceId);
        StepLogger.info("GitHub bağlantısının GitSec paneli üzerinde aktifleştiği ve senkronizasyonun (Syncing -> Active) tamamlandığı doğrulanıyor (" + timeoutSeconds + " saniye bekleniyor)...");

        for (int i = 0; i < Math.max(1, timeoutSeconds / 3); i++) {
            BrowserNavigator.openPath("/" + activeWsId + "/repositories/github");
            try {
                Thread.sleep(2000);
            } catch (InterruptedException ignored) {}

            // 1. Check if Syncing indicator is active and wait for it to finish
            SelenideElement syncingBadge = $$("span, div, p, td, badge")
                .filter(visible)
                .findBy(matchText("(?is).*(Syncing|Senkronize).*"));

            if (syncingBadge.is(visible)) {
                StepLogger.info("⏳ [SENKRONİZASYON] GitHub entegrasyonu şu an senkronize ediliyor (Syncing)... Tamamlanması bekleniyor...");
                try {
                    syncingBadge.shouldBe(hidden, Duration.ofSeconds(30));
                } catch (Exception ignored) {}
            }

            // 2. Check if repositories table or container is loaded
            if (webdriver().driver().url().contains("/repositories/github")) {
                SelenideElement table = $("table, [data-slot='table'], [data-slot='card']");
                if (table.is(visible, Duration.ofSeconds(5))) {
                    StepLogger.pass("🎉 GitHub entegrasyonu ve senkronizasyonu (Syncing -> Active) başarıyla tamamlandı (/repositories/github tablosu aktif).");
                    return true;
                }
            }


            // 3. Check Add Provider page status
            goToAddProviderPage(activeWsId);
            try {
                Thread.sleep(1500);
            } catch (InterruptedException ignored) {}

            if (isGithubConnected(activeWsId)) {
                StepLogger.pass("🎉 GitHub entegrasyonu ve senkronizasyonu başarıyla tamamlandı (Active rozeti görünür).");
                return true;
            }
        }
        return false;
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
                if (uninstallBtn.is(visible)) {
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

    public SelenideElement getBitbucketModal() {
        return $("[role='dialog'], [data-slot='dialog-content']");
    }

    public void clickInstallOnBitbucketModal() {
        StepLogger.info("Bitbucket kurulum modalı içindeki 'Install / Yükle' butonuna tıklanıyor...");
        SelenideElement modal = getBitbucketModal().shouldBe(visible, Duration.ofSeconds(12));
        SelenideElement installBtn = modal.$$("button, input[type='submit']")
            .findBy(matchText("(?is).*(Install|Yükle|Kur).*"));
        installBtn.shouldBe(visible, enabled).click();
    }

    public void clickCancelOnBitbucketModal() {
        StepLogger.info("Bitbucket kurulum modalı içindeki 'Cancel / Vazgeç' butonuna tıklanıyor...");
        SelenideElement modal = getBitbucketModal().shouldBe(visible, Duration.ofSeconds(12));
        SelenideElement cancelBtn = modal.$$("button, [role='button'], a, span")
            .findBy(matchText("(?is).*(Cancel|Kapat|Vazgeç|Dismiss|×).*"));
        cancelBtn.shouldBe(visible, enabled).click();
        modal.shouldBe(hidden, Duration.ofSeconds(5));
    }


    public boolean verifyBitbucketConnectedWithRetry(String workspaceId, int timeoutSeconds) {
        String activeWsId = getActiveWorkspaceId(workspaceId);
        StepLogger.info("Bitbucket bağlantısının GitSec paneli üzerinde aktifleştiği doğrulanıyor (" + timeoutSeconds + " saniye bekleniyor)...");

        for (int i = 0; i < Math.max(1, timeoutSeconds / 3); i++) {
            BrowserNavigator.openPath("/" + activeWsId + "/repositories/bitbucket");
            try {
                Thread.sleep(2000);
            } catch (InterruptedException ignored) {}

            // 1. Check if Syncing indicator is active
            SelenideElement syncingBadge = $$("span, div, p, td, badge")
                .filter(visible)
                .findBy(matchText("(?is).*(Syncing|Senkronize).*"));

            if (syncingBadge.is(visible)) {
                StepLogger.info("⏳ [SENKRONİZASYON] Bitbucket entegrasyonu şu an senkronize ediliyor (Syncing)... Tamamlanması bekleniyor...");
                try {
                    syncingBadge.shouldBe(hidden, Duration.ofSeconds(30));
                } catch (Exception ignored) {}
            }

            // 2. Check if repositories table or container is loaded
            if (webdriver().driver().url().contains("/repositories/bitbucket")) {
                SelenideElement table = $("table, [data-slot='table'], [data-slot='card']");
                if (table.is(visible, Duration.ofSeconds(5))) {
                    StepLogger.pass("🎉 Bitbucket entegrasyonu ve senkronizasyonu başarıyla tamamlandı (/repositories/bitbucket tablosu aktif).");
                    return true;
                }
            }

            // 3. Check Add Provider page status
            goToAddProviderPage(activeWsId);
            try {
                Thread.sleep(1500);
            } catch (InterruptedException ignored) {}

            SelenideElement activeBadge = $$("span, div, p, button, td, th")
                .filter(visible)
                .findBy(matchText("(?is).*(Active|Aktif|Connected|Bağlı).*"));
            if (activeBadge.is(visible)) {
                StepLogger.pass("🎉 Bitbucket entegrasyonu ve senkronizasyonu başarıyla tamamlandı (Active rozeti görünür).");
                return true;
            }
        }
        return false;
    }
}

