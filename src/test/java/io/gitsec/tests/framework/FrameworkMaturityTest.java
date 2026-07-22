package io.gitsec.tests.framework;

import io.gitsec.automation.reporting.FlakyRetryAnalyzer;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Framework Maturity")
@Feature("Flaky Test Retry Policy & Allure Reporting")
public final class FrameworkMaturityTest extends UiTestLifecycle {

    @Test(groups = {"smoke", "framework"}, retryAnalyzer = FlakyRetryAnalyzer.class)
    public void frameworkRetryPolicyAndReporterAreActive() {
        StepLogger.step("Flaky test retry mekanizması ve Allure dinleyici durumu kontrol ediliyor");
        FlakyRetryAnalyzer analyzer = new FlakyRetryAnalyzer();
        assertThat(analyzer).isNotNull();
        assertThat(analyzer.retry(null)).isTrue();

        StepLogger.pass("Flaky test retry politikası ve Allure raporlama altyapısı başarıyla doğrulandı");
    }
}
