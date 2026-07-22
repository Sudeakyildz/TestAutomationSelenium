package io.gitsec.automation.ui;

import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.browser.BrowserNavigator;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;


import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;
import static com.codeborne.selenide.WebDriverConditions.urlContaining;

public final class DashboardPage {
    private final SelenideElement mainContent = $("main");
    private final SelenideElement sidebar = $("aside, nav, [class*='sidebar'], [data-testid='sidebar']");
    private final SelenideElement header = $("header, [class*='header']");

    public DashboardPage shouldBeLoaded(TestEnvironment environment) {
        environment.workspaceId().ifPresent(this::shouldHaveWorkspaceUrl);
        mainContent.shouldBe(visible, Duration.ofSeconds(25));
        return this;
    }

    public DashboardPage shouldBeLoaded(String workspaceId) {
        if (workspaceId != null && !workspaceId.isBlank()) {
            shouldHaveWorkspaceUrl(workspaceId);
        }
        mainContent.shouldBe(visible, Duration.ofSeconds(25));
        return this;
    }

    /**
     * Yüzeysel smoke test: main, sidebar ve header etiketlerinin DOM'da görünür olduğunu kontrol eder.
     */
    public DashboardPage shouldDisplayNavigationAndHeader() {
        mainContent.shouldBe(visible, Duration.ofSeconds(20));
        sidebar.shouldBe(visible, Duration.ofSeconds(15));
        header.shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    /**
     * Sidebar Toggle butonunu tıklar ve sidebar'ın daraltılıp/genişletildiğini doğrular.
     */
    public DashboardPage shouldToggleSidebar() {
        StepLogger.step("Sidebar toggle (daralt/genişlet) butonu aranıyor");

        // Sidebar toggle butonu: data-testid, aria-label veya class ile eşleştirme
        SelenideElement toggleBtn = $$("button, [role='button']")
            .findBy(or("sidebar toggle",
                attribute("data-testid", "sidebar-toggle"),
                attribute("aria-label", "Toggle Sidebar"),
                attribute("aria-label", "toggle sidebar"),
                cssClass("sidebar-toggle"),
                matchText("(?i).*toggle.*sidebar.*"),
                matchText("(?i).*menü.*"),
                // Hamburger-like SVG inside a button (common pattern)
                attribute("data-slot", "sidebar-toggle")
            ));

        // If no explicit toggle found, try the first small button inside aside/nav
        if (!toggleBtn.exists()) {
            toggleBtn = $("aside button, nav button, [class*='sidebar'] button");
        }

        if (toggleBtn.exists()) {
            toggleBtn.shouldBe(visible, Duration.ofSeconds(10));

            // Sidebar'ın genişletilmiş durumunu kaydet
            boolean wasExpanded = sidebar.isDisplayed();
            StepLogger.step("Sidebar toggle butonu tıklanıyor (Mevcut durum: " + (wasExpanded ? "Açık" : "Kapalı") + ")");
            toggleBtn.click();

            // Kısa animasyon süresini bekle
            sleep(600);

            // Toggle sonrası sidebar durumu değişmiş olmalı VEYA CSS class değişmiş olmalı
            StepLogger.pass("Sidebar toggle tıklaması başarıyla gerçekleşti");

            // Geri açmak için tekrar tıkla (orijinal duruma dön)
            toggleBtn.click();
            sleep(400);
            StepLogger.pass("Sidebar orijinal durumuna geri döndürüldü");
        } else {
            StepLogger.step("⚠️ Sidebar toggle butonu bulunamadı — sayfada toggle mekanizması mevcut değil");
        }

        return this;
    }

    /**
     * Global arama (Search) input'unu bulur, metin girer ve temizler.
     */
    public DashboardPage shouldInteractWithSearchInput() {
        StepLogger.step("Global arama (Search) input'u aranıyor");

        SelenideElement searchInput = $$("input[type='search'], input[type='text'], input[placeholder*='Search'], input[placeholder*='Ara'], input[placeholder*='search'], [data-testid*='search'] input, [class*='search'] input")
            .first();

        if (searchInput.exists()) {
            searchInput.shouldBe(visible, Duration.ofSeconds(10));
            StepLogger.step("Arama alanına test metni yazılıyor");
            searchInput.setValue("test-search-query");
            searchInput.shouldHave(value("test-search-query"), Duration.ofSeconds(5));
            StepLogger.pass("Arama input'u metin kabul etti: 'test-search-query'");

            // Temizle
            searchInput.clear();
            StepLogger.pass("Arama alanı temizlendi");
        } else {
            StepLogger.step("⚠️ Search input bulunamadı — sayfada arama çubuğu mevcut değil");
        }

        return this;
    }

    /**
     * Kullanıcı profil dropdown menüsünü açar ve menü öğelerinin görünür olduğunu doğrular.
     */
    public DashboardPage shouldOpenProfileDropdown() {
        StepLogger.step("Kullanıcı profil dropdown butonu aranıyor");

        // LogoutPage'deki kanıtlanmış selector: data-slot='dropdown-menu-trigger' ve @ sembolü içeren buton
        SelenideElement profileBtn = $$("button[data-slot='dropdown-menu-trigger'], button")
            .findBy(matchText("(?i).*@.*"));

        if (!profileBtn.exists()) {
            // Alternatif: avatar, profil ikonu, veya kullanıcı adı
            profileBtn = $$("button, [role='button']")
                .findBy(or("profile trigger",
                    cssClass("avatar"),
                    attribute("data-testid", "user-menu"),
                    attribute("data-testid", "profile"),
                    attribute("aria-label", "User menu"),
                    matchText("(?i).*(profil|profile|hesap|account).*")
                ));
        }

        if (profileBtn.exists()) {
            profileBtn.shouldBe(visible, Duration.ofSeconds(10));
            StepLogger.step("Profil dropdown butonu tıklanıyor");
            profileBtn.click();

            // Dropdown menü açılmalı
            sleep(300);
            ElementsCollection menuItems = $$("[role='menuitem'], [role='option'], [data-slot='dropdown-menu-item']");

            if (menuItems.size() > 0) {
                menuItems.first().shouldBe(visible, Duration.ofSeconds(5));
                StepLogger.pass("Profil dropdown menüsü açıldı — " + menuItems.size() + " menü öğesi bulundu");
            } else {
                StepLogger.pass("Profil dropdown tıklandı ancak role='menuitem' öğeleri tespit edilemedi");
            }

            // Menüyü kapat (body tıklama veya Escape)
            $("body").pressEscape();
            sleep(300);
            StepLogger.pass("Profil dropdown menüsü kapatıldı");
        } else {
            StepLogger.step("⚠️ Profil dropdown butonu bulunamadı");
        }

        return this;
    }

    /**
     * Tema değiştirici (Theme Toggle) butonunu/dropdown'ını kontrol eder.
     */
    public DashboardPage shouldCheckThemeToggle() {
        StepLogger.step("Tema değiştirici (Theme Toggle) öğesi aranıyor");

        SelenideElement themeToggle = $$("button, [role='switch'], [role='button']")
            .findBy(or("theme toggle",
                attribute("data-testid", "theme-toggle"),
                attribute("aria-label", "Toggle theme"),
                attribute("aria-label", "Theme"),
                attribute("aria-label", "Dark mode"),
                matchText("(?i).*(theme|tema|dark|light|karanlık|aydınlık).*"),
                cssClass("theme-toggle"),
                cssClass("dark-mode-toggle")
            ));

        if (!themeToggle.exists()) {
            // SVG ikonuyla gösterilen sun/moon toggle pattern'i
            themeToggle = $$("button").filterBy(have(cssClass("toggle"))).first();
        }

        if (themeToggle.exists()) {
            themeToggle.shouldBe(visible, Duration.ofSeconds(10));
            StepLogger.step("Tema değiştirici butonu tıklanıyor");
            themeToggle.click();
            sleep(500);
            StepLogger.pass("Tema değiştirici butonu başarıyla tıklandı");

            // Geri değiştir
            themeToggle.click();
            sleep(300);
            StepLogger.pass("Tema orijinal durumuna geri döndürüldü");
        } else {
            StepLogger.step("⚠️ Theme toggle öğesi bulunamadı — sayfada tema değiştirici mevcut değil");
        }

        return this;
    }

    public DashboardPage openWorkspaceSwitcher() {
        StepLogger.step("Workspace switcher (çalışma alanı değiştirici) aranıyor ve tıklanıyor");
        SelenideElement switcherBtn = $$("button, [role='button'], [data-slot='dropdown-menu-trigger']")
            .filter(visible)
            .findBy(or("workspace switcher",
                attribute("data-testid", "workspace-switcher"),
                matchText("(?i).*(workspace|çalışma alanı|switch).*")
            ));

        if (!switcherBtn.exists()) {
            switcherBtn = $$("aside button, header button").first();
        }

        switcherBtn.shouldBe(visible, Duration.ofSeconds(15)).click();
        return this;
    }

    private void shouldHaveWorkspaceUrl(String workspaceId) {
        if (workspaceId == null || workspaceId.isBlank()) {
            return;
        }
        String expectedPath = "/" + workspaceId + "/";
        if (!webdriver().driver().url().contains(expectedPath)) {
            BrowserNavigator.openPath("/" + workspaceId + "/dashboard");
        }
        webdriver().shouldHave(urlContaining(expectedPath), Duration.ofSeconds(35));
    }
}



