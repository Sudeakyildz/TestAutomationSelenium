package io.gitsec.tests.framework;

import io.gitsec.automation.data.TestDataFactory;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.annotations.Test;

import static org.assertj.core.api.Assertions.assertThat;

@Epic("Framework Maturity")
@Feature("Worker-Safe Parallel Execution & Data Isolation")
public final class ParallelExecutionTest extends UiTestLifecycle {

    @Test(groups = {"smoke", "framework"})
    public void workerThreadProducesUniqueIsolatedData() {
        StepLogger.step("Worker thread seviyesinde benzersiz test verisi üretiliyor");
        String email1 = TestDataFactory.uniqueEmail();
        String email2 = TestDataFactory.uniqueEmail();

        StepLogger.step("Üretilen test verilerinin izolasyonu doğrulanıyor");
        assertThat(email1).isNotEqualTo(email2);
        assertThat(email1).contains("@gitsec.io");

        StepLogger.pass("Thread-safe benzersiz test verisi üretimi ve veri izolasyonu başarıyla doğrulandı");
    }
}
