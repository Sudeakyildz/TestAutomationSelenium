package io.gitsec.automation.browser;

import io.gitsec.automation.config.TestEnvironment;
import org.openqa.selenium.HasAuthentication;
import org.openqa.selenium.UsernameAndPassword;
import org.openqa.selenium.devtools.HasDevTools;
import org.openqa.selenium.devtools.v150.fetch.Fetch;
import org.openqa.selenium.devtools.v150.fetch.model.AuthChallengeResponse;
import org.openqa.selenium.devtools.v150.fetch.model.RequestPattern;
import org.openqa.selenium.devtools.v150.fetch.model.RequestStage;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;

import static com.codeborne.selenide.Selenide.open;
import static com.codeborne.selenide.WebDriverRunner.getWebDriver;
import static com.codeborne.selenide.WebDriverRunner.hasWebDriverStarted;

public final class BrowserNavigator {
    private static boolean basicAuthInitialized = false;

    private BrowserNavigator() {}

    public static void openPath(String path) {
        openUrl(path);
    }

    public static void openPathWithInitScript(String path, String initScript) {
        if (!hasWebDriverStarted()) {
            open("about:blank");
            basicAuthInitialized = false;
        }
        try {
            var driver = getWebDriver();
            if (driver instanceof HasDevTools browser) {
                var devTools = browser.getDevTools();
                devTools.createSessionIfThereIsNotOne();
                devTools.send(org.openqa.selenium.devtools.v150.page.Page.addScriptToEvaluateOnNewDocument(
                    initScript, Optional.empty(), Optional.empty(), Optional.empty()));
            }
        } catch (Exception ignored) {}
        openUrl(path);
    }

    public static void openUrl(String target) {
        TestEnvironment environment = TestEnvironment.current();

        if (!hasWebDriverStarted()) {
            open("about:blank");
            basicAuthInitialized = false;
        }

        String resolvedUrl = buildTargetUrl(target, environment);
        open(resolvedUrl);

        if (!basicAuthInitialized) {
            basicAuthInitialized = true;
            if (environment.basicAuthUser().isPresent() && environment.basicAuthPassword().isPresent()) {
                String cleanUrl = buildTargetUrl(target, environment);
                open(cleanUrl);
            }
        }
    }

    public static void registerBasicAuth(TestEnvironment environment) {
        // Basic auth is handled via URL credentials on first navigation and cached for subsequent clean URLs.
    }

    private static String buildTargetUrl(String pathOrUrl, TestEnvironment environment) {
        String base = environment.dashboardBaseUrl().toString();
        String fullUrl;
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
            fullUrl = pathOrUrl;
        } else {
            if (base.endsWith("/") && pathOrUrl.startsWith("/")) {
                fullUrl = base + pathOrUrl.substring(1);
            } else if (!base.endsWith("/") && !pathOrUrl.startsWith("/")) {
                fullUrl = base + "/" + pathOrUrl;
            } else {
                fullUrl = base + pathOrUrl;
            }
        }

        if (environment.basicAuthUser().isPresent() && environment.basicAuthPassword().isPresent()) {
            String user = environment.basicAuthUser().get().trim();
            String pass = environment.basicAuthPassword().get().trim();
            if (!user.isBlank() && !pass.isBlank()) {
                String encodedUser = URLEncoder.encode(user, StandardCharsets.UTF_8);
                String encodedPass = URLEncoder.encode(pass, StandardCharsets.UTF_8);

                if (fullUrl.startsWith("https://") && !fullUrl.contains("@")) {
                    return "https://" + encodedUser + ":" + encodedPass + "@" + fullUrl.substring(8);
                } else if (fullUrl.startsWith("http://") && !fullUrl.contains("@")) {
                    return "http://" + encodedUser + ":" + encodedPass + "@" + fullUrl.substring(7);
                }
            }
        }

        return fullUrl;
    }

}
