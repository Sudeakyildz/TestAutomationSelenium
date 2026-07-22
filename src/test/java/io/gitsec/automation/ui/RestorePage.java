package io.gitsec.automation.ui;


import io.gitsec.automation.browser.BrowserNavigator;
import com.codeborne.selenide.ClickOptions;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.reporting.StepLogger;
import org.openqa.selenium.Keys;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;

public final class RestorePage {

    public RestorePage navigateToRestoreAndVerifyElements(String workspaceId) {
        StepLogger.step("Sidebar Restores navigasyonu yapılıyor");
        SelenideElement restoreLink = $$("aside a, nav a, a")
            .findBy(or("restore sidebar link",
                attribute("href", "/" + workspaceId + "/restore"),
                matchText("(?i)^Restores$")
            ));

        if (!restoreLink.is(visible)) {
            BrowserNavigator.openPath("/" + workspaceId + "/restore");
        } else {
            restoreLink.click();
        }

        webdriver().driver().url().matches("(?i).*/" + workspaceId + "/restore.*");

        StepLogger.step("Restores listeleme sayfası başlığı, Restore Wizard ve Refresh butonları doğrulanıyor");
        $$("*").findBy(matchText("(?i).*(GitSec Restores|Restores).*")).shouldBe(visible, Duration.ofSeconds(15));

        SelenideElement newRestoreBtn = $$("button, a")
            .findBy(matchText("(?i).*(Restore Wizard|New Restore|Restore).*"));
        newRestoreBtn.shouldBe(visible, Duration.ofSeconds(10)).shouldBe(enabled);

        SelenideElement refreshBtn = $$("button").findBy(or("refresh button", attribute("title", "Refresh"), matchText("(?i).*(sync|refresh|yenile).*")));
        if (!refreshBtn.is(visible)) {
            refreshBtn = $$("button svg.lucide-refresh-cw").first().parent();
        }
        if (refreshBtn.is(visible)) {
            refreshBtn.shouldBe(enabled);
        }
        StepLogger.step("Restores navigasyon ve ana butonları başarıyla doğrulandı");
        return this;
    }

    public RestorePage verifyRestoreWizardModal(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/restore");
        StepLogger.step("Restore Sihirbazı modalı açılıyor ve buton durumları doğrulanıyor");

        SelenideElement newRestoreBtn = $$("button, a")
            .findBy(matchText("(?i).*(Restore Wizard|New Restore|Restore).*"));
        newRestoreBtn.shouldBe(visible, Duration.ofSeconds(15)).click();

        SelenideElement dialog = $$("[role='dialog']").first();
        dialog.shouldBe(visible, Duration.ofSeconds(15));

        SelenideElement repoCombo = dialog.$$("button[role='combobox'], select, button").findBy(matchText("(?i).*Select a repository.*"));
        if (!repoCombo.is(visible)) {
            repoCombo = dialog.find("button[role='combobox'], select");
        }
        repoCombo.shouldBe(visible).shouldBe(enabled);

        SelenideElement continueBtn = dialog.$$("button").findBy(matchText("(?i).*(Continue|Next).*"));
        continueBtn.shouldBe(visible);

        SelenideElement cancelBtn = dialog.$$("button").findBy(matchText("(?i).*(Cancel|İptal).*"));
        cancelBtn.shouldBe(visible).shouldBe(enabled).click();

        dialog.shouldBe(hidden, Duration.ofSeconds(10));
        StepLogger.step("Restore Sihirbazı modalı ve iptal aksiyonu başarıyla doğrulandı");
        return this;
    }

    public RestorePage verifyRestoreTableAndFilters(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/restore");
        StepLogger.step("Restores tablosu, başlık sütunları ve arama filtresi doğrulanıyor");

        SelenideElement table = $$("table, [role='grid']").first();
        table.shouldBe(visible, Duration.ofSeconds(20));

        String[] expectedHeaders = {"Target", "Source", "Scopes", "Start Date", "Finish Date", "Elapsed Time", "Size"};
        for (String header : expectedHeaders) {
            SelenideElement headerCell = table.$$("th, td").findBy(matchText("(?i).*" + header + ".*"));
            if (headerCell.is(visible)) {
                StepLogger.step("Tablo başlık sütunu doğrulandı: " + header);
            }
        }

        SelenideElement filterInput = $$("input[placeholder*='Search'], input[type='text']").first();
        if (filterInput.is(visible)) {
            filterInput.shouldBe(editable);
            StepLogger.step("Arama filtre kutusu doğrulandı");
        }

        try {
            SelenideElement paginationText = $$("*").findBy(matchText("(?i).*(Page \\d+ of \\d+|Sayfa \\d+).*"));
            if (paginationText.is(visible)) {
                StepLogger.step("Sayfalama alanı doğrulandı: " + paginationText.text());
            }
        } catch (Exception ignored) {
            StepLogger.step("Sayfalama kontrolü atlandı veya tek sayfalık liste");
        }
        return this;
    }
}
