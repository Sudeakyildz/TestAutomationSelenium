package io.gitsec.automation.reporting;

import com.codeborne.selenide.logevents.LogEvent;
import com.codeborne.selenide.logevents.LogEventListener;

public final class SelenideStepListener implements LogEventListener {
    @Override public void beforeEvent(LogEvent event) {}

    @Override
    public void afterEvent(LogEvent event) {
        String subject = event.getSubject();
        if (subject == null || subject.isBlank()) return;
        
        String lower = subject.toLowerCase(java.util.Locale.ROOT);

        // Filter low-level internal Selenium noise that confuses manual testers
        if (lower.contains("create()") || lower.contains("about:blank") || lower.equals("close()")
            || lower.contains("exists()") || lower.contains("get tag name()") 
            || lower.contains("scroll into view") || lower.contains("is(visible") 
            || lower.contains("is(hidden") || lower.contains("should be([visible")) {
            return;
        }

        String status = "STEP_INFO";
        if (event.getStatus() == LogEvent.EventStatus.PASS) {
            status = "STEP_PASS";
        } else if (event.getStatus() == LogEvent.EventStatus.FAIL) {
            status = "STEP_FAIL";
        }

        String detail = event.getDuration() + " ms";
        if (event.getError() != null && event.getError().getMessage() != null) {
            detail += " · " + event.getError().getMessage().lines().findFirst().orElse("UI hatası");
        }
        System.out.println("GITSEC_STEP|" + status + "|" + sanitize(translate(subject)) + "|" + sanitize(detail));
    }

    private static String translate(String subject) {
        String value = subject.trim();
        if (value.startsWith("http://") || value.startsWith("https://")) {
            return formatFriendlyUrl(value);
        }
        if (value.contains(".setValue(")) return "Forma değer girildi";
        if (value.contains(".click()")) return "Butona tıklandı";
        return value;
    }

    private static String formatFriendlyUrl(String url) {
        if (url.contains("/repositories/add")) return "Sayfa açıldı: Sağlayıcı Ekleme (Add Provider) Sayfası";
        if (url.contains("/repositories/github")) return "Sayfa açıldı: GitHub Depoları Sayfası";
        if (url.contains("/dashboard")) return "Sayfa açıldı: GitSec Ana Kontrol Paneli (Dashboard)";
        if (url.contains("github.com/login")) return "Sayfa açıldı: GitHub Kullanıcı Giriş Penceresi";
        if (url.contains("github.com/apps") || url.contains("github.com/settings")) return "Sayfa açıldı: GitHub Uygulama Yetkilendirme / İzin Penceresi";
        if (url.contains("github.com")) return "Sayfa açıldı: GitHub OAuth Penceresi";
        return "Sayfa açıldı: " + url;
    }

    private static String sanitize(String text) {
        return text.replace('|', '/').replace('\r', ' ').replace('\n', ' ');
    }
}

