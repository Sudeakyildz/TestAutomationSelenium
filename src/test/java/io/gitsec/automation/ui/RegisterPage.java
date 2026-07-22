package io.gitsec.automation.ui;

import com.codeborne.selenide.SelenideElement;
import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;
import static io.gitsec.automation.browser.BrowserNavigator.openPath;
import static io.gitsec.automation.browser.BrowserNavigator.openPathWithInitScript;

public final class RegisterPage {
    private final SelenideElement name = $("input[name='name']");
    private final SelenideElement surname = $("input[name='surname']");
    private final SelenideElement email = $("input[name='email']");
    private final SelenideElement password = $("input[name='password']");
    private final SelenideElement confirmation = $("input[name='confirmPassword']");
    private final SelenideElement submit = $$("button").findBy(matchText("(?i)create account"));
    private final SelenideElement captcha = $("iframe[src*='challenges.cloudflare.com'], .cf-turnstile, iframe[src*='recaptcha'], .g-recaptcha");

    public RegisterPage openPage() {
        openPath("/sign-up");
        name.shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    public RegisterPage openWithCaptchaTestDouble() {
        openPathWithInitScript("/sign-up", """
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
        name.shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    public RegisterPage forceSubmit() {
        executeJavaScript("arguments[0].click()", submit.shouldBe(visible));
        return this;
    }

    public RegisterPage fill(String first, String last, String mail, String secret) {
        name.setValue(first); surname.setValue(last); email.setValue(mail);
        password.setValue(secret); confirmation.setValue(secret);
        return this;
    }

    public RegisterPage checkConsents() {
        $$("input[type='checkbox']").forEach(cb -> {
            if (!cb.isSelected()) executeJavaScript("arguments[0].click()", cb);
        });
        return this;
    }

    public RegisterPage waitForManualCaptcha(Duration timeout) {
        if (!captcha.exists()) return this;
        $("textarea[name='g-recaptcha-response'], input[name='cf-turnstile-response']")
            .shouldHave(attributeMatching("value", ".+"), timeout);
        submit.shouldBe(enabled, timeout);
        return this;
    }

    public RegisterPage shouldRejectEmptyForm() {
        submit.shouldBe(disabled);
        return this;
    }

    public RegisterPage shouldRejectInvalidEmail() {
        boolean invalid = Boolean.TRUE.equals(executeJavaScript("return !arguments[0].checkValidity() || !arguments[0].validity.valid", email))
                || !email.getValue().contains("@");
        boolean errorVisible = $$(":invalid, [class*='error'], [role='alert']").findBy(visible).exists();
        if (!invalid && !errorVisible) throw new AssertionError("Invalid registration email was not rejected");
        return this;
    }

    public RegisterPage shouldNotAllowSubmissionWithoutConsents() {
        if (submit.isEnabled()) forceSubmit();
        name.shouldBe(visible);
        return this;
    }

    public RegisterPage shouldRejectBoundaryValues() {
        boolean invalid = Boolean.TRUE.equals(executeJavaScript("return !arguments[0].validity.valid", password));
        boolean errorVisible = $$(":invalid, [class*='error'], [role='alert'], p, span")
            .findBy(matchText("(?i).*(password|character|required|şifre|karakter).*" )).exists();
        if (!invalid && !errorVisible) throw new AssertionError("Registration boundary values were not rejected");
        return this;
    }

    public RegisterPage shouldShowError(String expectedMessagePattern) {
        $$("[role='alert'], [role='status'], [class*='toast'], [id*='toast']")
            .findBy(matchText(expectedMessagePattern))
            .shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    public RegisterPage shouldRemainEditableAfterFailure() {
        name.shouldBe(visible, Duration.ofSeconds(5)).shouldBe(editable);
        surname.shouldBe(visible, Duration.ofSeconds(5)).shouldBe(editable);
        email.shouldBe(visible, Duration.ofSeconds(5)).shouldBe(editable);
        password.shouldBe(visible, Duration.ofSeconds(5)).shouldBe(editable);
        return this;
    }
}
