package io.gitsec.automation.browser;

import io.gitsec.automation.reporting.StepLogger;

import java.util.Set;

import static com.codeborne.selenide.Selenide.switchTo;
import static com.codeborne.selenide.Selenide.webdriver;

public final class OAuthWindowHandler {
    public static String openOAuthPopupAndGetUrl(Runnable triggerAction) {
        String mainWindow = webdriver().driver().getWebDriver().getWindowHandle();
        Set<String> existingWindows = webdriver().driver().getWebDriver().getWindowHandles();

        triggerAction.run();

        for (String windowHandle : webdriver().driver().getWebDriver().getWindowHandles()) {
            if (!existingWindows.contains(windowHandle)) {
                switchTo().window(windowHandle);
                String popupUrl = webdriver().driver().getWebDriver().getCurrentUrl();
                StepLogger.info("OAuth penceresi yakalandı: " + popupUrl);
                switchTo().window(mainWindow);
                return popupUrl;
            }
        }

        StepLogger.info("Ayrı OAuth penceresi açılmadı, mevcut sekmede yönlendirme kontrol ediliyor");
        return webdriver().driver().getWebDriver().getCurrentUrl();
    }
}
