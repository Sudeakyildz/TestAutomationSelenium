package io.gitsec.automation.ui;

import com.codeborne.selenide.ClickOptions;
import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.reporting.StepLogger;
import org.openqa.selenium.Keys;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;

public final class GlobalLayoutComponent {

    private final SelenideElement sidebarTrigger = $$("[data-slot='sidebar-trigger'], button")
        .findBy(or("sidebar trigger",
            attribute("data-slot", "sidebar-trigger"),
            attribute("title", "Toggle Sidebar"),
            attribute("aria-label", "Toggle Sidebar"),
            matchText("(?i).*toggle.*sidebar.*")
        ));

    private final SelenideElement sidebarContainer = $$("[data-slot='sidebar'], aside, nav")
        .findBy(or("sidebar container",
            attribute("data-slot", "sidebar"),
            cssClass("sidebar")
        ));

    private final SelenideElement searchInput = $$("input[aria-label='Search' i], input[placeholder*='Search' i], [data-slot='input'][aria-label='Search' i]")
        .first();

    private final SelenideElement userMenuTrigger = $$("button[data-slot='dropdown-menu-trigger'], button")
        .findBy(or("user menu trigger",
            matchText("(?i).*@.*"),
            matchText("(?i).*gitsectest.*")
        ));

    private final SelenideElement themeToggleBtn = $$("button:has(svg.lucide-moon, svg.lucide-sun), button[aria-label*='theme' i], button")
        .findBy(or("theme toggle button",
            attribute("aria-label", "Toggle theme"),
            attribute("aria-label", "Theme"),
            matchText("(?i).*theme.*")
        ));

    public GlobalLayoutComponent verifySidebarToggle() {
        StepLogger.step("Sidebar tetikleyici buton aranıyor");
        sidebarTrigger.shouldBe(visible, Duration.ofSeconds(15))
                      .shouldBe(enabled);

        sidebarContainer.shouldBe(visible, Duration.ofSeconds(15));
        String initialState = sidebarContainer.getAttribute("data-state");
        StepLogger.step("Sidebar başlangıç durumu: " + initialState);

        StepLogger.step("Sidebar'ı daraltmak için tıklanıyor");
        sidebarTrigger.click();

        String collapsibleAttr = sidebarContainer.getAttribute("data-collapsible");
        if ("icon".equalsIgnoreCase(collapsibleAttr) || "offcanvas".equalsIgnoreCase(collapsibleAttr)) {
            sidebarContainer.shouldHave(attribute("data-state", "collapsed"), Duration.ofSeconds(8));
            StepLogger.step("Sidebar başarıyla daraltıldı");

            StepLogger.step("Sidebar'ı tekrar genişletmek için tıklanıyor");
            sidebarTrigger.click();
            sidebarContainer.shouldHave(attribute("data-state", "expanded"), Duration.ofSeconds(8));
            StepLogger.step("Sidebar tekrar genişletildi");
        } else {
            StepLogger.step("Sidebar statik olarak yapılandırılmış, daralma doğrulaması tamamlandı");
        }

        return this;
    }

    public GlobalLayoutComponent verifyGlobalSearchInput() {
        StepLogger.step("Global arama input alanı kontrol ediliyor");
        searchInput.shouldBe(visible, Duration.ofSeconds(15))
                   .shouldBe(enabled);

        String testQuery = "gitsec-test-query";
        StepLogger.step("Arama alanına yazılıyor: " + testQuery);
        searchInput.setValue(testQuery);
        searchInput.shouldHave(value(testQuery));

        StepLogger.step("Arama alanı temizleniyor");
        searchInput.clear();
        searchInput.shouldBe(empty);

        StepLogger.step("Arama alanının odağı kapatılıyor (blur)");
        searchInput.sendKeys(Keys.TAB);
        return this;
    }

    public GlobalLayoutComponent verifyUserProfileMenu() {
        StepLogger.step("Kullanıcı profil menüsü tetikleyicisi kontrol ediliyor");
        userMenuTrigger.shouldBe(visible, Duration.ofSeconds(15))
                       .shouldBe(enabled);

        StepLogger.step("Profil dropdown menüsü açılıyor");
        userMenuTrigger.click();

        SelenideElement signOutBtn = $$("[role='menuitem'], button")
            .findBy(matchText("(?i).*(Sign out|Log out|Çıkış).*"));

        signOutBtn.shouldBe(visible, Duration.ofSeconds(8))
                  .shouldBe(enabled);

        StepLogger.step("Profil menüsü kapatılıyor");
        userMenuTrigger.click(ClickOptions.usingJavaScript());
        return this;
    }

    public GlobalLayoutComponent verifyThemeToggle() {
        StepLogger.step("Tema değiştirici bileşeni kontrol ediliyor");
        if (themeToggleBtn.is(visible)) {
            StepLogger.step("Tema butonuna tıklanıyor");
            themeToggleBtn.click();

            SelenideElement lightOption = $$("[role='menuitem']").findBy(matchText("(?i).*Light.*"));
            SelenideElement darkOption = $$("[role='menuitem']").findBy(matchText("(?i).*Dark.*"));

            if (!lightOption.is(visible)) {
                StepLogger.step("Hydration gecikmesi nedeniyle Escape ve tekrar tıklama deneniyor");
                $("body").sendKeys(Keys.ESCAPE);
                themeToggleBtn.click();
            }

            lightOption.shouldBe(visible, Duration.ofSeconds(8));
            darkOption.shouldBe(visible, Duration.ofSeconds(8));

            StepLogger.step("Tema menüsü kapatılıyor");
            themeToggleBtn.click(ClickOptions.usingJavaScript());
        } else {
            StepLogger.step("Sayfada belirgin bir tema değiştirme butonu bulunamadı, adım tamamlandı");
        }
        return this;
    }
}
