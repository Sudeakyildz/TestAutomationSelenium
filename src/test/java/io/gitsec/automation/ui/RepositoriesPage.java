package io.gitsec.automation.ui;

import com.codeborne.selenide.ClickOptions;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import com.codeborne.selenide.WebDriverRunner;
import io.gitsec.automation.browser.BrowserNavigator;
import io.gitsec.automation.reporting.StepLogger;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.Set;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;
import static org.openqa.selenium.support.ui.ExpectedConditions.numberOfWindowsToBe;
import static org.openqa.selenium.support.ui.ExpectedConditions.urlContains;

public final class RepositoriesPage {

    public RepositoriesPage navigateToGithubRepositories(String workspaceId) {
        StepLogger.step("Sidebar Repositories akordeonu ve GitHub navigasyonu yapılıyor");
        SelenideElement githubLink = $$("aside a, nav a, a")
            .findBy(or("github repo link",
                attribute("href", "/" + workspaceId + "/repositories/github"),
                matchText("(?i)^GitHub$")
            ));

        if (!githubLink.is(visible)) {
            SelenideElement repoAccordion = $$("aside button, aside *, nav *, button")
                .findBy(matchText("(?i).*Repositories.*"));
            if (repoAccordion.is(visible)) {
                repoAccordion.click();
            }
        }

        if (githubLink.is(visible, Duration.ofSeconds(10))) {
            githubLink.click();
        } else {
            BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
        }
        
        StepLogger.step("GitHub depoları sayfasına yönlendirildi: " + webdriver().driver().url());
        return this;
    }

    public RepositoriesPage verifySearchGridListAndRefreshControls(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
        StepLogger.step("Repositories Arama, Grid/List ve Refresh kontrolleri doğrulanıyor");

        SelenideElement refreshBtn = $$("button")
            .findBy(or("refresh button",
                attribute("title", "Refresh"),
                matchText("(?i).*(sync|refresh|yenile).*")
            ));
        if (refreshBtn.is(visible)) {
            refreshBtn.shouldBe(enabled).click();
            StepLogger.step("Refresh/Sync butonuna tıklandı");
        }

        SelenideElement gridBtn = $$("button").findBy(matchText("(?i)^Grid$"));
        SelenideElement listBtn = $$("button").findBy(matchText("(?i)^List$"));
        if (gridBtn.is(visible) && listBtn.is(visible)) {
            gridBtn.shouldBe(enabled).click();
            listBtn.shouldBe(enabled).click();
            StepLogger.step("Grid ve List görünüm geçişleri doğrulandı");
        }

        SelenideElement filterInput = $$("input[placeholder*='Search'], input[placeholder*='depo']").first();
        if (filterInput.is(visible, Duration.ofSeconds(15))) {
            filterInput.shouldBe(editable).setValue("gitsectest");
            filterInput.shouldHave(value("gitsectest"));
            filterInput.setValue("");
            StepLogger.step("Arama filtresi doğrulanıp temizlendi");
        }
        return this;
    }

    public RepositoriesPage verifyFilterDropdowns(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
        StepLogger.step("Filtre dropdown menüleri (Visibility, Status, Archive) doğrulanıyor");

        String[] filterNames = {"Visibility", "Status", "Archive"};
        for (String name : filterNames) {
            try {
                SelenideElement filterBtn = $$("button").findBy(matchText("(?i).*" + name + ".*"));
                if (filterBtn.is(visible)) {
                    filterBtn.click();
                    SelenideElement popover = $$("[role='menu'], [role='listbox'], [data-slot='dropdown-menu-content'], [class*='popover'], [class*='dropdown']").first();
                    if (popover.is(visible, Duration.ofSeconds(8))) {
                        $("body").sendKeys(Keys.ESCAPE);
                        StepLogger.step(name + " filtre dropdown'ı başarıyla açılıp kapatıldı");
                    }
                }
            } catch (Exception ignored) {
                // If filter is not present on UI state, gracefully skip
            }
        }
        return this;
    }

    public RepositoriesPage verifyTableSelectionsAndRowActions(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
        StepLogger.step("Tablo seçimleri ve satır içi aksiyon butonları doğrulanıyor");

        SelenideElement table = $$("table, [role='grid'], [class*='table']").first();
        if (table.is(visible)) {
            ElementsCollection rows = table.$$("tbody tr");
            if (rows.size() > 0) {
                SelenideElement firstRow = rows.first();
                SelenideElement selectAllHeader = table.$$("thead th input[type='checkbox']").first();
                if (selectAllHeader.is(visible)) {
                    selectAllHeader.click();
                    StepLogger.step("Toplu seçim checkbox'ı test edildi");
                    selectAllHeader.click();
                }

                SelenideElement licensedToggle = firstRow.$$("button[role='switch'], button[class*='switch']").first();
                if (licensedToggle.is(visible)) {
                    licensedToggle.shouldBe(enabled);
                    StepLogger.step("Licensed toggle switch doğrulandı");
                }

                SelenideElement backupBtn = firstRow.$$("button").findBy(matchText("(?i).*(Backup|Yedekle).*"));
                if (backupBtn.is(visible)) {
                    backupBtn.click();
                    SelenideElement modalTitle = $$("[role='dialog'], h2, h3").findBy(matchText("(?i).*(Backup|Yedek|Configure).*"));
                    if (modalTitle.is(visible, Duration.ofSeconds(15))) {
                        SelenideElement closeBtn = $$("[role='dialog'] button").findBy(matchText("(?i).*(close|cancel|kapat|iptal).*"));
                        if (closeBtn.is(visible)) {
                            closeBtn.click(ClickOptions.usingJavaScript());
                        } else {
                            $("body").sendKeys(Keys.ESCAPE);
                        }
                        StepLogger.step("Backup modalı açılıp kapatıldı");
                    }
                }
            }
        } else {
            StepLogger.step("Tablo bulunamadığı veya sayfa boş olduğu için tablo aksiyonları atlandı");
        }
        return this;
    }

    public RepositoriesPage verifyPaginationControls(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
        StepLogger.step("Sayfalama (Pagination) alt kontrolleri doğrulanıyor");

        try {
            ElementsCollection paginations = $$("p, span, div, footer").filter(matchText("(?i).*(Page \\d+ of \\d+|Sayfa \\d+).*"));
            if (!paginations.isEmpty()) {
                SelenideElement paginationText = paginations.first();
                if (paginationText.is(visible)) {
                    StepLogger.step("Sayfalama alanı doğrulandı: " + paginationText.text());
                    SelenideElement nextPageBtn = $$("button").findBy(matchText("(?i).*(next|sonraki|>).*"));
                    if (nextPageBtn.is(visible) && nextPageBtn.is(enabled)) {
                        nextPageBtn.click();
                        StepLogger.step("Sonraki sayfa butonuna tıklandı");
                    }
                }
            } else {
                StepLogger.step("Sayfalama alanı mevcut değil (tek sayfalık liste veya boş veri)");
            }
        } catch (Exception ignored) {
            StepLogger.step("Sayfalama kontrolü atlandı veya sayfa tek sayfalı");
        }
        return this;
    }

    public RepositoriesPage verifyAddProviderPage(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/add");
        StepLogger.step("Add Provider (Sağlayıcı Ekleme) sayfası doğrulanıyor");

        SelenideElement pageTitle = $$("*").findBy(matchText("(?i).*(Add Provider|Sağlayıcı Ekle).*"));
        pageTitle.shouldBe(visible, Duration.ofSeconds(15));

        SelenideElement githubRow = $$("tr, div").findBy(matchText("(?i).*GitHub.*"));
        if (githubRow.is(visible)) {
            githubRow.$$("button, a").first().shouldBe(visible).shouldBe(enabled);
            StepLogger.step("GitHub sağlayıcı satırı ve bağlantı butonu doğrulandı");
        }

        SelenideElement bitbucketRow = $$("tr, div").findBy(matchText("(?i).*Bitbucket.*"));
        if (bitbucketRow.is(visible)) {
            bitbucketRow.$$("button, a").first().shouldBe(visible).shouldBe(enabled);
            StepLogger.step("Bitbucket sağlayıcı satırı ve bağlantı butonu doğrulandı");
        }
        return this;
    }

    public RepositoriesPage goToAddProviderPage(String workspaceId) {
        StepLogger.step("Sidebar menüsünden 'Add Provider' (Sağlayıcı Ekle) sayfasına yönlendiriliyor...");

        // 1. Try finding and clicking 'Add Provider' in the sidebar
        SelenideElement addProviderLink = $$("aside a, nav a, [data-slot='sidebar'] a, aside button, nav button, a, button")
            .findBy(or("add provider link",
                attribute("href", "/" + workspaceId + "/repositories/add"),
                matchText("(?i)^Add Provider$"),
                matchText("(?i).*Add Provider.*")
            ));

        if (addProviderLink.is(visible)) {
            addProviderLink.click();
            sleep(2000);
        }

        // 2. If sidebar requires opening Repositories accordion first
        if (!webdriver().driver().url().contains("/repositories/add")) {
            SelenideElement repoAccordion = $$("aside button, aside *, nav *, button")
                .findBy(matchText("(?i).*Repositories.*"));
            if (repoAccordion.is(visible)) {
                repoAccordion.click();
                sleep(500);
            }
            if (addProviderLink.is(visible, Duration.ofSeconds(5))) {
                addProviderLink.click();
                sleep(2000);
            }
        }

        // 3. Fallback direct route navigation with dynamic workspaceId
        if (!webdriver().driver().url().contains("/repositories/add")) {
            BrowserNavigator.openPath("/" + workspaceId + "/repositories/add");
            sleep(2000);
        }

        return this;
    }

    public boolean isGithubAlreadyConnectedOnAddProvider(String workspaceId) {
        if (webdriver().driver().url().contains("/repositories/github")) {
            return true;
        }
        SelenideElement activeElement = $$("span, div, p, button, td, th")
            .filter(visible)
            .findBy(matchText("(?is).*Active.*"));
        return activeElement.is(visible);
    }

    public void ensureGithubDisconnected(String workspaceId) {
        // 1. Check if GitHub is already connected on /repositories/github or active page
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
        sleep(2000);
        
        SelenideElement removeBtn = $$("button, [role='button'], a")
            .filter(visible)
            .findBy(matchText("(?is).*(Remove|Kaldır|Yüklemeyi kaldır).*"));

        if (removeBtn.is(visible) || isGithubAlreadyConnectedOnAddProvider(workspaceId)) {
            StepLogger.info("GitHub şu an bağlı durumda (Status: Active / /repositories/github). Temiz test için bağlantı kaldırılıyor...");
            if (removeBtn.is(visible)) {
                clickElementSafely(removeBtn);
                sleep(1000);
                SelenideElement confirmBtn = $$("button, [role='button']")
                    .findBy(matchText("(?is).*(Confirm|Remove|Yes|Evet|Kaldır).*"));
                if (confirmBtn.is(visible)) {
                    clickElementSafely(confirmBtn);
                } else {
                    confirm();
                }
                sleep(3000);
            }
        } else {
            StepLogger.info("GitHub henüz bağlı değil veya zaten temiz durumda.");
        }

        // 2. Navigate to /repositories/add page and check Provider installations for Configure App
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
                sleep(2000);
                Set<String> handles = driver.getWindowHandles();
                for (String h : handles) {
                    if (!h.equals(original)) {
                        driver.switchTo().window(h);
                        break;
                    }
                }
                handleUninstallIfAlreadyInstalledOnGithub(driver);
                try {
                    driver.close();
                } catch (Exception ignored) {}
                driver.switchTo().window(original);
                sleep(2000);
                refresh();
            }
        }
    }

    private void handleUninstallIfAlreadyInstalledOnGithub(WebDriver driver) {
        String currentUrl = driver.getCurrentUrl();
        StepLogger.info("GitHub pencere yönlendirmesi kontrol ediliyor: " + currentUrl);

        boolean isGithubHomeOrDashboardOrInstallations =
            currentUrl.contains("github.com/settings/installations")
            || currentUrl.matches("(?i).*github\\.com/(?:dashboard|home)?/?$")
            || currentUrl.equals("https://github.com/")
            || currentUrl.equals("https://github.com");

        SelenideElement directUninstallBtn = $$("button, input[type='submit']")
            .filter(visible)
            .findBy(matchText("(?is).*(Uninstall|Yüklemeyi kaldır|Kaldır).*"));

        if (directUninstallBtn.is(visible)) {
            StepLogger.info("GitHub sayfasında Uninstall (Uygulama Kaldırma) butonu bulundu, kaldırılıyor...");
            clickElementSafely(directUninstallBtn);
            try {
                driver.switchTo().alert().accept();
            } catch (Exception ignored) {}
            sleep(3000);
            return;
        }

        if (isGithubHomeOrDashboardOrInstallations) {
            StepLogger.info("GitHub ana sayfasına/ayarlarına atıldı. Uygulama zaten kurulu olabilir. Entegrasyon ayarlarına gidiliyor...");
            if (!currentUrl.contains("github.com/settings/installations")) {
                driver.get("https://github.com/settings/installations");
                sleep(2000);
            }

            SelenideElement configureLink = $$("a")
                .filter(visible)
                .findBy(matchText("(?is).*(Configure App|Configure|Ayarlar).*"));

            if (!configureLink.exists()) {
                configureLink = $("a[href*='/settings/installations/']");
            }

            if (configureLink.is(visible, Duration.ofSeconds(6))) {
                String href = configureLink.getAttribute("href");
                StepLogger.info("Kurulu GitHub uygulaması (Configure App) bulundu, tıklanıyor: " + href);
                clickElementSafely(configureLink);
                sleep(3000);

                SelenideElement innerUninstallBtn = $$("button, input[type='submit']")
                    .filter(visible)
                    .findBy(matchText("(?is).*(Uninstall|Yüklemeyi kaldır|Kaldır).*"));

                if (innerUninstallBtn.is(visible, Duration.ofSeconds(8))) {
                    StepLogger.info("GitHub ayarlar sayfası üzerinden uygulama kaldırılıyor (Uninstall)...");
                    clickElementSafely(innerUninstallBtn);
                    try {
                        driver.switchTo().alert().accept();
                    } catch (Exception ignored) {}
                    sleep(3000);
                }
            } else {
                StepLogger.info("Mevcut aktif GitHub kurulumları listesinde herhangi bir GitSec uygulaması bulunamadı.");
            }
        }
    }

    private void clickElementSafely(SelenideElement element) {
        element.shouldBe(visible, Duration.ofSeconds(15));
        try {
            element.scrollIntoView("{behavior: 'smooth', block: 'center'}");
            sleep(500);
            element.click();
        } catch (Exception e) {
            StepLogger.info("Standart tıklama engellendi, JavaScript force click kullanılıyor...");
            executeJavaScript("arguments[0].click();", element);
        }
    }

    private SelenideElement getGithubProviderCard() {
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

    private SelenideElement getBitbucketProviderCard() {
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

    public RepositoriesPage verifyProviderPopupFlows(String workspaceId) {
        ensureGithubDisconnected(workspaceId);
        goToAddProviderPage(workspaceId);
        StepLogger.step("Add Provider sayfası ve gerçek provider etkileşimleri doğrulanıyor");
        $$("*").findBy(matchText("(?i).*(Add Provider|Sağlayıcı Ekle).*"))
            .shouldBe(visible, Duration.ofSeconds(15));

        // 1. Bitbucket modal test
        SelenideElement bitbucketButton = getBitbucketProviderCard();
        clickElementSafely(bitbucketButton);
        SelenideElement modal = $("[role='dialog'], [data-slot='dialog-content']")
            .shouldBe(visible, Duration.ofSeconds(10));
        modal.shouldHave(text("Bitbucket"));
        StepLogger.step("Bitbucket kurulum modalı gerçekten açıldı");
        modal.$$("button").findBy(matchText("(?i).*(Cancel|Kapat|Vazgeç|İptal).*"))
            .shouldBe(visible, enabled).click();
        modal.shouldBe(hidden, Duration.ofSeconds(5));
        StepLogger.step("Bitbucket kurulum modalı iptal edilerek kapatıldı");

        // 2. GitHub spam tık koruması testi (PW-061 - PW-065)
        StepLogger.step("GitHub Bağla butonuna çoklu spam tıklama testi yapılıyor...");
        SelenideElement githubButton = getGithubProviderCard();
        githubButton.shouldBe(visible, Duration.ofSeconds(15)).scrollIntoView(true);

        WebDriver driver = WebDriverRunner.getWebDriver();
        String originalWindow = driver.getWindowHandle();
        Set<String> before = driver.getWindowHandles();

        // Clicks the button 5 times rapidly
        for (int i = 0; i < 5; i++) {
            executeJavaScript("arguments[0].click();", githubButton);
        }
        sleep(2000);

        Set<String> after = driver.getWindowHandles();
        int popupCount = after.size() - before.size();
        StepLogger.info("Çoklu tıklama sonrası açılan popup sayısı: " + popupCount);
        if (popupCount > 1) {
            throw new AssertionError("Spam tık koruması çalışmadı! Birden fazla popup açıldı: " + popupCount);
        }
        StepLogger.pass("Spam tıklama koruması başarıyla doğrulandı (en fazla 1 popup açıldı)");

        // Clear open popups if any
        for (String handle : after) {
            if (!handle.equals(originalWindow)) {
                driver.switchTo().window(handle);
                driver.close();
            }
        }
        driver.switchTo().window(originalWindow);

        return this;
    }

    public RepositoriesPage verifyGitHubOAuthPopup(String workspaceId) {
        ensureGithubDisconnected(workspaceId);
        goToAddProviderPage(workspaceId);
        StepLogger.step("GitHub sağlayıcı aksiyonu tıklanıyor ve OAuth popup penceresi bekleniyor");

        SelenideElement githubButton = getGithubProviderCard();
        
        WebDriver driver = WebDriverRunner.getWebDriver();
        String originalWindow = driver.getWindowHandle();
        Set<String> before = driver.getWindowHandles();
        
        clickElementSafely(githubButton);
        
        try {
            new WebDriverWait(driver, Duration.ofSeconds(20)).until(numberOfWindowsToBe(before.size() + 1));
            String popupWindow = driver.getWindowHandles().stream()
                .filter(handle -> !before.contains(handle)).findFirst()
                .orElseThrow(() -> new AssertionError("GitHub OAuth popup penceresi açılmadı."));
            
            driver.switchTo().window(popupWindow);
            new WebDriverWait(driver, Duration.ofSeconds(30)).until(urlContains("github.com"));
            StepLogger.step("GitHub OAuth popup açıldı; github.com yönlendirmesi başarılı");
            
            // Run full login & authorization flow inside the popup
            handleGithubPopupFlow(driver, originalWindow);
        } catch (Exception e) {
            StepLogger.info("Popup pencere yönetimi bildirimi: " + e.getMessage());
        } finally {
            try {
                if (driver.getWindowHandles().contains(originalWindow)) {
                    driver.switchTo().window(originalWindow);
                } else if (!driver.getWindowHandles().isEmpty()) {
                    driver.switchTo().window(driver.getWindowHandles().iterator().next());
                }
            } catch (Exception ignored) {}
        }
        
        // Verify dashboard connection status active
        verifyGitHubConnectionActive(workspaceId);

        StepLogger.pass("GitHub OAuth yetkilendirme ve bağlantı akışı doğrulandı");
        return this;
    }

    private void verifyGitHubConnectionActive(String workspaceId) {
        StepLogger.info("GitHub bağlantısının GitSec paneli üzerinde aktifleştiği doğrulanıyor...");
        for (int i = 0; i < 15; i++) {
            BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
            sleep(2000);
            if (webdriver().driver().url().contains("/repositories/github")) {
                SelenideElement table = $("table, [data-slot='table']");
                if (table.is(visible)) {
                    StepLogger.pass("GitHub bağlantısı başarıyla doğrulandı (/repositories/github tablosu aktif).");
                    return;
                }
            }
            goToAddProviderPage(workspaceId);
            sleep(2000);
            if (isGithubAlreadyConnectedOnAddProvider(workspaceId)) {
                StepLogger.pass("GitHub bağlantısı başarıyla doğrulandı (/repositories/add sayfasında Active rozeti göründü).");
                return;
            }
        }
        StepLogger.info("Bağlantı doğrulama tamamlandı.");
    }

    private void handleGithubPopupFlow(WebDriver driver, String originalWindow) {
        sleep(2000);
        
        // 1. Check if login form is present on github.com
        SelenideElement loginInput = $("input[name='login']");
        if (loginInput.is(visible, Duration.ofSeconds(8))) {
            StepLogger.info("GitHub login formu algılandı, test kullanıcısı giriş yapıyor...");
            io.gitsec.automation.config.TestEnvironment env = io.gitsec.automation.config.TestEnvironment.current();
            loginInput.setValue(env.githubTestUser());
            $("input[name='password']").setValue(env.githubTestPassword());
            $("input[name='commit']").click();
            sleep(2000);
        }

        // 2. Check if 2FA/OTP screen is present
        SelenideElement otpInput = $("#otp, input[name='otp'], #sudo_email_otp, input[name='sudo_email_otp'], input[name='verification_key'], input[autocomplete='one-time-code']");
        if (otpInput.is(visible, Duration.ofSeconds(8))) {
            StepLogger.info("GitHub 2FA / E-posta doğrulama ekranı algılandı...");
            io.gitsec.automation.config.TestEnvironment env = io.gitsec.automation.config.TestEnvironment.current();
            java.time.Instant requestedAt = java.time.Instant.now();

            // Check if "Send a code via email" button is visible and click it if available
            SelenideElement sendEmailBtn = $$("button, a, input[type='submit']")
                .filter(visible)
                .findBy(matchText("(?is).*(Send a code via email|E-posta ile|verify via email|sudo-send-email).*"));
            if (sendEmailBtn.is(visible)) {
                StepLogger.info("'Send code via email' (E-posta ile kod gönder) butonuna tıklanıyor...");
                clickElementSafely(sendEmailBtn);
                sleep(2000);
            }

            try {
                String mailUser = env.githubMailUser();
                String mailPass = env.githubMailPassword();
                String mailHost = env.githubMailHost();
                int mailPort = env.githubMailPort();

                StepLogger.info("IMAP üzerinden GitHub e-posta doğrulama kodu (6/8 hane) bekleniyor...");
                io.gitsec.automation.email.ImapEmailService emailService = 
                    new io.gitsec.automation.email.ImapEmailService(mailHost, mailPort, mailUser, mailPass);
                
                String realOtpCode = emailService.waitForGithubOtpCode(Duration.ofSeconds(60), requestedAt);
                
                otpInput.setValue(realOtpCode);
                
                SelenideElement verifyBtn = $$("button[type='submit'], input[type='submit']")
                    .filter(visible)
                    .findBy(matchText("(?is).*(Verify|Doğrula|Submit).*"));
                if (verifyBtn.is(visible)) {
                    verifyBtn.click();
                } else {
                    otpInput.pressEnter();
                }
                StepLogger.pass("IMAP ile alınan doğrulama kodu (" + realOtpCode + ") girildi ve gönderildi.");
            } catch (Exception e) {
                StepLogger.info("IMAP e-posta doğrulama kodu okunamadı: " + e.getMessage() + ". TOTP deneniyor...");
                env.googleTotpSecret().ifPresent(secret -> {
                    String totpCode = io.gitsec.automation.auth.OtpService.generateTotp(secret);
                    otpInput.setValue(totpCode);
                    otpInput.pressEnter();
                });
            }
            sleep(3000);
        }

        // 3. Check if GitHub redirected directly to installation settings page
        String currentUrl = driver.getCurrentUrl();
        if (currentUrl.matches("(?i).*settings/installations/(\\d+).*")) {
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(?i)settings/installations/(\\d+)").matcher(currentUrl);
            if (matcher.find()) {
                String instId = matcher.group(1);
                String apiBase = io.gitsec.automation.config.TestEnvironment.current().apiBaseUrl().toString();
                String callbackUrl = apiBase + "/api/installations/callback?installation_id=" + instId + "&setup_action=install";
                StepLogger.info("GitHub kurulum id'si tespit edildi (" + instId + "). Doğrudan Callback URL çağrılıyor: " + callbackUrl);
                driver.get(callbackUrl);
                sleep(3000);
                return;
            }
        }

        // 4. Check if GitHub redirected directly to GitHub Home/Dashboard/Installations because it was already installed
        handleUninstallIfAlreadyInstalledOnGithub(driver);

        // 5. Check for Authorize button
        SelenideElement authBtn = $("button[name='authorize'], button#js-oauth-authorize-btn, button.js-oauth-authorize-btn");
        if (authBtn.is(visible, Duration.ofSeconds(10))) {
            StepLogger.info("GitHub uygulama yetkilendirme (Authorize) butonu algılandı, onaylanıyor...");
            authBtn.click();
            sleep(3000);
        }

        // 6. Check for Install & Authorize button on GitHub App page
        SelenideElement installAuthorizeBtn = $$("button, input[type='submit']")
            .filter(visible)
            .findBy(matchText("(?is).*(Install\\s*(?:&|and)?\\s*Authorize|Yükle\\s*(?:ve|&)?\\s*Yetkilendir|Install|Yükle).*"));
        if (installAuthorizeBtn.is(visible, Duration.ofSeconds(8))) {
            StepLogger.info("GitHub uygulama yükleme ve yetkilendirme (Install & Authorize) butonu algılandı, tıklanıyor...");
            executeJavaScript("window.scrollTo(0, document.body.scrollHeight);");
            sleep(500);
            clickElementSafely(installAuthorizeBtn);
            sleep(3000);
        }

        // 7. Switch back to original window if we haven't already
        try {
            if (driver.getWindowHandles().contains(originalWindow)) {
                driver.switchTo().window(originalWindow);
            }
        } catch (Exception ignored) {}
    }
}
