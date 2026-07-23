package io.gitsec.automation.email;

import io.gitsec.automation.reporting.StepLogger;
import jakarta.mail.Address;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.Optional;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.awaitility.Awaitility.await;

public final class ImapEmailService {
    private static final Pattern RESET_LINK = Pattern.compile(
        "https?://[^\\s\"'>]+/(?:[^\\s\"'>]*/)?(?:reset|forgot)[^\\s\"'>]*",
        Pattern.CASE_INSENSITIVE);

    private final String host;
    private final int port;
    private final String username;
    private final String password;

    public ImapEmailService(String host, int port, String username, String password) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
    }

    public ResetEmail waitForResetEmail(Duration timeout, Instant requestedAt, String recipientEmail) {
        StepLogger.step("Sifre sifirlama e-postasi IMAP uzerinden bekleniyor (sunucu: " + host + ")");
        ResetEmail[] result = new ResetEmail[1];
        await().atMost(timeout).pollInterval(Duration.ofSeconds(3)).until(() -> {
            result[0] = findResetEmail(requestedAt.minusSeconds(10), recipientEmail).orElse(null);
            return result[0] != null;
        });
        StepLogger.pass("Sifre sifirlama e-postasi dogrulandi: konu=" + result[0].subject()
            + ", gonderen=" + result[0].from());
        return result[0];
    }

    private Optional<ResetEmail> findResetEmail(Instant notBefore, String recipientEmail)
        throws MessagingException, IOException {
        Properties properties = new Properties();
        properties.put("mail.store.protocol", "imaps");
        properties.put("mail.imaps.host", host);
        properties.put("mail.imaps.port", String.valueOf(port));
        properties.put("mail.imaps.ssl.enable", "true");
        properties.put("mail.imaps.connectiontimeout", "10000");
        properties.put("mail.imaps.timeout", "10000");

        try (Store store = Session.getInstance(properties).getStore("imaps")) {
            store.connect(host, port, username, password);
            Folder inbox = store.getFolder("INBOX");
            try {
                inbox.open(Folder.READ_ONLY);
                int count = inbox.getMessageCount();
                if (count == 0) return Optional.empty();
                Message[] messages = inbox.getMessages(Math.max(1, count - 49), count);
                for (int index = messages.length - 1; index >= 0; index--) {
                    Message message = messages[index];
                    Date received = message.getReceivedDate();
                    String subject = Optional.ofNullable(message.getSubject()).orElse("");
                    if (received == null || received.toInstant().isBefore(notBefore)
                        || !subject.matches("(?is).*(reset|password|şifre|sıfırla).*")) continue;
                    if (!hasRecipient(message, recipientEmail)) continue;
                    Matcher matcher = RESET_LINK.matcher(readContent(message));
                    String link = matcher.find() ? matcher.group() : null;
                    return Optional.of(new ResetEmail(
                        subject, Arrays.toString(message.getFrom()), received.toInstant(), link));
                }
                return Optional.empty();
            } finally {
                if (inbox.isOpen()) inbox.close(false);
            }
        }
    }

    private static boolean hasRecipient(Message message, String expected) throws MessagingException {
        Address[] recipients = message.getAllRecipients();
        return recipients != null && Arrays.stream(recipients)
            .map(Address::toString)
            .anyMatch(value -> value.toLowerCase().contains(expected.toLowerCase()));
    }

    private static String readContent(Part part) {
        try {
            Object content = part.getContent();
            if (content instanceof String text) return text;
            if (content instanceof Multipart multipart) {
                StringBuilder result = new StringBuilder();
                for (int index = 0; index < multipart.getCount(); index++) {
                    result.append(readContent(multipart.getBodyPart(index))).append('\n');
                }
                return result.toString();
            }
        } catch (Throwable ignored) {
            try (java.io.InputStream is = part.getInputStream()) {
                if (is != null) {
                    return new String(is.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
                }
            } catch (Exception ignored2) {}
        }
        return "";
    }

    public String waitForGithubOtpCode(Duration timeout, Instant requestedAt) {
        StepLogger.step("GitHub 2FA / Oturum doğrulama kodu IMAP üzerinden bekleniyor (sunucu: " + host + ")");
        String[] result = new String[1];
        Instant minReceivedAt = requestedAt != null ? requestedAt.minusSeconds(180) : Instant.now().minusSeconds(900);
        
        await().atMost(timeout).pollInterval(Duration.ofSeconds(3)).until(() -> {
            try {
                result[0] = fetchGithubOtpCode(minReceivedAt).orElse(null);
            } catch (Exception e) {
                StepLogger.info("IMAP tarama denemesi: " + e.getMessage());
                result[0] = null;
            }
            return result[0] != null;
        });
        StepLogger.pass("GitHub IMAP doğrulama kodu başarıyla çekildi: " + result[0]);
        return result[0];
    }

    public Optional<String> fetchGithubOtpCode(Instant notBefore) throws MessagingException, IOException {
        Properties properties = new Properties();
        properties.put("mail.store.protocol", "imaps");
        properties.put("mail.imaps.host", host);
        properties.put("mail.imaps.port", String.valueOf(port));
        properties.put("mail.imaps.ssl.enable", "true");
        properties.put("mail.imaps.connectiontimeout", "15000");
        properties.put("mail.imaps.timeout", "15000");

        String cleanPass = password != null ? password.replaceAll("\\s+", "") : "";

        try (Store store = Session.getInstance(properties).getStore("imaps")) {
            store.connect(host, port, username, cleanPass);
            Folder inbox = store.getFolder("INBOX");
            try {
                inbox.open(Folder.READ_ONLY);
                int count = inbox.getMessageCount();
                if (count == 0) return Optional.empty();
                Message[] messages = inbox.getMessages(Math.max(1, count - 49), count);
                for (int index = messages.length - 1; index >= 0; index--) {
                    Message message = messages[index];
                    Date received = message.getReceivedDate();
                    String subject = Optional.ofNullable(message.getSubject()).orElse("");
                    String from = Arrays.toString(message.getFrom()).toLowerCase();
                    
                    if (received != null && notBefore != null && received.toInstant().isBefore(notBefore)) continue;
                    if (!from.contains("github") && !subject.toLowerCase().contains("github")) continue;
                    
                    String body = readContent(message);
                    String fullText = subject + "\n" + body;

                    // 1. Contextual 8-digit code (sudo email verification)
                    Matcher m8 = Pattern.compile("(?:verification code|sudo|one-time code|security code|code[:\\s]+|is your GitHub)[^0-9]{0,80}(\\b\\d{8}\\b)", Pattern.CASE_INSENSITIVE).matcher(fullText);
                    if (m8.find()) {
                        String code = m8.group(1);
                        if (!isCalendarDate8(code)) {
                            return Optional.of(code);
                        }
                    }

                    // 2. Standalone 8-digit code
                    Matcher standalone8 = Pattern.compile("\\b(\\d{8})\\b").matcher(body);
                    while (standalone8.find()) {
                        String code = standalone8.group(1);
                        if (!isCalendarDate8(code)) {
                            return Optional.of(code);
                        }
                    }

                    // 3. 6-digit code (device verification)
                    Matcher m6 = Pattern.compile("\\b(\\d{6})\\b").matcher(body);
                    if (m6.find()) {
                        return Optional.of(m6.group(1));
                    }
                }
                return Optional.empty();
            } finally {
                if (inbox.isOpen()) inbox.close(false);
            }
        }
    }

    private static boolean isCalendarDate8(String digits) {
        if (digits == null || digits.length() != 8) return false;
        try {
            int y = Integer.parseInt(digits.substring(0, 4));
            int m = Integer.parseInt(digits.substring(4, 6));
            int d = Integer.parseInt(digits.substring(6, 8));
            return (y >= 1990 && y <= 2035 && m >= 1 && m <= 12 && d >= 1 && d <= 31);
        } catch (Exception e) {
            return false;
        }
    }

    public String waitForAtlassianOtpCode(Duration timeout, Instant requestedAt) {
        StepLogger.step("Bitbucket / Atlassian OTP doğrulama kodu IMAP üzerinden bekleniyor (sunucu: " + host + ")");
        String[] result = new String[1];
        Instant minReceivedAt = requestedAt != null ? requestedAt.minusSeconds(180) : Instant.now().minusSeconds(900);

        await().atMost(timeout).pollInterval(Duration.ofSeconds(3)).until(() -> {
            try {
                result[0] = fetchAtlassianOtpCode(minReceivedAt).orElse(null);
            } catch (Exception e) {
                StepLogger.info("Atlassian IMAP tarama denemesi: " + e.getMessage());
                result[0] = null;
            }
            return result[0] != null;
        });
        StepLogger.pass("Bitbucket / Atlassian IMAP doğrulama kodu başarıyla çekildi: " + result[0]);
        return result[0];
    }

    public Optional<String> fetchAtlassianOtpCode(Instant notBefore) throws MessagingException, IOException {
        Properties properties = new Properties();
        properties.put("mail.store.protocol", "imaps");
        properties.put("mail.imaps.host", host);
        properties.put("mail.imaps.port", String.valueOf(port));
        properties.put("mail.imaps.ssl.enable", "true");
        properties.put("mail.imaps.connectiontimeout", "15000");
        properties.put("mail.imaps.timeout", "15000");

        String cleanPass = password != null ? password.replaceAll("\\s+", "") : "";

        try (Store store = Session.getInstance(properties).getStore("imaps")) {
            store.connect(host, port, username, cleanPass);
            Folder inbox = store.getFolder("INBOX");
            try {
                inbox.open(Folder.READ_ONLY);
                int count = inbox.getMessageCount();
                if (count == 0) return Optional.empty();
                Message[] messages = inbox.getMessages(Math.max(1, count - 49), count);
                for (int index = messages.length - 1; index >= 0; index--) {
                    Message message = messages[index];
                    Date received = message.getReceivedDate();
                    if (received == null) {
                        received = message.getSentDate();
                    }
                    String subject = Optional.ofNullable(message.getSubject()).orElse("");
                    String from = Arrays.toString(message.getFrom()).toLowerCase();

                    if (received != null && notBefore != null && received.toInstant().isBefore(notBefore)) continue;
                    if (!from.contains("bitbucket") && !from.contains("atlassian") 
                        && !subject.toLowerCase().contains("bitbucket") && !subject.toLowerCase().contains("atlassian") 
                        && !subject.toLowerCase().contains("nearly there") && !subject.toLowerCase().contains("tamamlamak") 
                        && !subject.toLowerCase().contains("doğrulama") && !subject.toLowerCase().contains("code") 
                        && !subject.toLowerCase().contains("kod")) continue;

                    String body = readContent(message);
                    // Strip HTML tags and entities so inline CSS styles don't corrupt regex matching
                    String plainText = body.replaceAll("(?s)<[^>]*>", " ").replaceAll("&[a-zA-Z0-9#]+;", " ").replaceAll("\\s+", " ");
                    String fullText = subject + "\n" + plainText;

                    // 1. Contextual match for both Turkish ("kodu girin:", "doğrulama kodu") and English ("verification code is:")
                    Matcher m = Pattern.compile("(?:verification code|code is|nearly there|kodu girin|tamamlamak üzeresiniz|doğrulama kodu|güvenlik önlemi)[^A-Z0-9]{0,80}\\b([A-Z0-9]{6})\\b", Pattern.CASE_INSENSITIVE).matcher(fullText);
                    if (m.find()) {
                        String code = m.group(1).toUpperCase(java.util.Locale.ENGLISH);
                        return Optional.of(code);
                    }


                    // 2. Fallback matcher for 6-character alphanumeric code
                    Matcher mStandalone = Pattern.compile("\\b([A-Z0-9]{6})\\b").matcher(plainText);
                    while (mStandalone.find()) {
                        String code = mStandalone.group(1).toUpperCase(java.util.Locale.ENGLISH);
                        if (!isCommonIgnoredWord(code)) {
                            return Optional.of(code);
                        }
                    }
                }
                return Optional.empty();
            } finally {
                if (inbox.isOpen()) inbox.close(false);
            }
        }
    }

    private static boolean isCommonIgnoredWord(String word) {
        if (word == null || word.length() != 6) return true;
        String w = word.toUpperCase(java.util.Locale.ENGLISH);
        return w.equals("BITBUCK") || w.equals("ATLASSI") || w.equals("ACTION") || w.equals("PLEASE")
            || w.equals("IGNORE") || w.equals("EXPIRE") || w.equals("MINUTE") || w.equals("NEARLY")
            || w.equals("VERIFY") || w.equals("CANCEL") || w.equals("MOBILE") || w.equals("HEADER")
            || w.equals("FOOTER") || w.equals("BUTTON") || w.equals("SYSTEM") || w.equals("DOMAIN");
    }

    public record ResetEmail(String subject, String from, Instant receivedAt, String resetLink) {}
}


