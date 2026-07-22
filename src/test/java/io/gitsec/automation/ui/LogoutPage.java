package io.gitsec.automation.ui;

import java.time.Duration;
import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

public final class LogoutPage {
    public LogoutPage signOut() {
        $$("button[data-slot='dropdown-menu-trigger'], button")
            .findBy(matchText("(?i).*@.*")).shouldBe(visible, Duration.ofSeconds(15))
            .shouldBe(enabled, Duration.ofSeconds(15)).click();
        $$("[role='menuitem']").findBy(matchText("(?i)(sign out|log out|çıkış)"))
            .shouldBe(visible, enabled).click();
        $$("[role='dialog'] button, button").findBy(exactTextCaseSensitive("Sign out"))
            .shouldBe(visible, Duration.ofSeconds(5)).click();
        webdriver().driver().getWebDriver().manage().deleteAllCookies();
        return this;
    }

    public LogoutPage shouldReachLoggedOutRoute() {
        webdriver().shouldHave(urlContaining("sign-in"), Duration.ofSeconds(25));
        return this;
    }
}
