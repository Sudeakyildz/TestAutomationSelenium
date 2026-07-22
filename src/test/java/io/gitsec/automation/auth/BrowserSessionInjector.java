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
        // 1. Open origin root to establish origin for cookies & localStorage
        openPath("/");


        // 2. Set gs_token cookie
        try {
            Cookie tokenCookie = new Cookie.Builder("gs_token", session.token())
                .path("/")
                .isSecure(true)
                .sameSite("Lax")
                .build();
            getWebDriver().manage().addCookie(tokenCookie);
        } catch (Exception e) {
            try {
                Cookie fallbackCookie = new Cookie.Builder("gs_token", session.token())
                    .path("/")
                    .build();
                getWebDriver().manage().addCookie(fallbackCookie);
            } catch (Exception ignored) {}
        }

        // 3. Set LocalStorage auth and tour state with retry
        for (int attempt = 0; attempt < 5; attempt++) {
            try {
                executeJavaScript(
                    "window.localStorage.setItem('gs-auth', arguments[0]);" +
                        "window.localStorage.setItem('gs-tour', arguments[1]);",
                    session.authStateJson(), session.tourStateJson());
                break;
            } catch (Exception e) {
                sleep(400);
            }
        }


        // 4. Navigate directly to authenticated workspace dashboard
        String targetUrl = "/" + session.workspaceId() + "/dashboard";
        openPath(targetUrl);
        com.codeborne.selenide.Selenide.$("main, body").shouldBe(com.codeborne.selenide.Condition.visible, java.time.Duration.ofSeconds(20));
    }



}
