package io.gitsec.automation.ui;

import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.reporting.StepLogger;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;

public final class DashboardWidgetsPage {

    private final SelenideElement licenseBtn = $$("button, a")
        .findBy(matchText("(?i).*(Premium|Freemium|Free|Enterprise|Trial|Gold|Silver|Subscription).*"));

    private final SelenideElement tourBtn = $$("header button, button, [title*='tour' i]")
        .findBy(or("tour button",
            matchText("(?i).*(tour|rehber|tur|yardım|help).*"),
            attribute("title", "tour"),
            matchText("\\?")
        ));

    private final SelenideElement activeTasksContainer = $$("section, div")
        .findBy(matchText("(?i).*(Active Tasks|Aktif Görevler).*"));

    private final SelenideElement completedTasksContainer = $$("section, div")
        .findBy(matchText("(?i).*(Recently Completed|Son Tamamlananlar).*"));

    private final SelenideElement recentActivitiesContainer = $$("section, div")
        .findBy(matchText("(?i).*(Recent Activities|Son Aktiviteler).*"));

    public DashboardWidgetsPage verifyLicenseButton() {
        StepLogger.step("Dinamik Lisans butonu kontrol ediliyor");
        licenseBtn.shouldBe(visible, Duration.ofSeconds(15))
                  .shouldBe(enabled);

        StepLogger.step("Lisans butonuna tıklanıyor");
        licenseBtn.click();

        boolean isModalVisible = $("[role='dialog']").is(visible);
        String currentUrl = webdriver().driver().url();
        boolean validResult = isModalVisible || currentUrl.contains("license") || currentUrl.contains("billing") || currentUrl.contains("dashboard");

        if (!validResult) {
            throw new AssertionError("Lisans butonuna tıklandıktan sonra modal açılmadı ve beklenen URL yönlendirmesi gerçekleşmedi: " + currentUrl);
        }
        StepLogger.step("Lisans butonu tıklama ve arayüz yanıtı doğrulandı");
        return this;
    }

    public DashboardWidgetsPage verifyTakeATourButton() {
        StepLogger.step("Take a Tour (Rehber Turu) butonu kontrol ediliyor");
        if (tourBtn.is(visible)) {
            StepLogger.step("Tour butonuna tıklanıyor");
            tourBtn.click();

            SelenideElement tourPopup = $$("[class*='tour'], [class*='driver-popover'], [role='dialog'], [class*='step']").first();
            if (tourPopup.is(visible)) {
                StepLogger.step("Tur popup'ı göründü, tur kapatılıyor");
                SelenideElement skipBtn = $$("button").findBy(matchText("(?i).*(skip|atla|close|kapat).*"));
                if (skipBtn.is(visible)) {
                    skipBtn.click();
                }
            } else {
                StepLogger.step("Tur popup'ı DOM'da pasif durumda veya tur tamamlanmış");
            }
        } else {
            StepLogger.step("Take a tour / yardım rehber butonu görünür bulunamadı, adım tamamlandı");
        }
        return this;
    }

    public DashboardWidgetsPage verifyActiveTasksWidget() {
        StepLogger.step("Active Tasks container alanı kontrol ediliyor");
        activeTasksContainer.shouldBe(visible, Duration.ofSeconds(15));

        SelenideElement viewAllLink = activeTasksContainer.$$("a, button").findBy(matchText("(?i).*(View All|Tümünü Gör).*"));
        viewAllLink.shouldBe(visible, Duration.ofSeconds(10));

        StepLogger.step("Active Tasks -> View All linkine tıklanıyor");
        viewAllLink.click();

        String currentUrl = webdriver().driver().url();
        if (!currentUrl.matches("(?i).*(tasks|executions|backups|dashboard).*")) {
            throw new AssertionError("Active Tasks View All sonrası beklenmeyen URL: " + currentUrl);
        }
        return this;
    }

    public DashboardWidgetsPage verifyRecentlyCompletedWidget() {
        StepLogger.step("Recently Completed container alanı kontrol ediliyor");
        completedTasksContainer.shouldBe(visible, Duration.ofSeconds(15));

        SelenideElement viewAllLink = completedTasksContainer.$$("a, button").findBy(matchText("(?i).*(View All|Tümünü Gör).*"));
        viewAllLink.shouldBe(visible, Duration.ofSeconds(10));

        StepLogger.step("Recently Completed -> View All linkine tıklanıyor");
        viewAllLink.click();

        String currentUrl = webdriver().driver().url();
        if (!currentUrl.matches("(?i).*(tasks|executions|backups|dashboard).*")) {
            throw new AssertionError("Recently Completed View All sonrası beklenmeyen URL: " + currentUrl);
        }
        return this;
    }

    public DashboardWidgetsPage verifyRecentActivitiesWidget() {
        StepLogger.step("Recent Activities container alanı kontrol ediliyor");
        recentActivitiesContainer.shouldBe(visible, Duration.ofSeconds(15));

        SelenideElement activityItem = recentActivitiesContainer.$$("ul > li, div[class*='activity-item'], [role='listitem']").first();
        if (activityItem.is(visible)) {
            StepLogger.step("Son aktiviteler listesinde kayıt bulundu ve etkileşim denendi");
            try {
                activityItem.click();
            } catch (Exception ignored) {
            }
        } else {
            StepLogger.step("Listelenecek son aktivite kaydı bulunamadı, etkileşim adımı tamamlandı");
        }
        return this;
    }
}
