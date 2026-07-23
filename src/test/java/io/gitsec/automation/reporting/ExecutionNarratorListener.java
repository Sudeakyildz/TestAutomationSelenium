package io.gitsec.automation.reporting;

import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestListener;
import org.testng.ITestResult;

public final class ExecutionNarratorListener implements ITestListener, ISuiteListener {

    private static final String RESET  = "\u001B[0m";
    private static final String BOLD   = "\u001B[1m";
    private static final String GREEN  = "\u001B[32m";
    private static final String RED    = "\u001B[31m";
    private static final String YELLOW = "\u001B[33m";
    private static final String CYAN   = "\u001B[36m";
    private static final String DIM    = "\u001B[2m";

    @Override
    public void onStart(ISuite suite) {
        System.out.println();
        System.out.println(BOLD + CYAN + "================================================================" + RESET);
        System.out.println(BOLD + CYAN + "  TEST SUITE: " + suite.getName() + RESET);
        System.out.println(BOLD + CYAN + "================================================================" + RESET);
        System.out.println(machineFormat("SUITE_START", suite.getName(), "Test paketi hazirlaniyor"));
    }

    @Override
    public void onFinish(ISuite suite) {
        System.out.println();
        System.out.println(BOLD + DIM + "----------------------------------------------------------------" + RESET);
        System.out.println(BOLD + CYAN + "  Suite tamamlandi: " + suite.getName() + RESET);
        System.out.println(BOLD + DIM + "----------------------------------------------------------------" + RESET);
        System.out.println(machineFormat("SUITE_END", suite.getName(), "Test paketi tamamlandi"));
    }

    @Override
    public void onTestStart(ITestResult result) {
        System.out.println();
        System.out.println(BOLD + DIM + "+--------------------------------------------------------------+" + RESET);
        System.out.println(BOLD + "|  TEST: " + title(result) + RESET);
        System.out.println(BOLD + DIM + "+--------------------------------------------------------------+" + RESET);
        System.out.println(machineFormat("TEST_START", title(result), description(result, "Senaryo calistiriliyor")));
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        System.out.println();
        System.out.println(BOLD + GREEN + "  [PASS] " + title(result) + DIM + " (" + duration(result) + " ms)" + RESET);
        System.out.println(machineFormat("PASS", title(result), duration(result) + " ms"));
    }

    @Override
    public void onTestFailure(ITestResult result) {
        System.out.println();
        System.out.println(BOLD + RED + "  [FAIL] " + title(result) + DIM + " (" + duration(result) + " ms)" + RESET);
        System.out.println(RED + "  Sebep: " + message(result, "Beklenmeyen test hatasi") + RESET);
        System.out.println(machineFormat("FAIL", title(result), duration(result) + " ms - " + message(result, "Beklenmeyen test hatasi")));
    }

    @Override
    public void onTestSkipped(ITestResult result) {
        System.out.println();
        System.out.println(BOLD + YELLOW + "  [SKIP] " + title(result) + RESET);
        System.out.println(YELLOW + "  Sebep: " + message(result, "Calistirma kosulu saglanmadi") + RESET);
        System.out.println(machineFormat("SKIP", title(result), message(result, "Calistirma kosulu saglanmadi")));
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

    private static String machineFormat(String type, String title, String detail) {
        return "GITSEC_EVENT|" + type + "|" + sanitize(title) + "|" + sanitize(detail);
    }

    private static String sanitize(String text) {
        return text.replace('|', '/').replace('\r', ' ').replace('\n', ' ');
    }
}
