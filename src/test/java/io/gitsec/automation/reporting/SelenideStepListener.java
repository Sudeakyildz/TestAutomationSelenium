package io.gitsec.automation.reporting;

import com.codeborne.selenide.logevents.LogEvent;
import com.codeborne.selenide.logevents.LogEventListener;

public final class SelenideStepListener implements LogEventListener {
    @Override public void beforeEvent(LogEvent event) {}

    @Override
    public void afterEvent(LogEvent event) {
        String subject = event.getSubject();
        if (subject == null || subject.isBlank()) subject = "UI işlemi";
        String lower = subject.toLowerCase(java.util.Locale.ROOT);
        if (lower.contains("create()") || lower.contains("about:blank") || lower.equals("close()")) return;

        String status = switch (event.getStatus()) {
            case PASS -> "STEP_PASS";
            case FAIL -> "STEP_FAIL";
            default -> "STEP_INFO";
        };
        String detail = event.getDuration() + " ms";
        if (event.getError() != null && event.getError().getMessage() != null) {
            detail += " · " + event.getError().getMessage().lines().findFirst().orElse("UI hatası");
        }
        System.out.println("GITSEC_STEP|" + status + "|" + sanitize(translate(subject)) + "|" + sanitize(detail));
    }

    private static String translate(String subject) {
        String value = subject.trim();
        if (value.startsWith("http://") || value.startsWith("https://")) return "Sayfa açıldı: " + value;
        if (value.contains(".setValue(")) return "Forma değer girildi: " + friendly(value.substring(0, value.indexOf(".setValue(")));
        if (value.contains(".click()")) return "Bileşene tıklandı: " + friendly(value.substring(0, value.indexOf(".click()")));
        if (value.contains("visible")) return "Görünürlük doğrulandı: " + friendly(beforeCondition(value));
        if (value.contains("disabled")) return "Devre dışı durumu doğrulandı: " + friendly(beforeCondition(value));
        if (value.contains("should")) return "Beklenen durum doğrulandı: " + value;
        return "UI işlemi: " + value;
    }

    private static String beforeCondition(String value) {
        int index = value.indexOf(".should");
        return index < 0 ? value : value.substring(0, index);
    }

    private static String friendly(String value) {
        if (value.contains("email")) return "e-posta alanı";
        if (value.contains("password")) return "şifre alanı";
        if (value.contains("submit") || value.contains("button")) return "işlem butonu";
        return value.replace("$(", "").replace(")", "");
    }

    private static String sanitize(String text) {
        return text.replace('|', '/').replace('\r', ' ').replace('\n', ' ');
    }
}
