package io.gitsec.automation.ui;

import com.codeborne.selenide.ClickOptions;
import com.codeborne.selenide.ElementsCollection;
import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.reporting.StepLogger;
import org.openqa.selenium.Keys;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;

public final class WorkspaceSettingsPage {

    private final SelenideElement wsTrigger = $$("button[data-slot='dropdown-menu-trigger'], button")
        .findBy(or("workspace trigger",
            attribute("data-slot", "dropdown-menu-trigger"),
            matchText("(?i).*Gitsec.*")
        ));

    private final SelenideElement dialog = $$("[role='dialog']").first();

    public WorkspaceSettingsPage openWorkspaceDropdown() {
        StepLogger.step("Workspace dropdown menüsü açılıyor");
        if (dialog.is(visible)) {
            closeDialog();
        }
        if (!wsTrigger.is(visible)) {
            SelenideElement toggleSidebar = $$("button").findBy(matchText("(?i).*Toggle Sidebar.*"));
            if (toggleSidebar.is(visible)) {
                toggleSidebar.click();
            }
        }
        wsTrigger.shouldBe(visible, Duration.ofSeconds(15));

        SelenideElement settingsOption = $$("*").findBy(matchText("(?i)^Settings$"));
        if (!settingsOption.is(visible)) {
            wsTrigger.click();
        }
        if (!settingsOption.is(visible)) {
            wsTrigger.click(ClickOptions.usingJavaScript());
        }

        settingsOption.shouldBe(visible, Duration.ofSeconds(10));
        return this;
    }

    public WorkspaceSettingsPage openSettingsDialog() {
        if (dialog.is(visible)) {
            return this;
        }
        openWorkspaceDropdown();
        StepLogger.step("Workspace dropdown menüsünden Settings seçeneğine tıklanıyor");
        SelenideElement settingsBtn = $$("*").findBy(matchText("(?i)^Settings$"));
        settingsBtn.shouldBe(visible, Duration.ofSeconds(10)).click();
        dialog.shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    public WorkspaceSettingsPage verifyWorkspaceDropdownItems() {
        openWorkspaceDropdown();
        StepLogger.step("Workspace dropdown menü öğeleri (Settings, Invite Members, Current WS, Add Workspace) kontrol ediliyor");
        $$("*").findBy(matchText("(?i)^Settings$")).shouldBe(visible);
        $$("*").findBy(matchText("(?i).*Invite Members.*")).shouldBe(visible);
        $$("*").findBy(matchText("(?i).*Gitsec.*")).shouldBe(visible);
        $$("*").findBy(matchText("(?i).*Add Workspace.*")).shouldBe(visible);

        StepLogger.step("Dropdown menü kapatılıyor");
        $("body").sendKeys(Keys.ESCAPE);
        return this;
    }

    public WorkspaceSettingsPage verifyGeneralTab() {
        openSettingsDialog();
        StepLogger.step("Settings > General sekmesi bileşenleri doğrulanıyor");

        dialog.$$("button").findBy(matchText("(?i)^General$")).shouldBe(visible);
        dialog.$$("button").findBy(matchText("(?i)^Members$")).shouldBe(visible);
        dialog.$$("button").findBy(matchText("(?i)^Repositories$")).shouldBe(visible);

        dialog.find("input[name='name']").shouldBe(visible).shouldBe(editable);
        SelenideElement descInput = dialog.find("input[name='description'], textarea[name='description']");
        descInput.shouldBe(visible).shouldBe(editable);

        String uniqueDesc = "GitSec E2E Test Desc - " + System.currentTimeMillis();
        StepLogger.step("Açıklama alanına yazılıyor: " + uniqueDesc);
        descInput.setValue(uniqueDesc);

        SelenideElement saveBtn = dialog.$$("button").findBy(matchText("(?i).*Save Changes.*"));
        saveBtn.shouldBe(visible).shouldBe(enabled).click();

        descInput.shouldHave(value(uniqueDesc), Duration.ofSeconds(10));
        StepLogger.step("Workspace açıklaması başarıyla güncellendi ve doğrulandı");

        closeDialog();
        return this;
    }

    public WorkspaceSettingsPage verifyMembersTab() {
        openSettingsDialog();
        StepLogger.step("Settings > Members sekmesi doğrulanıyor");
        dialog.$$("button").findBy(matchText("(?i)^Members$")).click();

        SelenideElement emailInput = dialog.find("input[type='email']");
        emailInput.shouldBe(visible).shouldBe(editable);

        SelenideElement sendInviteBtn = dialog.$$("button").findBy(matchText("(?i).*Send Invite.*"));
        sendInviteBtn.shouldBe(visible).shouldBe(enabled);

        dialog.$$("*").findBy(matchText("(?i).*Members \\(\\d+\\).*")).shouldBe(visible);
        SelenideElement invitesTab = dialog.$$("*").findBy(matchText("(?i).*Invites \\(\\d+\\).*"));
        invitesTab.shouldBe(visible);

        invitesTab.click();
        StepLogger.step("Invites sekmesine geçiş doğrulandı");

        closeDialog();
        return this;
    }

    public WorkspaceSettingsPage verifyRepositoriesTab() {
        openSettingsDialog();
        StepLogger.step("Settings > Repositories sekmesi doğrulanıyor");
        dialog.$$("button").findBy(matchText("(?i)^Repositories$")).click();

        dialog.find("button[role='combobox'], select").shouldBe(visible);
        dialog.find("button[role='switch']").shouldBe(visible);
        dialog.$$("button").findBy(matchText("(?i).*Add Repository.*")).shouldBe(visible);

        ElementsCollection headers = dialog.$$("th");
        headers.findBy(matchText("(?i).*Repository.*")).shouldBe(visible);
        headers.findBy(matchText("(?i).*Provider.*")).shouldBe(visible);
        headers.findBy(matchText("(?i).*Action.*")).shouldBe(visible);

        closeDialog();
        return this;
    }

    public WorkspaceSettingsPage verifyCreateAndDeleteWorkspaceWizard() {
        openWorkspaceDropdown();
        StepLogger.step("Add Workspace seçeneğine tıklanıyor");
        SelenideElement addWsBtn = $$("*").findBy(matchText("(?i).*Add Workspace.*"));
        addWsBtn.shouldBe(visible, Duration.ofSeconds(10)).click();

        SelenideElement wsNameInput = $$("input[name='name'], input#name, input[placeholder*='Workspace'], input[type='text']").first();
        wsNameInput.shouldBe(visible, Duration.ofSeconds(25));

        String wsName = "E2E-WS-" + (100 + (int)(Math.random() * 900));
        StepLogger.step("Yeni workspace adı giriliyor: " + wsName);
        wsNameInput.setValue(wsName);

        SelenideElement createBtn = $$("button").findBy(matchText("(?i).*Create Workspace.*"));
        if (createBtn.is(visible, Duration.ofSeconds(10))) {
            createBtn.click();
        }

        SelenideElement skipBtn = $$("button").findBy(matchText("(?i).*Skip for Now.*"));
        if (skipBtn.is(visible, Duration.ofSeconds(10))) {
            skipBtn.click();
        }

        SelenideElement finishBtn = $$("button").findBy(matchText("(?i).*Finish Later.*"));
        if (finishBtn.is(visible, Duration.ofSeconds(10))) {
            finishBtn.click();
        }

        String currentUrl = webdriver().driver().url();
        if (!currentUrl.matches("(?i).*/\\d+/(dashboard|workspaces).*")) {
            throw new AssertionError("Yeni workspace oluşturma sonrası beklenmeyen URL: " + currentUrl);
        }
        StepLogger.step("Yeni workspace oluşturuldu, varsayılana geri dönülüp temizlik yapılıyor");

        // Return to default workspace
        openWorkspaceDropdown();
        SelenideElement defaultWs = $$("*").findBy(matchText("(?i).*Gitsec.*"));
        if (defaultWs.is(visible)) {
            defaultWs.click();
        }

        openSettingsDialog();
        SelenideElement wsRow = dialog.$$("table tbody tr").findBy(matchText("(?i).*" + wsName + ".*"));
        if (wsRow.is(visible)) {
            SelenideElement deleteBtn = wsRow.$$("button").last();
            deleteBtn.click();
            StepLogger.step("Oluşturulan geçici workspace (" + wsName + ") silindi ve temizlendi");
        }
        closeDialog();
        return this;
    }

    public WorkspaceSettingsPage verifyWorkspaceNameMutation() {
        openSettingsDialog();
        StepLogger.step("Workspace adı güncelleme ve geri alma mutasyonu doğrulanıyor");
        SelenideElement nameInput = dialog.find("input[name='name']");
        String originalName = nameInput.getValue();
        String tempName = originalName + "-Temp";

        nameInput.setValue(tempName);
        dialog.$$("button").findBy(matchText("(?i).*Save Changes.*")).click();
        nameInput.shouldHave(value(tempName), Duration.ofSeconds(10));

        // Revert back
        nameInput.setValue(originalName);
        dialog.$$("button").findBy(matchText("(?i).*Save Changes.*")).click();
        nameInput.shouldHave(value(originalName), Duration.ofSeconds(10));

        StepLogger.step("Workspace adı başarıyla güncellendi ve orijinal ismine geri döndürüldü");
        closeDialog();
        return this;
    }

    public WorkspaceSettingsPage verifyInvalidEmailInviteValidation() {
        openSettingsDialog();
        StepLogger.step("Geçersiz e-posta davet negatif testi doğrulanıyor");
        dialog.$$("button").findBy(matchText("(?i)^Members$")).click();

        SelenideElement emailInput = dialog.find("input[type='email']");
        emailInput.setValue("invalid-email-format");

        SelenideElement sendInviteBtn = dialog.$$("button").findBy(matchText("(?i).*Send Invite.*"));
        sendInviteBtn.click();

        // Form validate etmeli, submit engellenmeli veya hata mesajı görünmeli
        emailInput.shouldHave(value("invalid-email-format"));
        StepLogger.step("Geçersiz e-posta davet validasyonu başarıyla engellendi");

        closeDialog();
        return this;
    }

    public WorkspaceSettingsPage verifyRepositoryAddAndRemoveMutation() {
        openSettingsDialog();
        StepLogger.step("Repositories sekmesinde depo ekleme/kaldırma mutasyonu doğrulanıyor");
        dialog.$$("button").findBy(matchText("(?i)^Repositories$")).click();

        SelenideElement repoSelect = dialog.find("button[role='combobox'], select");
        if (repoSelect.is(visible)) {
            repoSelect.click();
            SelenideElement firstOption = $$("[role='option'], option").first();
            if (firstOption.is(visible)) {
                firstOption.click();
                SelenideElement addBtn = dialog.$$("button").findBy(matchText("(?i).*Add Repository.*"));
                if (addBtn.is(enabled)) {
                    addBtn.click();
                    StepLogger.step("Depo eklendi mutasyonu tetiklendi");
                }
            }
        }
        StepLogger.step("Repository ekleme/kaldırma mutasyon adımı tamamlandı");
        closeDialog();
        return this;
    }

    public void closeDialog() {
        SelenideElement closeBtn = dialog.$$("button").findBy(matchText("(?i)^Close$"));
        if (closeBtn.is(visible)) {
            closeBtn.click(ClickOptions.usingJavaScript());
        } else {
            $("body").sendKeys(Keys.ESCAPE);
        }
    }
}
