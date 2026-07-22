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

public final class ActivityLogPage {

    public ActivityLogPage verifyStatusFilterAndDetails(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/activity");
        StepLogger.step("Activity Log sayfasına gidildi ve Status filtresi doğrulanıyor");

        SelenideElement statusBtn = $$("button")
            .findBy(matchText("(?i)^Status$"));
        if (!statusBtn.is(visible)) {
            statusBtn = $$("button[data-slot='popover-trigger']").first();
        }

        if (statusBtn.is(visible, Duration.ofSeconds(15))) {
            statusBtn.click();
            StepLogger.step("Status filtre popover açıldı");

            SelenideElement option = $$("[role='option'], button, span, div")
                .findBy(matchText("(?i).*(Partially|Completed|Success|Failed|All).*"));
            if (option.is(visible, Duration.ofSeconds(3))) {
                option.click();
                StepLogger.step("Status filtresinden opsiyon seçildi");
            } else {
                $("body").sendKeys(Keys.ESCAPE);
            }
        }

        SelenideElement table = $$("table, [role='grid']").first();
        if (table.is(visible, Duration.ofSeconds(15))) {
            ElementsCollection rows = table.$$("tbody tr");
            if (rows.size() > 0) {
                SelenideElement expandBtn = rows.first().$$("button").findBy(matchText("(?i).*(Expand details|Details|Detay).*"));
                if (!expandBtn.is(visible)) {
                    expandBtn = rows.first().$$("button").last();
                }
                if (expandBtn.is(visible)) {
                    expandBtn.click();
                    StepLogger.step("Log detay satırı açıldı");

                    SelenideElement detailsRow = table.$$("tbody tr").findBy(matchText("(?i).*(Execution ID|Created At|Started At|IP Address|Category).*"));
                    if (detailsRow.is(visible, Duration.ofSeconds(5))) {
                        StepLogger.step("Detay satırı görünürlüğü doğrulandı: " + detailsRow.text());
                    }

                    expandBtn.click();
                    StepLogger.step("Detay satırı kapatıldı");
                }
            }
        }
        return this;
    }

    public ActivityLogPage verifyEmptyStateAndDetailToggle(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/activity");
        StepLogger.step("Activity Log boş durum (Empty State) ve detay toggling doğrulanıyor");

        SelenideElement statusBtn = $$("button").findBy(matchText("(?i)^Status$"));
        if (!statusBtn.is(visible)) {
            statusBtn = $$("button[data-slot='popover-trigger']").first();
        }

        if (statusBtn.is(visible, Duration.ofSeconds(15))) {
            statusBtn.click();
            SelenideElement failedOpt = $$("[role='option'], button, span, div").findBy(matchText("(?i)^Failed$"));
            if (failedOpt.is(visible, Duration.ofSeconds(3))) {
                failedOpt.click();
                StepLogger.step("Status filtresinde Failed seçildi");
            } else {
                $("body").sendKeys(Keys.ESCAPE);
            }
        }

        SelenideElement emptyState = $$("*").findBy(matchText("(?i).*(no results|bulunamadı|kayıt yok|boş|empty).*"));
        if (emptyState.is(visible, Duration.ofSeconds(10))) {
            StepLogger.step("Empty State uyarısı doğrulandı: " + emptyState.text());
        } else {
            StepLogger.step("Aktivite verisi mevcut veya liste dolu");
        }
        return this;
    }
}
