package io.gitsec.automation.thirdparty;

import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.email.ImapEmailService;
import io.gitsec.automation.reporting.StepLogger;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import io.gitsec.automation.ui.ProviderPage;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Set;


public final class BitbucketLoginPage {

    private final WebDriver popupDriver;

    public BitbucketLoginPage(WebDriver popupDriver) {
        this.popupDriver = popupDriver;
    }

    public boolean loginAndAuthorizeAtlassianViaGoogle(String email, String password) {
        StepLogger.info("Atlassian / Bitbucket pop-up penceresinde GOOGLE SSO FALLBACK akışı başlatılıyor...");
        try {
            popupDriver.switchTo().window(popupDriver.getWindowHandle());
        } catch (Exception ignored) {}

        tryClickGoogleSsoOrDevam(popupDriver);
        return loginAndAuthorizeAtlassian(email, password);
    }

    public boolean loginAndAuthorizeAtlassianWithUninstallSupport(String email, String password, WebDriver mainDriver, ProviderPage providerPage, String workspaceId) {
        try {
            popupDriver.switchTo().window(popupDriver.getWindowHandle());
        } catch (Exception ignored) {}

        boolean hasUninstall = false;
        try {
            List<WebElement> revokeButtons = popupDriver.findElements(By.cssSelector("button[value*='Revoke'], button[name*='revoke'], button[name*='uninstall'], button[id*='revoke'], button[value*='Uninstall'], a[href*='revoke'], button, input[type='submit']"));
            for (WebElement btn : revokeButtons) {
                if (btn.isDisplayed()) {
                    String text = (btn.getText() + " " + btn.getAttribute("value") + " " + btn.getAttribute("id")).toLowerCase(Locale.ENGLISH);
                    if (text.contains("revoke") || text.contains("uninstall") || text.contains("kaldır") || text.contains("iptal")) {
                        hasUninstall = true;
                        break;
                    }
                }
            }
        } catch (Exception ignored) {}

        if (hasUninstall) {
            StepLogger.info("⚠️ [UYARI] Bitbucket uygulaması zaten yetkilendirilmiş durumda. Temiz test akışı için Kaldır/Revoke ediliyor...");
            try {
                WebElement revokeBtn = popupDriver.findElement(By.xpath("//button[contains(.,'Revoke') or contains(.,'Uninstall') or contains(.,'Kaldır')] | //input[contains(@value,'Revoke') or contains(@value,'Uninstall') or contains(@value,'Kaldır')]"));
                ((JavascriptExecutor) popupDriver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", revokeBtn);
                Thread.sleep(800);
                ((JavascriptExecutor) popupDriver).executeScript("arguments[0].click();", revokeBtn);
            } catch (Exception ignored) {}

            try {
                popupDriver.switchTo().alert().accept();
            } catch (Exception ignored) {}

            try {
                Thread.sleep(2500);
                popupDriver.close();
            } catch (Exception ignored) {}

            Set<String> handles = mainDriver.getWindowHandles();
            if (!handles.isEmpty()) {
                mainDriver.switchTo().window(handles.iterator().next());
            }

            StepLogger.info("🔄 [YENİLEME] GitSec Add Provider sayfası yenileniyor ve Bitbucket seçeneği tekrar tıklanıyor...");
            providerPage.goToAddProviderPage(workspaceId);

            Set<String> beforeWindows = mainDriver.getWindowHandles();
            providerPage.selectBitbucket();
            providerPage.clickInstallOnBitbucketModal();

            WebDriverWait wait = new WebDriverWait(mainDriver, Duration.ofSeconds(20));
            wait.until(ExpectedConditions.numberOfWindowsToBe(beforeWindows.size() + 1));

            String newPopupHandle = mainDriver.getWindowHandles().stream()
                .filter(h -> !beforeWindows.contains(h))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Yeni Bitbucket OAuth penceresi açılmadı!"));

            mainDriver.switchTo().window(newPopupHandle);
            StepLogger.info("Yeni temiz Bitbucket OAuth izin penceresi açıldı.");

            BitbucketLoginPage newPopupPage = new BitbucketLoginPage(mainDriver);
            return newPopupPage.loginAndAuthorizeAtlassian(email, password);
        }

        return loginAndAuthorizeAtlassian(email, password);
    }

    public boolean loginAndAuthorizeAtlassian(String email, String password) {


        StepLogger.info("Atlassian / Bitbucket pop-up penceresinde giriş ve yetkilendirme akışı başlatılıyor...");

        try {
            popupDriver.switchTo().window(popupDriver.getWindowHandle());
        } catch (Exception ignored) {}

        WebDriverWait wait = new WebDriverWait(popupDriver, Duration.ofSeconds(15));
        try {
            wait.until(ExpectedConditions.or(
                ExpectedConditions.presenceOfElementLocated(By.name("username")),
                ExpectedConditions.presenceOfElementLocated(By.id("username")),
                ExpectedConditions.presenceOfElementLocated(By.cssSelector("button[id*='grant'], button[name='authorize']"))
            ));
        } catch (Exception ignored) {}

        boolean emailSubmitted = false;
        boolean googleEmailSubmitted = false;



        long startTime = System.currentTimeMillis();
        while (System.currentTimeMillis() - startTime < 60000) {
            boolean isClosed = false;
            try {
                isClosed = popupDriver.getWindowHandles().isEmpty();
            } catch (Exception e) {
                isClosed = true;
            }

            if (isClosed) {
                StepLogger.pass("Bitbucket OAuth pop-up penceresi başarıyla kapandı.");
                return true;
            }

            String currentUrl = "";
            try {
                currentUrl = popupDriver.getCurrentUrl();
            } catch (Exception e) {
                StepLogger.pass("Bitbucket OAuth pop-up penceresi kapatıldı.");
                return true;
            }

            // 1. Atlassian Login Screen (id.atlassian.com)
            if (currentUrl.contains("atlassian.com") || currentUrl.contains("id.atlassian.com")) {
                // Check if reCAPTCHA warning appears
                try {
                    WebElement captchaMsg = popupDriver.findElement(By.xpath("//*[contains(text(),'reCAPTCHA') or contains(text(),'doğrulamasında sorun')]"));
                    if (captchaMsg != null && captchaMsg.isDisplayed()) {
                        StepLogger.info("⚠️ Atlassian reCAPTCHA uyarısı göründü. Google SSO veya Devam butonu ile otomatik geçiliyor...");
                        tryClickGoogleSsoOrDevam(popupDriver);
                    }
                } catch (Exception ignored) {}

                // Fill Username / Email (Only once)
                if (!emailSubmitted) {
                    try {
                        WebElement emailInput = popupDriver.findElement(By.cssSelector("input[name='username'], input#username, input[type='email']"));
                        if (emailInput != null && emailInput.isDisplayed()) {
                            StepLogger.info("Atlassian e-posta adresi giriliyor: " + email);
                            emailInput.clear();
                            emailInput.sendKeys(email);
                            Thread.sleep(500);

                            // Dispatch React input/change events
                            try {
                                ((JavascriptExecutor) popupDriver).executeScript(
                                    "arguments[0].dispatchEvent(new Event('input', { bubbles: true }));" +
                                    "arguments[0].dispatchEvent(new Event('change', { bubbles: true }));", emailInput);
                            } catch (Exception ignored) {}
                            Thread.sleep(500);

                            List<WebElement> submitBtns = popupDriver.findElements(By.xpath(
                                "//button[@id='login-submit'] | //button[@type='submit'] | //button[contains(.,'Devam')] | //button[contains(.,'Continue')]"
                            ));

                            boolean clicked = false;
                            for (WebElement btn : submitBtns) {
                                if (btn.isDisplayed() && btn.isEnabled()) {
                                    try {
                                        ((JavascriptExecutor) popupDriver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", btn);
                                        Thread.sleep(400);
                                        btn.click();
                                        clicked = true;
                                        StepLogger.info("Atlassian 'Devam' butonuna tıklandı.");
                                        break;
                                    } catch (Exception e) {
                                        ((JavascriptExecutor) popupDriver).executeScript("arguments[0].click();", btn);
                                        clicked = true;
                                        StepLogger.info("Atlassian 'Devam' butonuna JS ile tıklandı.");
                                        break;
                                    }
                                }
                            }

                            if (!clicked) {
                                emailInput.sendKeys(org.openqa.selenium.Keys.ENTER);
                                StepLogger.info("Atlassian 'Devam' için Enter tuşuna basıldı.");
                            }

                            emailSubmitted = true;
                            Thread.sleep(2500);
                        }
                    } catch (Exception e) {
                        StepLogger.info("Atlassian e-posta gönderme denemesi: " + e.getMessage());
                    }
                }

                // Check Password Input
                try {
                    WebElement passInput = popupDriver.findElement(By.cssSelector("input[name='password'], input#password, input[type='password']"));
                    if (passInput != null && passInput.isDisplayed()) {
                        StepLogger.info("Atlassian şifresi dolduruluyor...");
                        passInput.clear();
                        passInput.sendKeys(password);
                        Thread.sleep(500);

                        try {
                            ((JavascriptExecutor) popupDriver).executeScript(
                                "arguments[0].dispatchEvent(new Event('input', { bubbles: true }));" +
                                "arguments[0].dispatchEvent(new Event('change', { bubbles: true }));", passInput);
                        } catch (Exception ignored) {}
                        Thread.sleep(500);

                        List<WebElement> loginBtns = popupDriver.findElements(By.xpath(
                            "//button[@id='login-submit'] | //button[@type='submit'] | //button[contains(.,'Giriş')] | //button[contains(.,'Log in')]"
                        ));

                        boolean passClicked = false;
                        for (WebElement btn : loginBtns) {
                            if (btn.isDisplayed() && btn.isEnabled()) {
                                try {
                                    btn.click();
                                    passClicked = true;
                                    break;
                                } catch (Exception e) {
                                    ((JavascriptExecutor) popupDriver).executeScript("arguments[0].click();", btn);
                                    passClicked = true;
                                    break;
                                }
                            }
                        }

                        if (!passClicked) {
                            passInput.sendKeys(org.openqa.selenium.Keys.ENTER);
                        }
                        Thread.sleep(2500);
                    }
                } catch (Exception ignored) {}


                // Check Atlassian Email OTP Code Input
                try {
                    List<WebElement> otpInputs = popupDriver.findElements(By.cssSelector(
                        "input[name='code'], input#code, input[name='verificationCode'], input[name*='code'], input[id*='code'], " +
                        "input[data-testid*='code'], input[data-testid*='otp'], input[name*='otp'], input[id*='otp'], " +
                        "input[autocomplete='one-time-code'], input[type='tel'], input[type='number']"
                    ));

                    if (otpInputs.isEmpty()) {
                        otpInputs = popupDriver.findElements(By.xpath(
                            "//input[not(@type='hidden') and not(@type='password') and not(@type='email') and not(@name='username') and not(@id='username')]"
                        ));
                    }

                    for (WebElement otpInput : otpInputs) {
                        if (otpInput.isDisplayed()) {
                            boolean done = handleAtlassianEmailOtp(otpInput);
                            if (done) break;
                        }
                    }
                } catch (Exception ignored) {}

            }

            // 2. Google Login Screen (accounts.google.com)
            if (currentUrl.contains("accounts.google.com") || currentUrl.contains("google.com")) {
                // A) Account chooser ("Choose an account" / Kayıtlı Hesap Seçimi)
                try {
                    List<WebElement> accounts = popupDriver.findElements(By.cssSelector("div[data-email], div[data-identifier], div[data-account-id], li[data-authuser], div[role='link']"));
                    for (WebElement acc : accounts) {
                        if (acc.isDisplayed() && (acc.getText().toLowerCase().contains("gitsec") || acc.getText().toLowerCase().contains("gmail"))) {
                            StepLogger.info("Kayıtlı Google hesabına tıklanarak oturum açılıyor: " + acc.getText());
                            ((JavascriptExecutor) popupDriver).executeScript("arguments[0].click();", acc);
                            Thread.sleep(3000);
                            break;
                        }
                    }
                } catch (Exception ignored) {}

                // B) Google Email input (#identifierNext)
                if (!googleEmailSubmitted) {
                    try {
                        WebElement googleEmail = popupDriver.findElement(By.cssSelector("input[type='email'], input[name='identifier']"));
                        if (googleEmail != null && googleEmail.isDisplayed()) {
                            StepLogger.info("Google SSO e-posta adresi dolduruluyor: " + email);
                            googleEmail.clear();
                            googleEmail.sendKeys(email);

                            WebElement nextBtn = popupDriver.findElement(By.cssSelector("#identifierNext button, #identifierNext, button#identifierNext"));
                            if (nextBtn != null) {
                                ((JavascriptExecutor) popupDriver).executeScript("arguments[0].click();", nextBtn);
                            } else {
                                googleEmail.sendKeys(org.openqa.selenium.Keys.ENTER);
                            }
                            googleEmailSubmitted = true;
                            Thread.sleep(3000);
                        }
                    } catch (Exception ignored) {}
                }

                // C) Google Password input (#passwordNext)
                try {
                    WebElement googlePass = popupDriver.findElement(By.cssSelector("input[type='password'], input[name='Passwd']"));
                    if (googlePass != null && googlePass.isDisplayed()) {
                        StepLogger.info("Google SSO şifre dolduruluyor...");
                        googlePass.clear();
                        googlePass.sendKeys(password);

                        WebElement passNext = popupDriver.findElement(By.cssSelector("#passwordNext button, #passwordNext, button#passwordNext"));
                        if (passNext != null) {
                            ((JavascriptExecutor) popupDriver).executeScript("arguments[0].click();", passNext);
                        } else {
                            googlePass.sendKeys(org.openqa.selenium.Keys.ENTER);
                        }
                        Thread.sleep(3000);
                    }
                } catch (Exception ignored) {}
            }


            // 2.5 Security prompt / 2-Step verification skip button check ("İki adımlı doğrulamayı kullanmadan devam et")
            try {
                List<WebElement> skipButtons = popupDriver.findElements(By.xpath(
                    "//button[contains(.,'İki adımlı doğrulamayı kullanmadan devam et') or contains(.,'kullanmadan devam et') or contains(.,'Continue without two-step') or contains(.,'Skip for now')] | " +
                    "//a[contains(.,'İki adımlı doğrulamayı kullanmadan devam et') or contains(.,'kullanmadan devam et') or contains(.,'Continue without two-step')] | " +
                    "//input[contains(@value,'kullanmadan devam et')]"
                ));

                for (WebElement btn : skipButtons) {
                    if (btn.isDisplayed()) {
                        StepLogger.info("⚠️ Atlassian Güvenlik İncelemesi ekranı tespit edildi. 'İki adımlı doğrulamayı kullanmadan devam et' butonuna tıklanıyor...");
                        ((JavascriptExecutor) popupDriver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", btn);
                        Thread.sleep(500);
                        try {
                            btn.click();
                        } catch (Exception e) {
                            ((JavascriptExecutor) popupDriver).executeScript("arguments[0].click();", btn);
                        }
                        Thread.sleep(2500);
                        break;
                    }
                }
            } catch (Exception ignored) {}

            // 3. Grant Access / Erişime İzin Ver / Authorize Button Check


            boolean granted = tryClickGrantAccessButton(popupDriver);
            if (granted) {
                StepLogger.pass("Atlassian 'Grant Access / Erişime İzin Ver' butonuna başarıyla tıklandı.");
                try {
                    Thread.sleep(4000);
                } catch (InterruptedException ignored) {}
                return true;
            }

            try {
                Thread.sleep(1500);
            } catch (InterruptedException ignored) {}
        }

        // Verify if popup is closed at the end
        try {
            if (popupDriver.getWindowHandles().isEmpty()) {
                return true;
            }
        } catch (Exception e) {
            return true;
        }

        StepLogger.info("❌ Bitbucket / Atlassian pop-up yetkilendirmesi 60 saniyede tamamlanamadı.");
        return false;
    }

    private boolean tryClickGoogleSsoOrDevam(WebDriver driver) {
        // 1. Try Google SSO button (matching exact text "Google" from screenshot)
        try {
            List<WebElement> googleButtons = driver.findElements(By.xpath("//button[contains(., 'Google')] | //button[contains(@id, 'google')] | //button[contains(@value, 'google')] | //*[@id='google-signin-button'] | //*[@id='social-login-google']"));
            for (WebElement btn : googleButtons) {
                if (btn.isDisplayed()) {
                    StepLogger.info("Atlassian 'Google' ile devam et butonuna tıklanıyor...");
                    ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", btn);
                    Thread.sleep(600);
                    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", btn);
                    Thread.sleep(3000);
                    return true;
                }
            }
        } catch (Exception ignored) {}

        // 2. Try 'Devam' button (matching exact text "Devam" from screenshot)
        try {
            WebElement devamBtn = driver.findElement(By.cssSelector("#login-submit, button[type='submit']"));
            if (devamBtn != null && devamBtn.isDisplayed()) {
                StepLogger.info("Atlassian 'Devam' butonuna tekrar tıklanıyor...");
                ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", devamBtn);
                Thread.sleep(600);
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", devamBtn);
                Thread.sleep(3000);
                return true;
            }
        } catch (Exception ignored) {}

        return false;
    }


    private boolean handleAtlassianEmailOtp(WebElement otpInput) {
        try {
            StepLogger.info("Atlassian E-posta Doğrulama (OTP) ekranı tespit edildi...");
            Instant requestedAt = Instant.now().minusSeconds(120);
            TestEnvironment env = TestEnvironment.current();

            String mailUser = env.githubMailUser();
            String mailPass = env.githubMailPassword();
            String mailHost = env.githubMailHost();
            int mailPort = env.githubMailPort();

            StepLogger.info("IMAP (" + mailHost + ":" + mailPort + ") üzerinden Atlassian OTP e-postası (You're nearly there) bekleniyor...");
            ImapEmailService emailService = new ImapEmailService(mailHost, mailPort, mailUser, mailPass);
            String realOtpCode = emailService.waitForAtlassianOtpCode(Duration.ofSeconds(60), requestedAt);

            otpInput.clear();
            otpInput.sendKeys(realOtpCode);
            try {
                ((JavascriptExecutor) popupDriver).executeScript(
                    "arguments[0].dispatchEvent(new Event('input', { bubbles: true }));" +
                    "arguments[0].dispatchEvent(new Event('change', { bubbles: true }));", otpInput);
            } catch (Exception ignored) {}
            Thread.sleep(500);

            try {
                WebElement verifyBtn = popupDriver.findElement(By.cssSelector("#login-submit, button[type='submit'], input[type='submit']"));
                verifyBtn.click();
            } catch (Exception e) {
                otpInput.sendKeys(org.openqa.selenium.Keys.ENTER);
            }
            StepLogger.pass("IMAP ile alınan Atlassian doğrulama kodu (" + realOtpCode + ") girildi.");
            Thread.sleep(3000);
            return true;
        } catch (Exception e) {
            StepLogger.info("Atlassian OTP kodu girilirken hata veya OTP alanı geçildi: " + e.getMessage());
        }
        return false;
    }


    private boolean tryClickGrantAccessButton(WebDriver driver) {
        try {
            List<WebElement> buttons = driver.findElements(By.cssSelector("button, input[type='submit'], a.btn"));
            for (WebElement btn : buttons) {
                if (btn.isDisplayed()) {
                    String text = btn.getText();
                    String val = btn.getAttribute("value");
                    String id = btn.getAttribute("id");
                    String combined = ((text != null ? text : "") + " " + (val != null ? val : "") + " " + (id != null ? id : "")).toLowerCase(Locale.ENGLISH);

                    if (combined.contains("grant") || combined.contains("authorize") || combined.contains("allow") 
                        || combined.contains("izin") || combined.contains("yetkilendir") || combined.contains("kabul")) {
                        StepLogger.info("Bitbucket 'Grant Access / Erişime İzin Ver' butonu bulundu. Odaklanıp tıklanıyor...");

                        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", btn);
                        Thread.sleep(800);
                        try {
                            btn.click();
                        } catch (Exception e) {
                            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", btn);
                        }
                        return true;
                    }
                }
            }
        } catch (Exception ignored) {}
        return false;
    }
}

