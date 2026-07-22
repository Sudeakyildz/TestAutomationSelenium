package io.gitsec.automation.thirdparty;

import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.auth.OtpService;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.email.ImapEmailService;
import io.gitsec.automation.reporting.StepLogger;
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

public final class GithubLoginPage {
    private final WebDriver popupDriver;

    public GithubLoginPage(WebDriver popupDriver) {
        this.popupDriver = popupDriver;
    }

    public boolean loginAndHandleTwoFactor(String username, String password) {
        StepLogger.info("GitHub popup penceresinde kullanıcı adı ve şifre giriliyor: " + username);

        SelenideElement loginInput = $("input[name='login'], input#login_field");
        if (loginInput.is(visible, Duration.ofSeconds(10))) {
            loginInput.setValue(username);
            $("input[name='password'], input#password").setValue(password);
            $("input[type='submit'][name='commit'], button[type='submit']").click();
            
            try {
                Thread.sleep(2000);
            } catch (InterruptedException ignored) {}
        } else {
            StepLogger.info("GitHub login formu çıkmadı (Oturum zaten açık olabilir).");
        }

        return handleTwoFactorAuthentication();
    }

    public boolean handleTwoFactorAuthentication() {
        SelenideElement otpInput = $("#otp, input[name='otp'], #sudo_email_otp, input[name='sudo_email_otp'], input[name='verification_key'], input[autocomplete='one-time-code']");
        
        if (!otpInput.is(visible, Duration.ofSeconds(8))) {
            StepLogger.info("2FA / OTP doğrulama ekranı tetiklenmedi, direkt izin akışına geçiliyor.");
            return true;
        }

        StepLogger.info("GitHub 2FA / E-posta doğrulama ekranı tespit edildi...");
        Instant requestedAt = Instant.now();
        TestEnvironment env = TestEnvironment.current();

        SelenideElement sendEmailBtn = $$("button, a, input[type='submit']")
            .filter(visible)
            .findBy(com.codeborne.selenide.Condition.matchText("(?is).*(Send a code via email|E-posta ile|verify via email|sudo-send-email).*"));
        if (sendEmailBtn.is(visible)) {
            StepLogger.info("E-posta doğrulama butonuna tıklanıyor...");
            sendEmailBtn.click();
            try {
                Thread.sleep(2000);
            } catch (InterruptedException ignored) {}
        }

        try {
            String mailUser = env.githubMailUser();
            String mailPass = env.githubMailPassword();
            String mailHost = env.githubMailHost();
            int mailPort = env.githubMailPort();

            StepLogger.info("IMAP (" + mailHost + ":" + mailPort + ") üzerinden GitHub OTP e-postası bekleniyor...");
            ImapEmailService emailService = new ImapEmailService(mailHost, mailPort, mailUser, mailPass);
            String realOtpCode = emailService.waitForGithubOtpCode(Duration.ofSeconds(60), requestedAt);

            otpInput.setValue(realOtpCode);
            SelenideElement verifyBtn = $$("button[type='submit'], input[type='submit']")
                .filter(visible)
                .findBy(com.codeborne.selenide.Condition.matchText("(?is).*(Verify|Doğrula|Submit).*"));
            if (verifyBtn.is(visible)) {
                verifyBtn.click();
            } else {
                otpInput.pressEnter();
            }
            StepLogger.pass("IMAP ile alınan doğrulama kodu (" + realOtpCode + ") girildi.");
            return true;
        } catch (Exception e) {
            StepLogger.info("IMAP e-posta doğrulama kodu okunamadı: " + e.getMessage() + ". TOTP deneniyor...");
            return env.googleTotpSecret().map(secret -> {
                String totpCode = OtpService.generateTotp(secret);
                otpInput.setValue(totpCode);
                otpInput.pressEnter();
                StepLogger.pass("TOTP doğrulama kodu girildi.");
                return true;
            }).orElse(false);
        }
    }

    public boolean completePermissionsInstallFlow() {
        StepLogger.info("GitHub Uygulama İzinleri ve Kurulum (Install & Authorize) akışı kontrol ediliyor...");

        try {
            Thread.sleep(2000);
        } catch (InterruptedException ignored) {}

        String currentUrl = popupDriver.getCurrentUrl();
        if (currentUrl.matches("(?i).*settings/installations/(\\d+).*")) {
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(?i)settings/installations/(\\d+)").matcher(currentUrl);
            if (matcher.find()) {
                String instId = matcher.group(1);
                String apiBase = TestEnvironment.current().apiBaseUrl().toString();
                String callbackUrl = apiBase + "/api/installations/callback?installation_id=" + instId + "&setup_action=install";
                StepLogger.info("GitHub kurulum id'si tespit edildi (" + instId + "). Callback URL çağrılıyor: " + callbackUrl);
                popupDriver.get(callbackUrl);
                return true;
            }
        }

        SelenideElement authBtn = $("button[name='authorize'], button#js-oauth-authorize-btn, button.js-oauth-authorize-btn");
        if (authBtn.is(visible, Duration.ofSeconds(8))) {
            StepLogger.info("GitHub OAuth Authorize butonu tıklanıyor...");
            authBtn.click();
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignored) {}
        }

        SelenideElement installAuthorizeBtn = $$("button, input[type='submit']")
            .filter(visible)
            .findBy(com.codeborne.selenide.Condition.matchText("(?is).*(Install\\s*(?:&|and)?\\s*Authorize|Yükle\\s*(?:ve|&)?\\s*Yetkilendir|Install|Yükle).*"));
        if (installAuthorizeBtn.is(visible, Duration.ofSeconds(8))) {
            StepLogger.info("GitHub Uygulama Install & Authorize butonuna tıklanıyor...");
            installAuthorizeBtn.click();
            try {
                Thread.sleep(3000);
            } catch (InterruptedException ignored) {}
        }

        return true;
    }
}
