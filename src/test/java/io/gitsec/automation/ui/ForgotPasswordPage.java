package io.gitsec.automation.ui;

import com.codeborne.selenide.SelenideElement;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;
import static io.gitsec.automation.browser.BrowserNavigator.openPathWithInitScript;

public final class ForgotPasswordPage {
    private final SelenideElement email = $("input[name='email'], input[type='email']");
    private final SelenideElement submit = $$("button")
        .findBy(matchText("(?i).*(send reset link|send|gönder).*"));

    public ForgotPasswordPage openWithCaptchaTestDouble() {
        openPathWithInitScript("/forgot-password", """
            window.grecaptcha = {
              ready: callback => callback(),
              execute: () => Promise.resolve('mock-recaptcha-token'),
              getResponse: () => 'mock-recaptcha-token'
            };
            window.turnstile = {
              render: (_element, options) => {
                if (options && typeof options.callback === 'function') {
                  queueMicrotask(() => options.callback('mock-turnstile-token'));
                }
                return 'mock-turnstile-widget';
              },
              reset: () => {},
              getResponse: () => 'mock-turnstile-token'
            };
            """);
        email.shouldBe(visible, Duration.ofSeconds(15)).shouldBe(editable);
        return this;
    }

    public ForgotPasswordPage openFrom(LoginPage loginPage) {
        loginPage.openPage();
        $$("a").findBy(matchText("(?i).*(forgot password|şifremi unuttum).*"))
            .shouldBe(visible, enabled)
            .click();
        webdriver().shouldHave(urlContaining("forgot"), Duration.ofSeconds(15));
        email.shouldBe(visible, Duration.ofSeconds(15))
            .shouldBe(enabled, Duration.ofSeconds(15))
            .shouldBe(editable, Duration.ofSeconds(15));
        return this;
    }

    public ForgotPasswordPage fillEmail(String value) {
        email.setValue(value).shouldHave(value(value));
        return this;
    }

    public ForgotPasswordPage installCaptchaTestDouble() {
        executeJavaScript("""
            window.grecaptcha = {
              ready: callback => callback(),
              execute: () => Promise.resolve('mock-recaptcha-token'),
              getResponse: () => 'mock-recaptcha-token'
            };
            window.turnstile = {
              render: (_element, options) => {
                if (options && typeof options.callback === 'function') {
                  queueMicrotask(() => options.callback('mock-turnstile-token'));
                }
                return 'mock-turnstile-widget';
              },
              reset: () => {},
              getResponse: () => 'mock-turnstile-token'
            };
            """);
        return this;
    }

    public ForgotPasswordPage forceSubmit() {
        submit.shouldBe(visible, Duration.ofSeconds(10));
        executeJavaScript("""
            const button = [...document.querySelectorAll('button')]
              .find(candidate => /send|gönder/i.test(candidate.textContent || ''));
            if (!button) throw new Error('Forgot-password submit button was not found');
            button.removeAttribute('disabled');
            button.disabled = false;
            button.click();
            """);
        return this;
    }

    public ForgotPasswordPage shouldShowSuccess() {
        $$("[role='alert'], [role='status'], [class*='toast'], [id*='toast'], main, form")
            .findBy(matchText("(?i).*(sent|check.*email|receive an email|instructions to reset|gönderildi|başarılı).*"))
            .shouldBe(visible, Duration.ofSeconds(20));
        return this;
    }
}
