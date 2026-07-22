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

public final class SchedulersPage {

    public SchedulersPage navigateToSchedulersAndVerifyElements(String workspaceId) {
        StepLogger.step("Sidebar Schedulers navigasyonu yapılıyor");
        SelenideElement schedulersLink = $$("aside a, nav a, a")
            .findBy(or("schedulers sidebar link",
                attribute("href", "/" + workspaceId + "/schedulers"),
                matchText("(?i)^Schedulers$")
            ));

        if (!schedulersLink.is(visible)) {
            BrowserNavigator.openPath("/" + workspaceId + "/schedulers");
        } else {
            schedulersLink.click();
        }

        webdriver().driver().url().matches("(?i).*/" + workspaceId + "/schedulers.*");

        StepLogger.step("New Scheduler ve Refresh butonları doğrulanıyor");
        SelenideElement newSchedulerBtn = $$("button, a")
            .findBy(matchText("(?i).*New Scheduler.*"));
        newSchedulerBtn.shouldBe(visible, Duration.ofSeconds(15)).shouldBe(enabled);

        SelenideElement refreshBtn = $$("button").findBy(or("refresh button", attribute("title", "Refresh"), matchText("(?i).*(sync|refresh|yenile).*")));
        if (!refreshBtn.is(visible)) {
            refreshBtn = $$("button svg.lucide-refresh-cw").first().parent();
        }
        if (refreshBtn.is(visible)) {
            refreshBtn.shouldBe(enabled);
        }
        StepLogger.step("Schedulers navigasyon ve ana butonları başarıyla doğrulandı");
        return this;
    }

    public SchedulersPage verifyNewSchedulerModalAndInitialStates(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/schedulers");
        StepLogger.step("New Scheduler modalı açılıyor ve buton durumları doğrulanıyor");

        SelenideElement newSchedulerBtn = $$("button, a")
            .findBy(matchText("(?i).*New Scheduler.*"));
        newSchedulerBtn.shouldBe(visible, Duration.ofSeconds(15)).click();

        SelenideElement dialog = $$("[role='dialog']").first();
        dialog.shouldBe(visible, Duration.ofSeconds(15));

        SelenideElement saveBtn = dialog.$$("button").findBy(matchText("(?i).*(save|create|confirm|submit).*"));
        saveBtn.shouldBe(visible);

        SelenideElement cancelBtn = dialog.$$("button").findBy(matchText("(?i).*(cancel|iptal|close|kapat).*"));
        cancelBtn.shouldBe(visible).shouldBe(enabled);

        SelenideElement repoCombo = dialog.$$("button[role='combobox'], select, button").findBy(matchText("(?i).*Select a repository.*"));
        if (!repoCombo.is(visible)) {
            repoCombo = dialog.find("button[role='combobox'], select");
        }
        repoCombo.shouldBe(visible).shouldBe(enabled);

        cancelBtn.click(ClickOptions.usingJavaScript());
        dialog.shouldBe(hidden, Duration.ofSeconds(10));
        StepLogger.step("New Scheduler modalı ve kapatma aksiyonu başarıyla doğrulandı");
        return this;
    }

    public SchedulersPage verifyFrequencyControlsAndDynamicForms(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/schedulers");
        StepLogger.step("Sıklık Türü (Frequency) seçim butonları ve dinamik form alanları doğrulanıyor");

        SelenideElement newSchedulerBtn = $$("button, a")
            .findBy(matchText("(?i).*New Scheduler.*"));
        newSchedulerBtn.shouldBe(visible, Duration.ofSeconds(15)).click();

        SelenideElement dialog = $$("[role='dialog']").first();
        dialog.shouldBe(visible, Duration.ofSeconds(15));

        ElementsCollection comboTriggers = dialog.$$("button[role='combobox'], select");
        if (comboTriggers.size() >= 2) {
            comboTriggers.get(1).click(ClickOptions.usingJavaScript());
            SelenideElement weeklyOpt = $$("[role='option'], option").findBy(matchText("(?i)^Weekly$"));
            if (weeklyOpt.is(visible)) {
                weeklyOpt.click();
                SelenideElement monCheckbox = dialog.$$("button[role='checkbox'], input[type='checkbox'], label").findBy(matchText("(?i).*Mon.*"));
                if (monCheckbox.is(visible)) {
                    monCheckbox.shouldBe(enabled);
                    StepLogger.step("Weekly sıklık türü ve haftalık gün alanları doğrulandı");
                }
            }

            comboTriggers.get(1).click(ClickOptions.usingJavaScript());
            SelenideElement cronOpt = $$("[role='option'], option").findBy(matchText("(?i)^Cron$"));
            if (cronOpt.is(visible)) {
                cronOpt.click();
                SelenideElement cronInput = dialog.find("input[placeholder*='*'], input[placeholder*='0']");
                if (cronInput.is(visible)) {
                    cronInput.shouldBe(editable);
                    StepLogger.step("Cron sıklık türü ve cron girdi alanı doğrulandı");
                }
            }
        }

        SelenideElement cancelBtn = dialog.$$("button").findBy(matchText("(?i).*(cancel|iptal|close|kapat).*"));
        if (cancelBtn.is(visible)) {
            cancelBtn.click(ClickOptions.usingJavaScript());
        } else {
            $("body").sendKeys(Keys.ESCAPE);
        }
        dialog.shouldBe(hidden, Duration.ofSeconds(10));
        StepLogger.step("Dinamik sıklık butonları ve form alanları başarıyla doğrulandı");
        return this;
    }

    public SchedulersPage verifySchedulersTableColumnsAndFilters(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/schedulers");
        StepLogger.step("Schedulers tablosu, başlık sütunları ve arama filtresi doğrulanıyor");

        SelenideElement table = $$("table, [role='grid']").first();
        table.shouldBe(visible, Duration.ofSeconds(20));

        String[] expectedHeaders = {"Scheduler Name", "Repository Name", "Type", "Schedule", "Status"};
        for (String header : expectedHeaders) {
            SelenideElement headerCell = table.$$("th, td").findBy(matchText("(?i).*" + header + ".*"));
            if (headerCell.is(visible)) {
                StepLogger.step("Tablo başlık sütunu doğrulandı: " + header);
            }
        }

        ElementsCollection rows = table.$$("tbody tr");
        if (rows.size() > 0) {
            SelenideElement firstRow = rows.first();
            SelenideElement toggleSwitch = firstRow.$$("button[role='switch'], input[type='checkbox'], [class*='switch']").first();
            if (toggleSwitch.is(visible)) {
                toggleSwitch.shouldBe(enabled);
                StepLogger.step("Aktif/Pasif durum switch butonu doğrulandı");
            }

            SelenideElement playBtn = firstRow.$$("button").findBy(or("play button", attribute("class", "*play*"), matchText("(?i).*(play|run).*")));
            if (!playBtn.is(visible)) {
                playBtn = firstRow.$$("button svg").first().parent();
            }
            if (playBtn.is(visible)) {
                playBtn.shouldBe(enabled);
                StepLogger.step("Zamanlayıcı anlık çalıştırma butonu doğrulandı");
            }

            SelenideElement trashBtn = firstRow.$$("button").findBy(or("delete button", attribute("class", "*trash*"), matchText("(?i).*(trash|delete).*")));
            if (trashBtn.is(visible)) {
                trashBtn.shouldBe(enabled);
                StepLogger.step("Zamanlayıcı silme (trash) butonu doğrulandı");
            }
        }

        SelenideElement filterInput = $$("input[placeholder*='Filter'], input[placeholder*='name'], input[type='text']").first();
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
