package io.gitsec.automation.browser;

import com.codeborne.selenide.Configuration;
import com.codeborne.selenide.logevents.SelenideLogger;
import io.gitsec.automation.config.TestEnvironment;
import io.qameta.allure.selenide.AllureSelenide;
import org.openqa.selenium.chrome.ChromeOptions;

import java.nio.file.Files;
import java.nio.file.Path;

public final class BrowserSession {
    private BrowserSession() {}

    public static void configure() {
        TestEnvironment environment = TestEnvironment.current();
        configureChromeDriverOverride();
        Configuration.baseUrl = environment.dashboardBaseUrl().toString();
        Configuration.browser = System.getProperty("browser", "chrome");
        boolean isHeadless = Boolean.parseBoolean(System.getProperty("headless", "false"));
        Configuration.headless = isHeadless;
        Configuration.timeout = Long.parseLong(System.getProperty("ui.timeout.ms", "10000"));
        Configuration.pageLoadTimeout = Long.parseLong(System.getProperty("page.timeout.ms", "20000"));
        Configuration.screenshots = true;
        Configuration.savePageSource = true;
        Configuration.reopenBrowserOnFail = false;
        Configuration.browserSize = System.getProperty("browser.size", "1920x1080");
        Configuration.reportsFolder = "target/selenide-artifacts";
        if ("chrome".equalsIgnoreCase(Configuration.browser)) {
            ChromeOptions options = new ChromeOptions();
            configureChromeBinaryOverride(options);
            options.addArguments("--no-sandbox", "--disable-gpu", "--disable-dev-shm-usage", "--remote-allow-origins=*");
            options.addArguments("--disable-blink-features=AutomationControlled");
            options.setExperimentalOption("excludeSwitches", java.util.Collections.singletonList("enable-automation"));
            options.setExperimentalOption("useAutomationExtension", false);
            options.setPageLoadStrategy(org.openqa.selenium.PageLoadStrategy.NORMAL);


            if (isHeadless) {
                options.addArguments("--headless=new");
            } else {
                options.addArguments("--start-maximized");
            }
            Configuration.browserCapabilities = options;
        }


        SelenideLogger.addListener("allure", new AllureSelenide()
            .screenshots(true)
            .savePageSource(true));
        SelenideLogger.addListener("gitsec-step", new io.gitsec.automation.reporting.SelenideStepListener());
    }



    private static void configureChromeDriverOverride() {
        String configured = System.getProperty("webdriver.chrome.driver");
        if (configured == null || configured.isBlank()) {
            configured = System.getenv("CHROMEDRIVER_PATH");
        }
        if (configured == null || configured.isBlank()) {
            Path localDriver = Path.of(".chrome-testing", "chromedriver-win64", "chromedriver.exe");
            if (Files.isRegularFile(localDriver)) {
                configured = localDriver.toString();
            }
        }
        if (configured == null || configured.isBlank()) {
            return;
        }

        Path driver = Path.of(configured.trim()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(driver)) {
            throw new IllegalStateException("Configured ChromeDriver does not exist: " + driver);
        }
        System.setProperty("webdriver.chrome.driver", driver.toString());
    }

    private static void configureChromeBinaryOverride(ChromeOptions options) {
        String configured = System.getProperty("chrome.binary");
        if (configured == null || configured.isBlank()) {
            configured = System.getenv("CHROME_BINARY_PATH");
        }
        if (configured == null || configured.isBlank()) {
            Path localChrome = Path.of(".chrome-testing", "chrome-win64", "chrome.exe");
            if (Files.isRegularFile(localChrome)) {
                configured = localChrome.toString();
            }
        }
        if (configured == null || configured.isBlank()) return;

        Path binary = Path.of(configured.trim()).toAbsolutePath().normalize();
        if (!Files.isRegularFile(binary)) {
            throw new IllegalStateException("Configured Chrome binary does not exist: " + binary);
        }
        options.setBinary(binary.toFile());
    }
}
