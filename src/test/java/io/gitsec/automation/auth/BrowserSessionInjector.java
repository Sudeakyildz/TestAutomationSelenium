package io.gitsec.automation.auth;

import io.gitsec.automation.config.TestEnvironment;
import org.openqa.selenium.Cookie;

import static com.codeborne.selenide.Selenide.executeJavaScript;
import static com.codeborne.selenide.Selenide.open;
import static com.codeborne.selenide.Selenide.sleep;
import static com.codeborne.selenide.WebDriverRunner.getWebDriver;
import static io.gitsec.automation.browser.BrowserNavigator.openPath;

public final class BrowserSessionInjector {
    private final TestEnvironment environment;

    public BrowserSessionInjector(TestEnvironment environment) {
        this.environment = environment;
    }

    public void apply(AuthenticatedSession session) {
        String dashboardPath = "/" + session.workspaceId() + "/dashboard";
        openPath(dashboardPath);
        com.codeborne.selenide.Selenide.$("body").shouldBe(com.codeborne.selenide.Condition.visible, java.time.Duration.ofSeconds(15));

        try {
            Cookie tokenCookie = new Cookie.Builder("gs_token", session.token())
                .domain(".gitsec.io")
                .path("/")
                .isSecure(true)
                .sameSite("Lax")
                .build();
            getWebDriver().manage().addCookie(tokenCookie);
        } catch (Exception e) {
            try {
                Cookie fallbackCookie = new Cookie.Builder("gs_token", session.token())
                    .path("/")
                    .isSecure(true)
                    .sameSite("Lax")
                    .build();
                getWebDriver().manage().addCookie(fallbackCookie);
            } catch (Exception ignored) {}
        }

        executeJavaScript(
            "window.localStorage.setItem('gs-auth', arguments[0]);" +
                "window.localStorage.setItem('gs-tour', arguments[1]);",
            session.authStateJson(), session.tourStateJson());

        com.codeborne.selenide.Selenide.refresh();
        com.codeborne.selenide.Selenide.$("body").shouldBe(com.codeborne.selenide.Condition.visible, java.time.Duration.ofSeconds(15));
        sleep(2000);
    }

}
