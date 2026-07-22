package io.gitsec.tests.authentication;

import io.gitsec.automation.auth.*;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.LogoutPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.time.Duration;
import static com.codeborne.selenide.Selenide.open;
import static com.codeborne.selenide.Selenide.webdriver;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

@Epic("Authentication")
@Feature("Logout")
public final class LogoutUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "critical", "ui", "external", "authenticated"})
    public void protectedPageIsBlockedAfterLogout() {
        if (!environment.runExternal()) throw new SkipException("Set RUN_EXTERNAL=true to execute logout tests.");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);
        new LogoutPage().signOut().shouldReachLoggedOutRoute();
        open("/" + session.workspaceId() + "/dashboard");
        webdriver().shouldHave(urlContaining("sign-in"), Duration.ofSeconds(20));
    }
}
