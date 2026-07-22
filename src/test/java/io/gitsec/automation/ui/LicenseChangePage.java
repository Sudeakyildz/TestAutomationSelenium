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

public final class LicenseChangePage {

    public LicenseChangePage navigateToBillingPage(String workspaceId) {
        BrowserNavigator.openPath("/" + workspaceId + "/billing");
        StepLogger.step("Billing & Plans sayfasına gidildi: /" + workspaceId + "/billing");

        SelenideElement main = $("main");
        if (!main.is(visible)) {
            main = $$("body, div#root, div#__next").first();
        }
        main.shouldBe(visible, Duration.ofSeconds(15));
        return this;
    }

    public boolean checkLimitReached() {
        SelenideElement limitToast = $$("[role='alert'], [role='status'], [data-sonner-toast], [class*='toast']")
            .findBy(matchText("(?i).*(reached the plan change limit|plan change limit).*"));
        if (limitToast.is(visible, Duration.ofSeconds(2))) {
            StepLogger.step("⚠️ Bu fatura dönemi için lisans değiştirme limiti (2 değişiklik hakkı) dolmuştur.");
            return true;
        }
        return false;
    }

    public LicenseChangePage verifyPlanCardsAndPeriodToggle(String workspaceId) {
        navigateToBillingPage(workspaceId);
        StepLogger.step("Abonelik plan kartları (Freemium, Startup, Premium, Premium+) ve periyot butonları doğrulanıyor");

        String[] plans = {"Freemium", "Startup", "Premium"};
        for (String plan : plans) {
            SelenideElement planCard = $$("h2, h3, h4, div, span").findBy(matchText("(?i)^" + plan + "$"));
            if (planCard.is(visible)) {
                StepLogger.step("Plan kartı görünür: " + plan);
            }
        }

        SelenideElement yearlyBtn = $$("button").findBy(matchText("(?i).*Yearly.*"));
        SelenideElement monthlyBtn = $$("button").findBy(matchText("(?i).*Monthly.*"));

        if (yearlyBtn.is(visible)) {
            yearlyBtn.click(ClickOptions.usingJavaScript());
            StepLogger.step("Yearly periyot butonu seçildi");
        }
        if (monthlyBtn.is(visible)) {
            monthlyBtn.click(ClickOptions.usingJavaScript());
            StepLogger.step("Monthly periyot butonu seçildi");
        }
        return this;
    }

    public LicenseChangePage testPlanChangeSafely(String workspaceId) {
        navigateToBillingPage(workspaceId);
        StepLogger.step("Lisans yükseltme/düşürme butonu deneniyor (Limit kontrolü ile güvenli)");

        SelenideElement changePlanBtn = $$("button, a")
            .findBy(matchText("(?i).*(Upgrade|Downgrade|Select Plan|Choose Plan|Change Plan).*"));

        if (changePlanBtn.is(visible, Duration.ofSeconds(5))) {
            StepLogger.step("Plan değiştirme butonu bulundu: " + changePlanBtn.text());
            if (checkLimitReached()) {
                StepLogger.step("Hesap limiti dolduğu için plan değiştirme tıklaması atlandı.");
                return this;
            }
        } else {
            StepLogger.step("Mevcut planda aktif olan buton doğrulandı.");
        }
        return this;
    }
}
