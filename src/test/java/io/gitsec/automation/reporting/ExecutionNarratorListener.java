package io.gitsec.automation.reporting;

import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

public final class ExecutionNarratorListener implements ITestListener, ISuiteListener {
    @Override public void onStart(ISuite suite) { event("SUITE_START", suite.getName(), "Test paketi hazırlanıyor"); }
    @Override public void onFinish(ISuite suite) { event("SUITE_END", suite.getName(), "Test paketi tamamlandı"); }
    @Override public void onTestStart(ITestResult result) {
        event("TEST_START", title(result), description(result, "Senaryo çalıştırılıyor"));
    }
    @Override public void onTestSuccess(ITestResult result) {
        event("PASS", title(result), duration(result) + " ms");
    }
    @Override public void onTestFailure(ITestResult result) {
        event("FAIL", title(result), duration(result) + " ms · " + message(result, "Beklenmeyen test hatası"));
    }
    @Override public void onTestSkipped(ITestResult result) {
        event("SKIP", title(result), message(result, "Çalıştırma koşulu sağlanmadı"));
    }

    private static String title(ITestResult result) {
        String description = result.getMethod().getDescription();
        return description == null || description.isBlank()
            ? humanize(result.getMethod().getMethodName()) : description;
    }

    private static String description(ITestResult result, String fallback) {
        String value = result.getMethod().getDescription();
        return value == null || value.isBlank() ? fallback : value;
    }

    private static String humanize(String method) {
        return method.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase(java.util.Locale.forLanguageTag("tr-TR"));
    }

    private static long duration(ITestResult result) {
        return Math.max(0, result.getEndMillis() - result.getStartMillis());
    }

    private static String message(ITestResult result, String fallback) {
        if (result.getThrowable() == null || result.getThrowable().getMessage() == null) return fallback;
        return result.getThrowable().getMessage().replace('|', '/').lines().findFirst().orElse(fallback);
    }

    private static void event(String type, String title, String detail) {
        System.out.println("[GITSEC] " + type + " -> " + title + " (" + detail + ")");
        System.out.println("GITSEC_EVENT|" + type + "|" + sanitize(title) + "|" + sanitize(detail));
    }

    private static String sanitize(String text) {
        return text.replace('|', '/').replace('\r', ' ').replace('\n', ' ');
    }
}
