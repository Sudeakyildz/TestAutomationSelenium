package io.gitsec.automation.reporting;

public final class StepLogger {
    private StepLogger() {}

    // ANSI renk kodları
    private static final String RESET  = "\u001B[0m";
    private static final String BOLD   = "\u001B[1m";
    private static final String GREEN  = "\u001B[32m";
    private static final String CYAN   = "\u001B[36m";
    private static final String YELLOW = "\u001B[33m";
    private static final String RED    = "\u001B[31m";
    private static final String DIM    = "\u001B[2m";

    public static void log(String stepName) { pass(stepName); }

    public static void step(String stepName) {
        System.out.println();
        System.out.println(BOLD + CYAN + "  >> " + stepName + RESET);
        System.out.println(machineFormat("STEP_INFO", stepName, "Bilgi"));
    }

    public static void pass(String stepName) {
        System.out.println(GREEN + "  [OK] " + stepName + RESET);
        System.out.println(machineFormat("STEP_PASS", stepName, "Tamamlandi"));
    }

    public static void info(String message) {
        System.out.println(DIM + "  [i] " + message + RESET);
        System.out.println(machineFormat("STEP_INFO", message, "Bilgi"));
    }

    public static void warn(String message) {
        System.out.println(YELLOW + "  [!] " + message + RESET);
        System.out.println(machineFormat("STEP_WARN", message, "Uyari"));
    }

    public static void fail(String message) {
        System.out.println(RED + "  [X] " + message + RESET);
        System.out.println(machineFormat("STEP_FAIL", message, "Basarisiz"));
    }

    public static void step(String stepName, Runnable action) {
        long start = System.currentTimeMillis();
        System.out.println();
        System.out.println(BOLD + CYAN + "  >> " + stepName + RESET);
        System.out.println(machineFormat("STEP_START", stepName, "Calistiriliyor"));
        try {
            action.run();
            long elapsed = System.currentTimeMillis() - start;
            System.out.println(GREEN + "  [OK] " + stepName + DIM + " (" + elapsed + " ms)" + RESET);
            System.out.println(machineFormat("STEP_PASS", stepName, elapsed + " ms"));
        } catch (Throwable throwable) {
            long elapsed = System.currentTimeMillis() - start;
            String message = throwable.getMessage() == null ? "Beklenmeyen hata" :
                throwable.getMessage().lines().findFirst().orElse("Beklenmeyen hata");
            System.out.println(RED + "  [X] " + stepName + " -- " + message + DIM + " (" + elapsed + " ms)" + RESET);
            System.out.println(machineFormat("STEP_FAIL", stepName, elapsed + " ms - " + sanitize(message)));
            throw throwable;
        }
    }

    private static String machineFormat(String status, String text, String detail) {
        return "GITSEC_STEP|" + status + "|" + sanitize(text) + "|" + sanitize(detail);
    }

    private static String sanitize(String text) {
        return text == null ? "" : text.replace('|', '/').replace('\r', ' ').replace('\n', ' ');
    }
}
