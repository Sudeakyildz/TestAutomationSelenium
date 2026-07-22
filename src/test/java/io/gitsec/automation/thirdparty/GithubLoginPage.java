package io.gitsec.automation.thirdparty;

import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.auth.OtpService;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.email.ImapEmailService;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.ui.ProviderPage;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.time.Instant;
import java.util.Set;

import static com.codeborne.selenide.Condition.enabled;
import static com.codeborne.selenide.Condition.visible;
import static com.codeborne.selenide.Selenide.$;
import static com.codeborne.selenide.Selenide.$$;
import static com.codeborne.selenide.Selenide.executeJavaScript;
import static com.codeborne.selenide.Selenide.sleep;

public final class GithubLoginPage {

    private final WebDriver popupDriver;

    public GithubLoginPage(WebDriver popupDriver) {
        this.popupDriver = popupDriver;
    }

    public boolean loginAndHandleTwoFactor(String username, String password) {
        StepLogger.info("GitHub popup penceresinde kullanıcı adı ve şifre giriliyor: " + username);

        try {
            popupDriver.switchTo().window(popupDriver.getWindowHandle());
        } catch (Exception ignored) {}

        WebDriverWait wait = new WebDriverWait(popupDriver, Duration.ofSeconds(15));
        try {
            wait.until(ExpectedConditions.or(
                ExpectedConditions.presenceOfElementLocated(By.name("login")),
                ExpectedConditions.presenceOfElementLocated(By.id("login_field")),
                ExpectedConditions.presenceOfElementLocated(By.name("otp")),
                ExpectedConditions.presenceOfElementLocated(By.cssSelector("button[name='authorize'], button#js-oauth-authorize-btn"))
            ));
        } catch (Exception ignored) {}

        try {
            org.openqa.selenium.WebElement loginInput = popupDriver.findElement(By.cssSelector("input[name='login'], input#login_field"));
            if (loginInput != null && loginInput.isDisplayed()) {
                loginInput.clear();
                loginInput.sendKeys(username);

                org.openqa.selenium.WebElement passInput = popupDriver.findElement(By.cssSelector("input[name='password'], input#password"));
                passInput.clear();
                passInput.sendKeys(password);

                org.openqa.selenium.WebElement submitBtn = popupDriver.findElement(By.cssSelector("input[type='submit'][name='commit'], button[type='submit']"));
                submitBtn.click();
                StepLogger.pass("GitHub giriş formu dolduruldu ve Sign in butonuna tıklandı.");

                try {
                    Thread.sleep(2500);
                } catch (InterruptedException ignored) {}
            } else {
                StepLogger.info("GitHub login formu görünür değil (oturum zaten açık olabilir veya doğrudan izin akışında).");
            }
        } catch (Exception e) {
            StepLogger.info("GitHub login formu kontrol edilirken oturum açık varsayıldı: " + e.getMessage());
        }

        return handleTwoFactorAuthentication();
    }

    public boolean handleTwoFactorAuthentication() {
        try {
            popupDriver.switchTo().window(popupDriver.getWindowHandle());
        } catch (Exception ignored) {}

        try {
            org.openqa.selenium.WebElement otpInput = popupDriver.findElement(By.cssSelector("#otp, input[name='otp'], #sudo_email_otp, input[name='sudo_email_otp'], input[name='verification_key'], input[autocomplete='one-time-code']"));
            if (otpInput != null && otpInput.isDisplayed()) {
                StepLogger.info("GitHub 2FA / E-posta doğrulama ekranı tespit edildi...");
                Instant requestedAt = Instant.now();
                TestEnvironment env = TestEnvironment.current();

                try {
                    org.openqa.selenium.WebElement sendEmailBtn = popupDriver.findElement(By.cssSelector("button[data-action*='send-email'], input[value*='email']"));
                    if (sendEmailBtn != null && sendEmailBtn.isDisplayed()) {
                        sendEmailBtn.click();
                        Thread.sleep(2000);
                    }
                } catch (Exception ignored) {}

                String mailUser = env.githubMailUser();
                String mailPass = env.githubMailPassword();
                String mailHost = env.githubMailHost();
                int mailPort = env.githubMailPort();

                StepLogger.info("IMAP (" + mailHost + ":" + mailPort + ") üzerinden GitHub OTP e-postası bekleniyor...");
                ImapEmailService emailService = new ImapEmailService(mailHost, mailPort, mailUser, mailPass);
                String realOtpCode = emailService.waitForGithubOtpCode(Duration.ofSeconds(60), requestedAt);

                otpInput.clear();
                otpInput.sendKeys(realOtpCode);

                try {
                    org.openqa.selenium.WebElement verifyBtn = popupDriver.findElement(By.cssSelector("button[type='submit'], input[type='submit']"));
                    verifyBtn.click();
                } catch (Exception e) {
                    otpInput.sendKeys(org.openqa.selenium.Keys.ENTER);
                }
                StepLogger.pass("IMAP ile alınan doğrulama kodu (" + realOtpCode + ") girildi.");
                return true;
            }
        } catch (Exception e) {
            StepLogger.info("2FA / OTP alanı bulunamadı (Doğrudan izin akışına geçiliyor).");
        }

        return true;
    }

    public boolean completePermissionsInstallFlow(WebDriver mainDriver, ProviderPage providerPage, String workspaceId) {

        StepLogger.info("GitHub Uygulama İzinleri ve Kurulum (Install & Authorize) akışı kontrol ediliyor...");

        try {
            popupDriver.switchTo().window(popupDriver.getWindowHandle());
        } catch (Exception ignored) {}

        try {
            Thread.sleep(3000);
        } catch (InterruptedException ignored) {}

        try {
            ((org.openqa.selenium.JavascriptExecutor) popupDriver).executeScript("window.scrollTo(0, document.body.scrollHeight);");
            Thread.sleep(1000);
        } catch (Exception ignored) {}

        // 1. Varsa Uninstall (Kaldır) butonunu bul (Eğer önceden kuruluysa aşağı kaydır ve kaldır)
        boolean hasUninstall = false;
        try {
            org.openqa.selenium.WebElement uninstallBtn = popupDriver.findElement(By.cssSelector("button[value*='Uninstall'], input[value*='Uninstall'], button[name='uninstall']"));
            if (uninstallBtn != null && uninstallBtn.isDisplayed()) {
                hasUninstall = true;
            }
        } catch (Exception ignored) {}

        if (hasUninstall) {
            StepLogger.info("⚠️ [UYARI] GitHub uygulaması zaten kurulu durumda. Temiz akış için Uninstall ediliyor...");
            try {
                org.openqa.selenium.WebElement uninstallBtn = popupDriver.findElement(By.cssSelector("button[value*='Uninstall'], input[value*='Uninstall'], button[name='uninstall']"));
                ((org.openqa.selenium.JavascriptExecutor) popupDriver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", uninstallBtn);
                Thread.sleep(1000);
                ((org.openqa.selenium.JavascriptExecutor) popupDriver).executeScript("arguments[0].click();", uninstallBtn);
            } catch (Exception ignored) {}

            try {
                popupDriver.switchTo().alert().accept();
            } catch (Exception ignored) {}

            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignored) {}

            try {
                popupDriver.close();
            } catch (Exception ignored) {}

            Set<String> handles = mainDriver.getWindowHandles();
            if (!handles.isEmpty()) {
                mainDriver.switchTo().window(handles.iterator().next());
            }

            StepLogger.info("🔄 [YENİLEME] GitSec Add Provider sayfası yenileniyor ve GitHub seçeneği tekrar tıklanıyor...");
            providerPage.goToAddProviderPage(workspaceId);

            Set<String> beforeWindows = mainDriver.getWindowHandles();
            providerPage.selectGithub();

            WebDriverWait wait = new WebDriverWait(mainDriver, Duration.ofSeconds(20));
            wait.until(ExpectedConditions.numberOfWindowsToBe(beforeWindows.size() + 1));

            String newPopupHandle = mainDriver.getWindowHandles().stream()
                .filter(h -> !beforeWindows.contains(h))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Yeni GitHub OAuth penceresi açılmadı!"));

            mainDriver.switchTo().window(newPopupHandle);
            wait.until(ExpectedConditions.urlContains("github.com"));

            StepLogger.info("Yeni temiz OAuth izin penceresi açıldı. Sayfa yüklenmesi bekleniyor...");
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignored) {}

            return clickInstallAndAuthorizeOnPopup(mainDriver);
        }

        return clickInstallAndAuthorizeOnPopup(popupDriver);
    }

    private boolean clickInstallAndAuthorizeOnPopup(WebDriver driver) {
        StepLogger.info("Akıllı Buton Tespiti: Önce ekrandaki görünür alanda buton aranıyor...");

        try {
            Thread.sleep(1500);
        } catch (InterruptedException ignored) {}

        // 1. Önce ekran görünür alanında doğrudan dene (Scroll gerektirmiyorsa anında tıkla)
        if (tryFindAndClickButton(driver, false)) {
            return true;
        }

        // 2. Görünür alanda yoksa: Sayfayı kademeli aşağı kaydırarak ara (Scroll-to-find)
        StepLogger.info("  -> Buton üst görünür alanda bulunamadı. Sayfa aşağı kaydırılarak taranıyor...");
        for (int step = 1; step <= 4; step++) {
            try {
                ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("window.scrollBy(0, 350);");
                Thread.sleep(600);

                if (tryFindAndClickButton(driver, true)) {
                    return true;
                }
            } catch (Exception ignored) {}
        }

        // 3. Fallback: Ekranın en altına kaydırıp submit butonuna bas
        try {
            ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("window.scrollTo(0, document.body.scrollHeight);");
            Thread.sleep(800);
            org.openqa.selenium.WebElement submitBtn = driver.findElement(By.cssSelector("button[type='submit'], input[type='submit']"));
            if (submitBtn != null && submitBtn.isDisplayed()) {
                StepLogger.info("Pop-up submit butonuna tıklanıyor...");
                ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'}); arguments[0].click();", submitBtn);
                Thread.sleep(4000);
            }
        } catch (Exception ignored) {}

        return true;
    }

    private boolean tryFindAndClickButton(WebDriver driver, boolean wasScrolled) {
        try {
            java.util.List<org.openqa.selenium.WebElement> buttons = driver.findElements(By.cssSelector("button[type='submit'], input[type='submit'], button[name='authorize'], button.js-oauth-authorize-btn, button"));
            for (org.openqa.selenium.WebElement btn : buttons) {
                if (btn.isDisplayed()) {
                    String text = btn.getText();
                    String val = btn.getAttribute("value");
                    String combined = ((text != null ? text : "") + " " + (val != null ? val : "")).toLowerCase(java.util.Locale.ENGLISH);

                    if (combined.contains("install") || combined.contains("authorize") || combined.contains("yükle") || combined.contains("yetkilendir")) {
                        String locationText = wasScrolled ? "sayfa aşağı kaydırıldıktan sonra" : "ekranın görünür alanında";
                        StepLogger.info("🎉 GitHub Install & Authorize butonu " + locationText + " bulundu ('" + combined.trim() + "'). Tıklanıyor...");

                        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", btn);
                        Thread.sleep(800);
                        try {
                            btn.click();
                        } catch (Exception e) {
                            ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].click();", btn);
                        }
                        StepLogger.pass("Install & Authorize butonuna başarıyla tıklandı.");
                        Thread.sleep(4000);
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {}
        return false;
    }


    public boolean completePermissionsInstallFlow() {
        return completePermissionsInstallFlow(popupDriver, new ProviderPage(), "");
    }
}

