package io.gitsec.automation.reporting;

public final class StepLogger {
    private StepLogger() {}

    public static void log(String stepName) { pass(stepName); }

    public static void step(String stepName) {
        System.out.println("[ADIM] " + stepName);
        System.out.println("GITSEC_STEP|STEP_INFO|" + sanitize(stepName) + "|Bilgi");
    }

    public static void pass(String stepName) {
        System.out.println("[BAŞARILI] " + stepName);
        System.out.println("GITSEC_STEP|STEP_PASS|" + sanitize(stepName) + "|Tamamlandı");
    }

    public static void info(String message) {
        System.out.println("[BİLGİ] " + message);
        System.out.println("GITSEC_STEP|STEP_INFO|" + sanitize(message) + "|Bilgi");
    }

    public static void step(String stepName, Runnable action) {
        long start = System.currentTimeMillis();
        System.out.println("[ADIM] " + stepName);
        System.out.println("GITSEC_STEP|STEP_START|" + sanitize(stepName) + "|Çalıştırılıyor");
        try {
            action.run();
            System.out.println("GITSEC_STEP|STEP_PASS|" + sanitize(stepName) + "|"
                + (System.currentTimeMillis() - start) + " ms");
        } catch (Throwable throwable) {
            String message = throwable.getMessage() == null ? "Beklenmeyen hata" :
                throwable.getMessage().lines().findFirst().orElse("Beklenmeyen hata");
            System.out.println("GITSEC_STEP|STEP_FAIL|" + sanitize(stepName) + "|"
                + (System.currentTimeMillis() - start) + " ms · " + sanitize(message));
            throw throwable;
        }
    }

    private static String sanitize(String text) {
        return text == null ? "" : text.replace('|', '/').replace('\r', ' ').replace('\n', ' ');
    }
}
