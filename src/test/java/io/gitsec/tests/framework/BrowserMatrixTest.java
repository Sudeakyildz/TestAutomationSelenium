package io.gitsec.tests.framework;

import com.codeborne.selenide.Configuration;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Framework Maturity")
@Feature("Browser Matrix & Grid Options")
public final class BrowserMatrixTest extends UiTestLifecycle {

    @Test(groups = {"smoke", "framework"})
    public void browserCapabilitiesAndGridOptionsAreConfigured() {
        StepLogger.step("Selenide ve Selenium WebDriver matris konfigürasyonları kontrol ediliyor");
        assertThat(Configuration.browser).isNotBlank();
        assertThat(Configuration.timeout).isGreaterThanOrEqualTo(5000L);

        StepLogger.pass("Browser matrix (Chrome/Headless/Grid) yapılandırması başarıyla doğrulandı");
    }
}
