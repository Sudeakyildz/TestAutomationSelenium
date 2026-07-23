package io.gitsec.automation.ui;

import com.codeborne.selenide.SelenideElement;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;
import static io.gitsec.automation.browser.BrowserNavigator.openPathWithInitScript;

import org.openqa.selenium.Keys;

public final class ForgotPasswordPage {
    private final SelenideElement email = $("input[name='email'], input[type='email']");
    private final SelenideElement submit = $$("button")
        .findBy(matchText("(?i).*(send reset link|send|gönder).*"));

    public ForgotPasswordPage openWithCaptchaTestDouble() {
        openPathWithInitScript("/forgot-password", """
            setInterval(() => {
              if (!window.turnstile || !window.turnstile.isMock) {
                window.turnstile = {
                  isMock: true,
                  render: (_element, options) => {
                    if (options && typeof options.callback === 'function') {
                      queueMicrotask(() => options.callback('mock-turnstile-token'));
                    }
                    return 'mock-turnstile-widget';
                  },
                  reset: () => {},
                  getResponse: () => 'mock-turnstile-token'
                };
              }
              if (!window.grecaptcha || !window.grecaptcha.isMock) {
                window.grecaptcha = {
                  isMock: true,
                  ready: callback => callback(),
                  execute: () => Promise.resolve('mock-recaptcha-token'),
                  getResponse: () => 'mock-recaptcha-token',
                  render: (element, options) => {
                    if (options && typeof options.callback === 'function') {
                      queueMicrotask(() => options.callback('mock-recaptcha-token'));
                    }
                    return 'mock-recaptcha-widget';
                  }
                };
              }
            }, 50);
            """);
        email.shouldBe(visible, Duration.ofSeconds(15)).shouldBe(editable);
        submit.shouldBe(visible, Duration.ofSeconds(15)).shouldBe(enabled, Duration.ofSeconds(15));
        sleep(5000); // Sleep 5s to ensure Next.js has fully hydrated and registered event listeners
        return this;
    }

    public ForgotPasswordPage openFrom(LoginPage loginPage) {
        loginPage.openWithCaptchaTestDouble();
        // Wait for page to stabilize after clean URL reload (basic auth cleanup)
        sleep(2000);
        SelenideElement forgotLink = $("[href='/forgot-password']");
        forgotLink.shouldBe(visible, Duration.ofSeconds(15)).shouldBe(enabled);
        forgotLink.click();
        webdriver().shouldHave(urlContaining("forgot"), Duration.ofSeconds(15));
        // Re-inject captcha mocks on forgot-password page
        executeJavaScript("""
            setInterval(() => {
              if (!window.turnstile || !window.turnstile.isMock) {
                window.turnstile = {
                  isMock: true,
                  render: (_element, options) => {
                    if (options && typeof options.callback === 'function') {
                      queueMicrotask(() => options.callback('mock-turnstile-token'));
                    }
                    return 'mock-turnstile-widget';
                  },
                  reset: () => {},
                  getResponse: () => 'mock-turnstile-token'
                };
              }
              if (!window.grecaptcha || !window.grecaptcha.isMock) {
                window.grecaptcha = {
                  isMock: true,
                  ready: callback => callback(),
                  execute: () => Promise.resolve('mock-recaptcha-token'),
                  getResponse: () => 'mock-recaptcha-token',
                  render: (element, options) => {
                    if (options && typeof options.callback === 'function') {
                      queueMicrotask(() => options.callback('mock-recaptcha-token'));
                    }
                    return 'mock-recaptcha-widget';
                  }
                };
              }
            }, 50);
            """);
        email.shouldBe(visible, Duration.ofSeconds(15))
            .shouldBe(enabled, Duration.ofSeconds(15))
            .shouldBe(editable, Duration.ofSeconds(15));
        return this;
    }

    public ForgotPasswordPage fillEmail(String value) {
        email.shouldBe(visible, Duration.ofSeconds(15));
        if (value == null || value.isEmpty()) {
            email.clear();
        } else {
            String current = email.getValue();
            if (current != null && !current.isEmpty()) {
                email.clear();
            }
            email.setValue(value);
        }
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
        submit.shouldBe(visible, Duration.ofSeconds(15));
        executeJavaScript("""
            window.grecaptcha = {
              ready: callback => callback(),
              execute: () => Promise.resolve('mock-recaptcha-token'),
              getResponse: () => 'mock-recaptcha-token',
              render: (element, options) => {
                if (options && typeof options.callback === 'function') {
                  queueMicrotask(() => options.callback('mock-recaptcha-token'));
                }
                return 'mock-recaptcha-widget';
              }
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
            const button = [...document.querySelectorAll('button')]
              .find(candidate => /send|gönder/i.test(candidate.textContent || ''));
            if (button) {
              button.removeAttribute('disabled');
              button.disabled = false;
            }
            """);
        submit.click();
        return this;
    }

    public ForgotPasswordPage shouldShowSuccess() {
        $$("[role='alert'], [role='status'], [class*='toast'], [id*='toast'], main, form")
            .findBy(matchText("(?i).*(sent|check.*email|receive an email|instructions to reset|gönderildi|başarılı).*"))
            .shouldBe(visible, Duration.ofSeconds(20));
        return this;
    }

    public ForgotPasswordPage shouldShowError(String expectedMessage) {
        $$("[id*='message'], [class*='error'], [class*='destructive'], p, div")
            .findBy(matchText("(?i).*" + expectedMessage + ".*"))
            .shouldBe(visible, Duration.ofSeconds(10));
        return this;
    }

    public ForgotPasswordPage shouldShowToast(String expectedMessage) {
        $$("[role='alert'], [role='status'], [class*='toast'], [id*='toast'], main, form, div, p")
            .findBy(matchText("(?i).*" + expectedMessage.replace(".", "\\.").replace("?", "\\?") + ".*"))
            .shouldBe(visible, Duration.ofSeconds(20));
        return this;
    }
}
