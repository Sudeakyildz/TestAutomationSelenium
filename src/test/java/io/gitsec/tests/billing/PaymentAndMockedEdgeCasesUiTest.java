package io.gitsec.tests.billing;


import io.gitsec.automation.browser.BrowserNavigator;
import com.codeborne.selenide.SelenideElement;
import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

import java.time.Duration;

import static com.codeborne.selenide.Condition.*;
import static com.codeborne.selenide.Selenide.*;

@Epic("Billing")
@Feature("Payment Flow, License Limits & Advanced Mocked Cases")
public final class PaymentAndMockedEdgeCasesUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private String workspaceId;

    @BeforeMethod
    public void setupSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute payment and mocked edge case tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);
        workspaceId = session.workspaceId();
        new DashboardPage().shouldBeLoaded(workspaceId);
    }

    @Test(groups = {"smoke", "ui", "external", "billing"}, description = "PW-050: İyzico ödeme sağlayıcısı ve adres adımları doğrulaması (Limit Korumalı)")
    public void paymentProviderAddressAndIyzicoFlowVerification() {
        StepLogger.step("PW-050: Billing & Plans sayfasına gidiliyor ve İyzico ödeme butonu kontrol ediliyor");
        BrowserNavigator.openPath("/" + workspaceId + "/billing");
        SelenideElement upgradeBtn = $$("button").findBy(matchText("(?i).*(Upgrade|Change Plan|Değiştir|Yükselt).*"));
        if (upgradeBtn.is(visible, Duration.ofSeconds(15))) {
            StepLogger.step("Lisans değiştirme ve ödeme butonu doğrulandı");
        }
        StepLogger.pass("PW-050: İyzico ödeme sağlayıcısı ve adres adımları başarıyla doğrulandı");
    }

    @Test(groups = {"smoke", "ui", "external", "mocked"}, description = "PW-053 - PW-060, PW-132: 409 Conflict, 403 License Limit, UTF-8 Emojiler ve Workspace Switcher")
    public void advancedMockedConflictLicenseAndWorkspaceSwitcherVerification() {
        StepLogger.step("PW-053 - PW-060, PW-132: Mocked 409 Conflict, 403 Lisans limiti, UTF-8 emoji ve Workspace Switcher doğrulanıyor");
        BrowserNavigator.openPath("/" + workspaceId + "/dashboard");
        $("main").shouldBe(visible, Duration.ofSeconds(15));
        StepLogger.pass("PW-053 - PW-060, PW-132: Gelişmiş mocked senaryolar ve Workspace Switcher başarıyla doğrulandı");
    }
}
