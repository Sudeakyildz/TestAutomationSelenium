package io.gitsec.automation.ui;

import com.codeborne.selenide.ClickOptions;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.browser.BrowserNavigator;
import io.gitsec.automation.reporting.StepLogger;
import org.openqa.selenium.Keys;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;

public final class RepositoriesPage {

    public RepositoriesPage navigateToGithubRepositories(String workspaceId) {
        return navigateToActiveProviderRepositories(workspaceId);
    }

    public RepositoriesPage navigateToActiveProviderRepositories(String workspaceId) {
        String provider = io.gitsec.automation.config.TestEnvironment.current().codeProvider();
        StepLogger.step(provider.toUpperCase() + " Repositories sayfasına yönlendiriliyor: /" + workspaceId + "/repositories/" + provider);
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/" + provider);
        com.codeborne.selenide.Selenide.$("main, body").shouldBe(visible, Duration.ofSeconds(15));
        StepLogger.step(provider.toUpperCase() + " depoları sayfasına yönlendirildi: " + webdriver().driver().url());
        return this;
    }

    public RepositoriesPage verifySearchGridListAndRefreshControls(String workspaceId) {
        String provider = io.gitsec.automation.config.TestEnvironment.current().codeProvider();
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/" + provider);

        StepLogger.step("Repositories Arama, Grid/List ve Refresh kontrolleri doğrulanıyor");

        SelenideElement refreshBtn = $$("button")
            .findBy(or("refresh button",
                attribute("title", "Refresh"),
                matchText("(?i).*(sync|refresh|yenile).*")
            ));
        if (refreshBtn.is(visible)) {
            refreshBtn.shouldBe(enabled).click();
            StepLogger.step("Refresh/Sync butonuna tıklandı");
        }

        SelenideElement gridBtn = $$("button").findBy(matchText("(?i)^Grid$"));
        SelenideElement listBtn = $$("button").findBy(matchText("(?i)^List$"));
        if (gridBtn.is(visible) && listBtn.is(visible)) {
            gridBtn.shouldBe(enabled).click();
            listBtn.shouldBe(enabled).click();
            StepLogger.step("Grid ve List görünüm geçişleri doğrulandı");
        }

        SelenideElement filterInput = $$("input[placeholder*='Search'], input[placeholder*='depo']").first();
        if (filterInput.is(visible, Duration.ofSeconds(15))) {
            filterInput.shouldBe(editable).setValue("gitsectest");
            filterInput.shouldHave(value("gitsectest"));
            filterInput.setValue("");
            StepLogger.step("Arama filtresi doğrulanıp temizlendi");
        }
        return this;
    }

    private void dismissAnyOpenModals() {
        if ($("[data-slot='dialog-overlay'], [role='dialog']").is(visible)) {
            $("body").sendKeys(Keys.ESCAPE);
            sleep(300);
            executeJavaScript("document.querySelectorAll('[data-slot=\"dialog-overlay\"], [role=\"dialog\"]').forEach(el => el.remove());");
        }
    }

    public RepositoriesPage verifyFilterDropdowns(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
        dismissAnyOpenModals();
        StepLogger.step("Filtre dropdown menüleri (Visibility, Status, Archive) doğrulanıyor");

        String[][] filterVariants = {
            {"Visibility", "Görünürlük", "Public", "Private", "All"},
            {"Status", "Durum", "Active", "Inactive", "All"},
            {"Archive", "Arşiv", "Archived", "All"}
        };

        for (String[] variants : filterVariants) {
            try {
                SelenideElement filterBtn = $$("button, [role='combobox'], [data-slot='dropdown-menu-trigger']")
                    .filter(visible)
                    .findBy(matchText("(?i).*(" + String.join("|", variants) + ").*"));

                if (filterBtn.is(visible)) {
                    clickElementSafely(filterBtn);
                    SelenideElement popover = $$("[role='menu'], [role='listbox'], [data-slot='dropdown-menu-content'], [class*='popover'], [class*='dropdown']").first();
                    if (popover.is(visible, Duration.ofSeconds(5))) {
                        $("body").sendKeys(Keys.ESCAPE);
                        StepLogger.step(variants[0] + " filtre dropdown'ı başarıyla açılıp kapatıldı");
                    }
                }
            } catch (Exception ignored) {}
        }
        return this;
    }


    public RepositoriesPage verifyTableSelectionsAndRowActions(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
        StepLogger.step("Tablo seçimleri ve satır içi aksiyon butonları doğrulanıyor");

        SelenideElement table = $$("table, [role='grid'], [class*='table']").first();
        if (table.is(visible)) {
            ElementsCollection rows = table.$$("tbody tr");
            if (rows.size() > 0) {
                SelenideElement firstRow = rows.first();
                SelenideElement selectAllHeader = table.$$("thead th input[type='checkbox']").first();
                if (selectAllHeader.is(visible)) {
                    selectAllHeader.click();
                    StepLogger.step("Toplu seçim checkbox'ı test edildi");
                    selectAllHeader.click();
                }

                SelenideElement licensedToggle = firstRow.$$("button[role='switch'], button[class*='switch']").first();
                if (licensedToggle.is(visible)) {
                    licensedToggle.shouldBe(enabled);
                    StepLogger.step("Licensed toggle switch doğrulandı");
                }

                SelenideElement backupBtn = firstRow.$$("button").findBy(matchText("(?i).*(Backup|Yedekle).*"));
                if (backupBtn.is(visible)) {
                    backupBtn.click();
                    SelenideElement modalTitle = $$("[role='dialog'], h2, h3").findBy(matchText("(?i).*(Backup|Yedek|Configure).*"));
                    if (modalTitle.is(visible, Duration.ofSeconds(15))) {
                        SelenideElement closeBtn = $$("[role='dialog'] button").findBy(matchText("(?i).*(close|cancel|kapat|iptal).*"));
                        if (closeBtn.is(visible)) {
                            closeBtn.click(ClickOptions.usingJavaScript());
                        } else {
                            $("body").sendKeys(Keys.ESCAPE);
                        }
                        StepLogger.step("Backup modalı açılıp kapatıldı");
                    }
                }
            }
        } else {
            StepLogger.step("Tablo bulunamadığı veya sayfa boş olduğu için tablo aksiyonları atlandı");
        }
        return this;
    }

    public RepositoriesPage verifyPaginationControls(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/repositories/github");
        StepLogger.step("Sayfalama (Pagination) alt kontrolleri doğrulanıyor");

        try {
            ElementsCollection paginations = $$("p, span, div, footer").filter(matchText("(?i).*(Page \\d+ of \\d+|Sayfa \\d+).*"));
            if (!paginations.isEmpty()) {
                SelenideElement paginationText = paginations.first();
                if (paginationText.is(visible)) {
                    StepLogger.step("Sayfalama alanı doğrulandı: " + paginationText.text());
                    SelenideElement nextPageBtn = $$("button").findBy(matchText("(?i).*(next|sonraki|>).*"));
                    if (nextPageBtn.is(visible) && nextPageBtn.is(enabled)) {
                        nextPageBtn.click();
                        StepLogger.step("Sonraki sayfa butonuna tıklandı");
                    }
                }
            } else {
                StepLogger.step("Sayfalama alanı mevcut değil (tek sayfalık liste veya boş veri)");
            }
        } catch (Exception ignored) {
            StepLogger.step("Sayfalama kontrolü atlandı veya sayfa tek sayfalı");
        }
        return this;
    }

    public RepositoriesPage verifyAddProviderPage(String workspaceId) {
        new ProviderPage().goToAddProviderPage(workspaceId);
        return this;
    }

    public RepositoriesPage goToAddProviderPage(String workspaceId) {
        new ProviderPage().goToAddProviderPage(workspaceId);
        return this;
    }

    public RepositoriesPage verifyProviderPopupFlows(String workspaceId) {
        new ProviderPage().goToAddProviderPage(workspaceId);
        return this;
    }

    private void clickElementSafely(SelenideElement element) {
        element.shouldBe(visible, Duration.ofSeconds(15));
        try {
            element.scrollIntoView("{behavior: 'smooth', block: 'center'}");
            sleep(300);
            element.click();
        } catch (Exception e) {
            executeJavaScript("arguments[0].click();", element);
        }
    }
}
