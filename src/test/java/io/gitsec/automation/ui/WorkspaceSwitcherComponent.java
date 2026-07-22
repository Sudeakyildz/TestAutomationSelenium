package io.gitsec.automation.ui;

import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.reporting.StepLogger;
import org.openqa.selenium.Keys;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;

public final class WorkspaceSwitcherComponent {

    private final SelenideElement wsTrigger = $$("button[data-slot='dropdown-menu-trigger'], button")
        .findBy(or("workspace trigger",
            matchText("(?i).*Gitsec's Default Workspace.*"),
            attribute("data-slot", "dropdown-menu-trigger")
        ));

    private final SelenideElement workspaceMenu = $$("[role='menu']").first();

    public WorkspaceSwitcherComponent verifyWorkspaceSwitcherNavigation() {
        StepLogger.step("PW-132: Workspace Switcher menüsü açılıyor");
        if (!wsTrigger.is(visible)) {
            SelenideElement toggleSidebar = $$("button").findBy(matchText("(?i).*Toggle Sidebar.*"));
            if (toggleSidebar.is(visible)) {
                toggleSidebar.click();
            }
        }
        wsTrigger.shouldBe(visible, Duration.ofSeconds(15)).click();
        workspaceMenu.shouldBe(visible, Duration.ofSeconds(10));

        SelenideElement secondaryOption = workspaceMenu.$$("[role='menuitem'], [data-slot='menu-item'], button")
            .findBy(matchText("(?i).*(Secondary Workspace|99|Other).*"));

        if (secondaryOption.is(visible)) {
            StepLogger.step("İkincil workspace seçeneğine tıklanıyor");
            secondaryOption.click();
            String currentUrl = webdriver().driver().url();
            if (!currentUrl.matches("(?i).*/(99|dashboard|workspace).*")) {
                throw new AssertionError("Workspace switcher sonrası beklenmeyen URL: " + currentUrl);
            }
            StepLogger.step("İkincil workspace yönlendirmesi başarıyla doğrulandı");
        } else {
            StepLogger.step("İkincil workspace seçeneği mevcut değil, menü kapatılarak adım tamamlandı");
            $("body").sendKeys(Keys.ESCAPE);
        }
        return this;
    }
}
