package io.gitsec.automation.reporting;

import com.codeborne.selenide.logevents.LogEvent;
import com.codeborne.selenide.logevents.LogEventListener;

public final class SelenideStepListener implements LogEventListener {

    private static final String RESET  = "\u001B[0m";
    private static final String GREEN  = "\u001B[32m";
    private static final String RED    = "\u001B[31m";
    private static final String DIM    = "\u001B[2m";

    @Override public void beforeEvent(LogEvent event) {}

    @Override
    public void afterEvent(LogEvent event) {
        String subject = event.getSubject();
        if (subject == null || subject.isBlank()) subject = "UI islemi";
        String lower = subject.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("create()") || lower.contains("about:blank") || lower.equals("close()")) return;

        String status = switch (event.getStatus()) {
            case PASS -> "STEP_PASS";
            case FAIL -> "STEP_FAIL";
            default -> "STEP_INFO";
        };

        String translated = translate(subject);
        long duration = event.getDuration();
        String detail = duration + " ms";

        if (event.getError() != null && event.getError().getMessage() != null) {
            detail += " - " + event.getError().getMessage().lines().findFirst().orElse("UI hatasi");
        }

        // Insan-okunabilir satir
        String color = event.getStatus() == LogEvent.EventStatus.FAIL ? RED : DIM;
        String icon  = event.getStatus() == LogEvent.EventStatus.FAIL ? "    [X] " : "      . ";
        System.out.println(color + icon + translated + " " + DIM + "(" + duration + " ms)" + RESET);

        // Makine-okunabilir satir
        System.out.println("GITSEC_STEP|" + status + "|" + sanitize(translated) + "|" + sanitize(detail));
    }

    private static String translate(String subject) {
        String value = subject.trim();
        if (value.startsWith("http://") || value.startsWith("https://")) {
            // URL'den basic auth bilgisini temizle
            String clean = value.replaceAll("://[^@]+@", "://");
            return "open -> " + clean;
        }
        if (value.contains(".setValue(")) return "setValue -> " + friendly(value.substring(0, value.indexOf(".setValue(")));
        if (value.contains(".click()")) return "click -> " + friendly(value.substring(0, value.indexOf(".click()")));
        if (value.contains("visible")) return "visible OK -> " + friendly(beforeCondition(value));
        if (value.contains("disabled")) return "disabled OK -> " + friendly(beforeCondition(value));
        if (value.contains("should")) return "assert -> " + value;
        return value;
    }

    private static String beforeCondition(String value) {
        int index = value.indexOf(".should");
        return index < 0 ? value : value.substring(0, index);
    }

    private static String friendly(String value) {
        if (value.contains("email")) return "email field";
        if (value.contains("password")) return "password field";
        if (value.contains("submit") || value.contains("button")) return "submit button";
        return value.replace("$(", "").replace(")", "");
    }

    private static String sanitize(String text) {
        return text.replace('|', '/').replace('\r', ' ').replace('\n', ' ');
    }
}
