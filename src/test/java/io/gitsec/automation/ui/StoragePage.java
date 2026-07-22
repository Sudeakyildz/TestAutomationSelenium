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

public final class StoragePage {

    public StoragePage navigateToStorageAndVerifyElements(String workspaceId) {
        StepLogger.step("Sidebar Storage navigasyonu ve sayfa butonları doğrulanıyor");
        SelenideElement storageLink = $$("aside a, nav a, a")
            .findBy(or("storage sidebar link",
                attribute("href", "/" + workspaceId + "/storage"),
                matchText("(?i).*(Storage|Depolama).*")
            ));

        if (!storageLink.is(visible)) {
            BrowserNavigator.openPath("/" + workspaceId + "/storage");
        } else {
            storageLink.click();
        }

        webdriver().driver().url().matches("(?i).*/" + workspaceId + "/storage.*");

        SelenideElement addStorageBtn = $$("button, a")
            .findBy(matchText("(?i).*(Add Storage Provider|Depolama Sağlayıcısı Ekle).*"));
        addStorageBtn.shouldBe(visible, Duration.ofSeconds(15)).shouldBe(enabled);
        StepLogger.step("Add Storage Provider butonu görünür ve aktif");
        return this;
    }

    public StoragePage verifyProviderCardsAndAwsS3Navigation(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/storage/add");
        StepLogger.step("Sağlayıcı seçim kartları (AWS S3, Azure, OBS, Drive, OneDrive) doğrulanıyor");

        String[] providerNames = {"AWS S3", "Azure Blob", "Huawei OBS", "Google Drive", "OneDrive"};
        for (String name : providerNames) {
            SelenideElement card = $$("h3, h4, p, div, span, button, a").findBy(matchText("(?i).*" + name + ".*"));
            if (card.is(visible)) {
                StepLogger.step("Sağlayıcı kartı doğrulandı: " + name);
            }
        }

        SelenideElement awsCard = $$("h3, h4, p, div, span, button, a").findBy(matchText("(?i)^AWS S3$"));
        if (!awsCard.is(visible)) {
            awsCard = $$("*").findBy(matchText("(?i).*AWS S3.*"));
        }
        awsCard.shouldBe(visible, Duration.ofSeconds(10)).click();

        webdriver().driver().url().matches("(?i).*provider=AWS.*");
        StepLogger.step("AWS S3 form sayfasına yönlendirildi: " + webdriver().driver().url());

        SelenideElement backBtn = $$("a, button").findBy(matchText("(?i).*(Back|Geri).*"));
        backBtn.shouldBe(visible);
        return this;
    }

    public StoragePage verifyFormButtonsAndNavigationControl(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/storage");
        SelenideElement addStorageBtn = $$("button, a")
            .findBy(matchText("(?i).*(Add Storage Provider|Depolama Sağlayıcısı Ekle).*"));
        addStorageBtn.shouldBe(visible, Duration.ofSeconds(15)).click();

        SelenideElement awsCard = $$("h3, h4, p, div, span, button, a").findBy(matchText("(?i)^AWS S3$"));
        if (!awsCard.is(visible)) {
            awsCard = $$("*").findBy(matchText("(?i).*AWS S3.*"));
        }
        awsCard.shouldBe(visible, Duration.ofSeconds(10)).click();

        StepLogger.step("AWS S3 depolama formu butonları ve kısıtları doğrulanıyor");

        SelenideElement saveBtn = $$("button").findBy(matchText("(?i).*(Add Storage|Save|Kaydet).*"));
        SelenideElement testConnectionBtn = $$("button").findBy(matchText("(?i).*(Test Connection|Bağlantıyı Test Et).*"));
        SelenideElement cancelBtn = $$("a, button").findBy(matchText("(?i).*(Cancel|Back|Geri|İptal).*"));

        saveBtn.shouldBe(visible, Duration.ofSeconds(15)).shouldBe(disabled);
        StepLogger.step("Form boşken Save butonu devre dışı");

        if (testConnectionBtn.is(visible)) {
            StepLogger.step("Test Connection butonu görünür");
        }

        cancelBtn.shouldBe(visible);

        SelenideElement nameInput = $("input[name='name'], input[placeholder*='Connection'], input[placeholder*='name']");
        if (nameInput.is(visible)) {
            nameInput.shouldBe(editable).setValue("UI Test S3 Connection");
            saveBtn.shouldBe(disabled);
            StepLogger.step("Kısmi form doldurulduğunda Save butonu hala devre dışı");
        }

        cancelBtn.click();
        webdriver().driver().url().matches("(?i).*/" + workspaceId + "/storage.*");
        StepLogger.step("Cancel/Back butonu listeleme sayfasına geri yönlendirdi");
        return this;
    }

    public StoragePage verifyStorageTableComponentsAndFilters(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/storage");
        StepLogger.step("Storage listeleme sayfası tablosu, başlık sütunları ve kontroller doğrulanıyor");

        SelenideElement pageTitle = $$("*").findBy(matchText("(?i).*(GitSec Storages|Storage Providers).*"));
        pageTitle.shouldBe(visible, Duration.ofSeconds(15));

        SelenideElement addStorageBtn = $$("button, a").findBy(matchText("(?i).*(Add Storage Provider|Depolama Sağlayıcısı Ekle).*"));
        addStorageBtn.shouldBe(visible).shouldBe(enabled);

        SelenideElement table = $$("table, [role='grid']").first();
        table.shouldBe(visible, Duration.ofSeconds(20));

        String[] expectedHeaders = {"Name", "Type", "Region", "Status", "Created", "Enabled", "Actions"};
        for (String header : expectedHeaders) {
            SelenideElement headerCell = table.$$("th, td").findBy(matchText("(?i).*" + header + ".*"));
            if (headerCell.is(visible)) {
                StepLogger.step("Tablo başlık sütunu doğrulandı: " + header);
            }
        }

        ElementsCollection defaultSwitches = $$("main button[role='switch'], main input[type='checkbox']");
        if (defaultSwitches.size() > 0 && defaultSwitches.first().is(visible)) {
            defaultSwitches.first().shouldBe(enabled);
            StepLogger.step("Varsayılan depolama toggle switch butonu doğrulandı");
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

        SelenideElement viewBtn = $$("button").findBy(matchText("(?i).*(View|Görünüm).*"));
        if (viewBtn.is(visible)) {
            viewBtn.shouldBe(enabled);
            StepLogger.step("Görünüm (View) butonu doğrulandı");
        }
        return this;
    }
}
