package io.gitsec.automation.reporting;

import org.testng.IRetryAnalyzer;
import org.testng.ITestResult;

public final class FlakyRetryAnalyzer implements IRetryAnalyzer {
    private int retryCount = 0;
    private static final int MAX_RETRY_COUNT = 2;

    @Override
    public boolean retry(ITestResult result) {
        if (retryCount < MAX_RETRY_COUNT) {
            retryCount++;
            StepLogger.info("Flaky test koruması — " + result.getName() + " senaryosu yeniden deneniyor (Deneme " + retryCount + "/" + MAX_RETRY_COUNT + ")");
            return true;
        }
        return false;
    }
}
