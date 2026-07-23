package io.gitsec.automation.ui;

import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.config.TestEnvironment;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;
import static io.gitsec.automation.browser.BrowserNavigator.openPath;
import static io.gitsec.automation.browser.BrowserNavigator.openPathWithInitScript;
import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

public final class LoginPage {
    private final SelenideElement email = $("input[name='email'], input[type='email']");
    private final SelenideElement password = $("input[name='password'], input[type='password']");
    private final SelenideElement submit = $$("button").findBy(exactText("Sign in"));
    private final SelenideElement captcha = $("iframe[src*='challenges.cloudflare.com'], .cf-turnstile, iframe[src*='recaptcha'], .g-recaptcha");

    public LoginPage openPage() {
        openPath("/sign-in");
        email.shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    public LoginPage openWithCaptchaTestDouble() {
        openPathWithInitScript("/sign-in", """
            window.jsErrors = [];
            const originalError = console.error;
            console.error = function(...args) {
              window.jsErrors.push(args.map(a => String(a)).join(' '));
              originalError.apply(console, args);
            };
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
        email.shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    public LoginPage fillCredentials(String emailValue, String passwordValue) {
        email.shouldBe(visible, enabled).setValue(emailValue);
        password.shouldBe(visible, enabled).setValue(passwordValue);
        return this;
    }

    public LoginPage submit() {
        submit.shouldBe(visible, enabled).click();
        return this;
    }

    public LoginPage shouldHaveDisabledSubmit() {
        submit.shouldBe(visible, disabled);
        return this;
    }

    public LoginPage installCaptchaTestDouble() {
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
            document.querySelectorAll(
              'textarea[name="g-recaptcha-response"], input[name="cf-turnstile-response"]'
            ).forEach(element => {
              element.value = 'mock-turnstile-token';
              element.dispatchEvent(new Event('input', { bubbles: true }));
              element.dispatchEvent(new Event('change', { bubbles: true }));
            });
            """);
        return this;
    }

    public LoginPage forceSubmitForFailureTest() {
        executeJavaScript("""
            const form = document.querySelector('form');
            if (form) {
                form.requestSubmit();
            } else {
                const button = [...document.querySelectorAll('button')]
                  .find(candidate => candidate.textContent?.trim() === 'Sign in');
                if (!button) throw new Error('Sign in button was not found');
                button.removeAttribute('disabled');
                button.disabled = false;
                button.click();
            }
            """);
        return this;
    }

    public LoginPage shouldShowError(String expectedMessagePattern) {
        $$("[role='alert'], [role='status'], [class*='toast'], [id*='toast']")
            .findBy(matchText(expectedMessagePattern))
            .shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    public LoginPage shouldRemainEditableAfterFailure() {
        email.shouldBe(visible, Duration.ofSeconds(5)).shouldBe(editable);
        password.shouldBe(visible, Duration.ofSeconds(5)).shouldBe(editable);
        return this;
    }

    public boolean hasCaptcha() {
        return captcha.exists();
    }

    public LoginPage waitForManualCaptcha(Duration timeout) {
        if (!hasCaptcha()) return this;
        $("textarea[name='g-recaptcha-response'], input[name='cf-turnstile-response']")
            .shouldHave(attributeMatching("value", ".+"), timeout);
        submit.shouldBe(enabled);
        return this;
    }

    public SelenideElement submitButton() {
        return submit;
    }

    public LoginPage shouldHaveClientSessionFor(String expectedEmail) {
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() -> {
            Object storedEmail = executeJavaScript("""
                const raw = window.localStorage.getItem('gs-auth');
                if (!raw) return null;
                try {
                  const parsed = JSON.parse(raw);
                  return parsed?.state?.auth?.user?.email ?? null;
                } catch (_error) {
                  return null;
                }
                """);
            assertThat(storedEmail).as("gs-auth kullanıcı e-postası").isEqualTo(expectedEmail);
        });
        return this;
    }
}
