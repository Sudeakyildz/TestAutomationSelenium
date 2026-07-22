package io.gitsec.automation.reporting;

import com.codeborne.selenide.WebDriverRunner;
import io.gitsec.automation.browser.BrowserSession;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;

import static com.codeborne.selenide.Selenide.closeWebDriver;

public abstract class UiTestLifecycle {
    @BeforeMethod(alwaysRun = true)
    public void configureBrowser() {
        BrowserSession.configure();
    }

    @AfterMethod(alwaysRun = true)
    public void closeBrowser() {
        if (WebDriverRunner.hasWebDriverStarted()) {
            closeWebDriver();
        }
    }
}

