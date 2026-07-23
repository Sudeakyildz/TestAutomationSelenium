package io.gitsec.dashboard;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Local-only control plane for GitSec Selenium suites. */
public final class AutomationDashboardServer {
    private static final int PORT = Integer.getInteger("dashboard.port", 4317);
    private static final int MAX_LOGS = 4_000;
    private static final Path LOCAL_MAVEN_REPOSITORY = Path.of(System.getProperty(
        "dashboard.maven.repo",
        "C:\\Users\\ridva\\Documents\\Codex\\2026-07-18\\c-users-ridva-desktop-testautomation\\work\\m2repo"));
    private static final Map<String, SuiteTarget> TARGETS = targets();
    private static final List<LogEntry> LOGS = new CopyOnWriteArrayList<>();
    private static final Set<HttpExchange> SSE_CLIENTS = new CopyOnWriteArraySet<>();
    private static final ExecutorService EXECUTOR = Executors.newVirtualThreadPerTaskExecutor();

    private static ActiveRun activeRun;
    private static RunSnapshot lastRun = RunSnapshot.idle();

    public record ModeTarget(String label, String description, List<String> arguments) {}
    public record SuiteTarget(
        String name, String description, String category, String icon,
        ModeTarget happy, ModeTarget edge, ModeTarget all) {}
    private record LogEntry(String runId, String cardId, String level, String message, long timestamp) {}
    private record ActiveRun(String runId, String cardId, String targetId, String mode,
                             String targetName, Process process, long startedAt, boolean stopRequested) {
        ActiveRun stopping() {
            return new ActiveRun(runId, cardId, targetId, mode, targetName, process, startedAt, true);
        }
    }
    private record RunSnapshot(String runId, String cardId, String targetId, String mode,
                               String targetName, String state, Integer exitCode,
                               long startedAt, long finishedAt) {
        static RunSnapshot idle() {
            return new RunSnapshot("", "", "", "", "", "idle", null, 0, 0);
        }
    }

    private AutomationDashboardServer() {}

    public static void main(String[] args) throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", PORT), 0);
        server.createContext("/", AutomationDashboardServer::handle);
        server.setExecutor(EXECUTOR);
        server.start();
        Thread.ofVirtual().start(AutomationDashboardServer::heartbeatLoop);
        System.out.println("[GITSEC] Test Otomasyon Merkezi hazır: http://127.0.0.1:" + PORT);
    }

    private static void handle(HttpExchange exchange) throws IOException {
        addSecurityHeaders(exchange);
        String path = exchange.getRequestURI().getPath();
        String method = exchange.getRequestMethod();
        try {
            if ("GET".equals(method) && "/".equals(path)) {
                serveResource(exchange, "/dashboard/index.html", "text/html; charset=utf-8");
            } else if ("GET".equals(method) && "/gitsec-logo.svg".equals(path)) {
                serveResource(exchange, "/dashboard/gitsec-logo.svg", "image/svg+xml; charset=utf-8");
            } else if ("GET".equals(method) && "/favicon.svg".equals(path)) {
                serveResource(exchange, "/dashboard/gitsec-favicon.svg", "image/svg+xml; charset=utf-8");
            } else if ("GET".equals(method) && path.startsWith("/allure-report/")) {
                serveAllureReport(exchange, path.substring("/allure-report/".length()));
            } else if ("GET".equals(method) && "/api/catalog".equals(path)) {
                sendJson(exchange, 200, catalogJson());
            } else if ("GET".equals(method) && "/api/status".equals(path)) {
                sendJson(exchange, 200, statusJson());
            } else if ("GET".equals(method) && "/api/env".equals(path)) {
                readEnvironment(exchange);
            } else if ("POST".equals(method) && "/api/env".equals(path)) {
                saveEnvironment(exchange);
            } else if ("POST".equals(method) && "/api/env/reveal".equals(path)) {
                revealEnvironmentValue(exchange);
            } else if ("GET".equals(method) && "/api/logs".equals(path)) {
                openEventStream(exchange);
            } else if ("POST".equals(method) && "/api/run".equals(path)) {
                startRun(exchange);
            } else if ("POST".equals(method) && "/api/stop".equals(path)) {
                stopRun(exchange);
            } else if ("POST".equals(method) && "/api/clear-logs".equals(path)) {
                clearLogs(exchange);
            } else if ("POST".equals(method) && "/api/allure".equals(path)) {
                openAllure(exchange);
            } else {
                sendJson(exchange, 404, "{\"error\":\"Kaynak bulunamadı\"}");
            }
        } catch (IllegalArgumentException exception) {
            sendJson(exchange, 400, jsonError(exception.getMessage()));
        } catch (Exception exception) {
            sendJson(exchange, 500, jsonError("Sunucu hatası: " + safeMessage(exception)));
        }
    }

    private static synchronized void startRun(HttpExchange exchange) throws IOException {
        if (activeRun != null && activeRun.process().isAlive()) {
            sendJson(exchange, 409, jsonError("Başka bir test çalışıyor. Önce tamamlanmasını bekleyin veya durdurun."));
            return;
        }

        String body = readBody(exchange);
        String targetId = requiredJsonValue(body, "target");
        String mode = jsonValue(body, "mode").toLowerCase(Locale.ROOT);
        if (mode.isBlank()) mode = "all";
        boolean headed = Boolean.parseBoolean(jsonValue(body, "headed"));
        boolean skipGlobalSetup = Boolean.parseBoolean(jsonValue(body, "skipGlobalSetup"));
        SuiteTarget suite = TARGETS.get(targetId);
        if (suite == null) throw new IllegalArgumentException("Bilinmeyen test paketi: " + targetId);
        ModeTarget selected = selectMode(suite, mode);

        String runId = UUID.randomUUID().toString();
        String cardId = "suite-" + targetId;
        List<String> command = new ArrayList<>(List.of(
            "cmd.exe", "/d", "/s", "/c", "mvnw.cmd", "-o",
            "-Dmaven.repo.local=" + LOCAL_MAVEN_REPOSITORY.toAbsolutePath().normalize(), "test",
            "-Dsurefire.useFile=false", "-DRUN_EXTERNAL=true",
            "-DSKIP_GLOBAL_SETUP=" + skipGlobalSetup,
            "-Dheadless=" + !headed, "-Dfile.encoding=UTF-8",
            "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8"));
        command.addAll(selected.arguments());

        Path envFile = environmentFile();
        if (Files.isRegularFile(envFile)) command.add("-Denv.file=" + envFile.toAbsolutePath().normalize());

        ProcessBuilder builder = new ProcessBuilder(command);
        builder.directory(Path.of(System.getProperty("user.dir")).toFile());
        builder.redirectErrorStream(true);
        builder.environment().put("RUN_EXTERNAL", "true");
        builder.environment().put("SKIP_GLOBAL_SETUP", Boolean.toString(skipGlobalSetup));
        String encodingOptions = "-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8";
        appendEnvironmentOptions(builder.environment(), "JAVA_TOOL_OPTIONS", encodingOptions);
        appendEnvironmentOptions(builder.environment(), "MAVEN_OPTS", encodingOptions);
        putIfPresent(builder.environment(), "E2E_CODE_PROVIDER", jsonValue(body, "codeProvider"));
        applySchedulerInputs(builder.environment(), body);

        Process process = builder.start();
        long startedAt = System.currentTimeMillis();
        activeRun = new ActiveRun(runId, cardId, targetId, mode, suite.name(), process, startedAt, false);
        lastRun = new RunSnapshot(runId, cardId, targetId, mode, suite.name(), "running", null, startedAt, 0);
        LOGS.clear();
        broadcast("clear", "{}");
        appendLog(runId, cardId, "run", "Test paketi başlatıldı: " + suite.name()
            + " · Mod: " + selected.label() + " · Tarayıcı: " + (headed ? "görünür" : "arka plan"));
        appendLog(runId, cardId, "info", skipGlobalSetup
            ? "Global authentication hazırlığı kullanıcı tercihiyle atlanacak."
            : "Global authentication yalnızca seçili test paketi oturum gerektiriyorsa hazırlanacak.");
        broadcastStatus();
        Thread.ofVirtual().start(() -> streamProcess(process, runId, cardId));
        sendJson(exchange, 202, "{\"started\":true,\"runId\":\"" + runId + "\"}");
    }

    private static void applySchedulerInputs(Map<String, String> environment, String body) {
        putIfPresent(environment, "E2E_SCHEDULE_NAME", jsonValue(body, "scheduleName"));
        putIfPresent(environment, "E2E_SCHEDULE_TYPE", jsonValue(body, "scheduleType"));
        putIfPresent(environment, "E2E_SCHEDULE_TIME", jsonValue(body, "scheduleTime"));
        putIfPresent(environment, "E2E_WEEKLY_DAY", jsonValue(body, "weeklyDay"));
        putIfPresent(environment, "E2E_MONTHLY_DAY", jsonValue(body, "monthlyDay"));
        putIfPresent(environment, "E2E_CRON_EXPR", jsonValue(body, "cronExpression"));
        putIfPresent(environment, "E2E_TIMEZONE", jsonValue(body, "timezone"));
        putIfPresent(environment, "E2E_SCHEDULER_CLEANUP", jsonValue(body, "schedulerCleanup"));
        putIfPresent(environment, "E2E_INCLUDE_CODE", jsonValue(body, "includeCode"));
        putIfPresent(environment, "E2E_INCLUDE_PR", jsonValue(body, "includePr"));
        putIfPresent(environment, "E2E_INCLUDE_ISSUES", jsonValue(body, "includeIssues"));
    }

    private static void putIfPresent(Map<String, String> target, String key, String value) {
        if (!value.isBlank()) target.put(key, value);
    }

    private static Path environmentFile() {
        return Path.of(System.getProperty(
            "dashboard.env.file", "C:\\Users\\ridva\\Desktop\\TestAutomation\\.env"))
            .toAbsolutePath().normalize();
    }

    private static boolean sensitiveEnvironmentKey(String key) {
        return key.matches("(?i).*(PASSWORD|SECRET|TOKEN|KEY|TOTP|CONNECTION_STRING|PRIVATE|CREDENTIAL).*?");
    }

    private static String maskEnvironmentValue(String value) {
        if (value == null || value.isEmpty()) return "";
        if (value.length() <= 6) return "***MASKED***";
        return value.substring(0, 3) + "***MASKED***" + value.substring(value.length() - 3);
    }

    private static boolean maskedEnvironmentValue(String value) {
        return value != null && value.contains("***MASKED***");
    }

    private static LinkedHashMap<String, String> parseEnvironment(Path file) throws IOException {
        LinkedHashMap<String, String> values = new LinkedHashMap<>();
        if (!Files.isRegularFile(file)) return values;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) continue;
            int separator = trimmed.indexOf('=');
            if (separator <= 0) continue;
            values.put(trimmed.substring(0, separator).trim(), trimmed.substring(separator + 1));
        }
        return values;
    }

    private static void readEnvironment(HttpExchange exchange) throws IOException {
        LinkedHashMap<String, String> values = parseEnvironment(environmentFile());
        StringBuilder json = new StringBuilder("{\"values\":{");
        int index = 0;
        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (index++ > 0) json.append(',');
            String value = sensitiveEnvironmentKey(entry.getKey())
                ? maskEnvironmentValue(entry.getValue()) : entry.getValue();
            json.append('"').append(escape(entry.getKey())).append("\":\"")
                .append(escape(value)).append('"');
        }
        json.append("},\"count\":").append(values.size()).append('}');
        sendJson(exchange, 200, json.toString());
    }

    private static void saveEnvironment(HttpExchange exchange) throws IOException {
        Path file = environmentFile();
        LinkedHashMap<String, String> existing = parseEnvironment(file);
        LinkedHashMap<String, String> submitted = jsonObjectValues(readBody(exchange), "values");
        if (submitted.isEmpty()) throw new IllegalArgumentException("Kaydedilecek .env değeri bulunamadı.");
        int updated = 0;
        for (Map.Entry<String, String> entry : submitted.entrySet()) {
            String key = entry.getKey().trim();
            if (!key.matches("[A-Za-z_][A-Za-z0-9_]*")) {
                throw new IllegalArgumentException("Geçersiz .env anahtarı: " + key);
            }
            String value = entry.getValue();
            if (maskedEnvironmentValue(value) && existing.containsKey(key)) continue;
            existing.put(key, value.replace("\r", "").replace("\n", ""));
            updated++;
        }
        Files.createDirectories(file.getParent());
        StringBuilder output = new StringBuilder("# Gitsec Selenium Test Automation - Çevre Değişkenleri\n");
        existing.forEach((key, value) -> output.append(key).append('=').append(value).append('\n'));
        Files.writeString(file, output.toString(), StandardCharsets.UTF_8);
        sendJson(exchange, 200, "{\"saved\":true,\"updated\":" + updated + "}");
    }

    private static void revealEnvironmentValue(HttpExchange exchange) throws IOException {
        String key = requiredJsonValue(readBody(exchange), "key").trim();
        if (!key.matches("[A-Za-z_][A-Za-z0-9_]*")) {
            throw new IllegalArgumentException("Geçersiz .env anahtarı.");
        }
        LinkedHashMap<String, String> values = parseEnvironment(environmentFile());
        if (!values.containsKey(key)) throw new IllegalArgumentException(".env anahtarı bulunamadı: " + key);
        exchange.getResponseHeaders().set("Cache-Control", "no-store, no-cache, must-revalidate");
        sendJson(exchange, 200, "{\"key\":\"" + escape(key) + "\",\"value\":\""
            + escape(values.get(key)) + "\"}");
    }

    private static LinkedHashMap<String, String> jsonObjectValues(String json, String objectKey) {
        LinkedHashMap<String, String> values = new LinkedHashMap<>();
        Matcher object = Pattern.compile("\\\"" + Pattern.quote(objectKey)
            + "\\\"\\s*:\\s*\\{([\\s\\S]*?)\\}").matcher(json == null ? "" : json);
        if (!object.find()) return values;
        Matcher pairs = Pattern.compile("\\\"((?:\\\\.|[^\\\"])*)\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"")
            .matcher(object.group(1));
        while (pairs.find()) values.put(unescape(pairs.group(1)), unescape(pairs.group(2)));
        return values;
    }

    private static void appendEnvironmentOptions(Map<String, String> environment, String key, String options) {
        environment.merge(key, options, (existing, added) -> existing.isBlank() ? added : existing + " " + added);
    }

    private static ModeTarget selectMode(SuiteTarget suite, String mode) {
        return switch (mode) {
            case "happy" -> suite.happy();
            case "edge" -> suite.edge();
            case "all" -> suite.all();
            default -> throw new IllegalArgumentException("Geçersiz çalışma modu: " + mode);
        };
    }

    private static void streamProcess(Process process, String runId, String cardId) {
        try (InputStream input = process.getInputStream();
             ByteArrayOutputStream lineBuffer = new ByteArrayOutputStream(512)) {
            int next;
            while ((next = input.read()) != -1) {
                if (next == '\n') {
                    appendProcessLine(lineBuffer, runId, cardId);
                } else if (next != '\r') {
                    lineBuffer.write(next);
                }
            }
            appendProcessLine(lineBuffer, runId, cardId);
            int exitCode = process.waitFor();
            finishRun(process, runId, cardId, exitCode, null);
        } catch (Exception exception) {
            finishRun(process, runId, cardId, -1, exception);
        }
    }

    private static void appendProcessLine(ByteArrayOutputStream lineBuffer, String runId, String cardId) {
        if (lineBuffer.size() == 0) return;
        byte[] bytes = lineBuffer.toByteArray();
        lineBuffer.reset();
        String line = new String(bytes, StandardCharsets.UTF_8);
        if (line.indexOf('\uFFFD') >= 0) {
            line = new String(bytes, Charset.forName("windows-1254"));
        }
        ParsedLog parsed = parseLog(line);
        if (parsed != null) appendLog(runId, cardId, parsed.level(), parsed.message());
    }

    private static synchronized void finishRun(Process process, String runId, String cardId,
                                               int exitCode, Exception failure) {
        if (activeRun == null || activeRun.process() != process || !activeRun.runId().equals(runId)) return;
        boolean stopped = activeRun.stopRequested();
        String state = stopped ? "stopped" : failure == null && exitCode == 0 ? "passed" : "failed";
        int finalExit = stopped ? 130 : exitCode;
        lastRun = new RunSnapshot(runId, cardId, activeRun.targetId(), activeRun.mode(),
            activeRun.targetName(), state, finalExit, activeRun.startedAt(), System.currentTimeMillis());
        activeRun = null;

        if (stopped) appendLog(runId, cardId, "stopped", "Test çalışması kullanıcı tarafından durduruldu.");
        else if (failure != null) appendLog(runId, cardId, "error", "Runner hatası: " + safeMessage(failure));
        else if (exitCode == 0) appendLog(runId, cardId, "success", "Test paketi başarıyla tamamlandı.");
        else appendLog(runId, cardId, "error", "Test paketi hata koduyla tamamlandı: " + exitCode);

        broadcastStatus();
        broadcast("done", runJson(lastRun));
    }

    private static synchronized void stopRun(HttpExchange exchange) throws IOException {
        if (activeRun == null || !activeRun.process().isAlive()) {
            sendJson(exchange, 409, jsonError("Şu anda çalışan test bulunmuyor."));
            return;
        }
        activeRun = activeRun.stopping();
        lastRun = new RunSnapshot(activeRun.runId(), activeRun.cardId(), activeRun.targetId(),
            activeRun.mode(), activeRun.targetName(), "stopping", null, activeRun.startedAt(), 0);
        appendLog(activeRun.runId(), activeRun.cardId(), "warning", "Durdurma isteği alındı; süreç ağacı kapatılıyor…");
        terminateTree(activeRun.process());
        broadcastStatus();
        sendJson(exchange, 202, "{\"stopping\":true}");
    }

    private static void terminateTree(Process process) {
        ProcessHandle handle = process.toHandle();
        handle.descendants().forEach(child -> {
            if (child.isAlive()) child.destroy();
        });
        handle.destroy();
        Thread.ofVirtual().start(() -> {
            try {
                Thread.sleep(2_000);
                handle.descendants().forEach(child -> { if (child.isAlive()) child.destroyForcibly(); });
                if (handle.isAlive()) handle.destroyForcibly();
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        });
    }

    private static void openEventStream(HttpExchange exchange) throws IOException {
        exchange.getResponseHeaders().set("Content-Type", "text/event-stream; charset=utf-8");
        exchange.getResponseHeaders().set("Cache-Control", "no-cache");
        exchange.getResponseHeaders().set("Connection", "keep-alive");
        exchange.sendResponseHeaders(200, 0);
        SSE_CLIENTS.add(exchange);
        writeEvent(exchange, "status", statusJson());
        for (LogEntry entry : LOGS) writeEvent(exchange, "log", logJson(entry));
    }

    private static void heartbeatLoop() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                Thread.sleep(15_000);
                broadcast("heartbeat", "{\"at\":" + System.currentTimeMillis() + "}");
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private static void appendLog(String runId, String cardId, String level, String message) {
        LogEntry entry = new LogEntry(runId, cardId, level, message, System.currentTimeMillis());
        LOGS.add(entry);
        while (LOGS.size() > MAX_LOGS) LOGS.remove(0);
        broadcast("log", logJson(entry));
    }

    private record ParsedLog(String level, String message) {}

    private static ParsedLog parseLog(String raw) {
        if (raw == null || raw.isBlank()) return null;
        if (raw.startsWith("GITSEC_EVENT|")) {
            String[] part = raw.split("\\|", 4);
            String type = part.length > 1 ? part[1] : "INFO";
            String title = part.length > 2 ? part[2] : "Test";
            String detail = part.length > 3 ? part[3] : "";
            return switch (type) {
                case "TEST_START" -> new ParsedLog("test", "Senaryo başladı: " + title);
                case "PASS" -> new ParsedLog("success", "Senaryo geçti: " + title + suffix(detail));
                case "FAIL" -> new ParsedLog("error", "Senaryo başarısız: " + title + suffix(detail));
                case "SKIP" -> new ParsedLog("warning", "Senaryo atlandı: " + title + suffix(detail));
                case "SUITE_START" -> new ParsedLog("run", "Test paketi hazırlanıyor: " + title);
                case "SUITE_END" -> new ParsedLog("info", "Test paketi tamamlandı: " + title);
                default -> new ParsedLog("info", title + suffix(detail));
            };
        }
        if (raw.startsWith("GITSEC_STEP|")) {
            String[] part = raw.split("\\|", 4);
            String type = part.length > 1 ? part[1] : "STEP_INFO";
            String title = part.length > 2 ? part[2] : "UI adımı";
            String detail = part.length > 3 ? part[3] : "";
            return switch (type) {
                case "STEP_PASS" -> new ParsedLog("step", "Adım tamamlandı: " + title + suffix(detail));
                case "STEP_FAIL" -> new ParsedLog("error", "Adım başarısız: " + title + suffix(detail));
                case "STEP_START" -> new ParsedLog("step", "Adım başladı: " + title);
                default -> new ParsedLog("info", title + suffix(detail));
            };
        }
        if (raw.contains("BUILD SUCCESS")) return new ParsedLog("success", "Maven çalışması başarıyla tamamlandı.");
        if (raw.contains("BUILD FAILURE")) return new ParsedLog("error", "Maven çalışması başarısız oldu.");
        if (raw.contains("Permission denied: connect")) return new ParsedLog("error",
            "Dış ağ bağlantısı çalışma ortamı tarafından engellendi. Maven bağımlılıkları yerel; GitSec API erişimi için dashboard'u kendi terminalinizden başlatın.");
        if (raw.matches(".*Tests run:.*(Failures|Errors|Skipped).*")) return new ParsedLog("summary", clean(raw));
        if (raw.startsWith("[ERROR]")) return new ParsedLog("error", clean(raw.substring(7)));
        if (raw.startsWith("[WARNING]")) return new ParsedLog("warning", clean(raw.substring(9)));
        return null;
    }

    private static String suffix(String detail) {
        return detail.isBlank() ? "" : " — " + clean(detail);
    }

    private static String clean(String text) {
        return text.replace('\r', ' ').replace('\n', ' ').trim();
    }

    private static synchronized void clearLogs(HttpExchange exchange) throws IOException {
        LOGS.clear();
        broadcast("clear", "{}");
        sendJson(exchange, 200, "{\"cleared\":true}");
    }

    private static void openAllure(HttpExchange exchange) throws IOException {
        String runId = lastRun.runId().isBlank() ? "allure" : lastRun.runId();
        String cardId = lastRun.cardId().isBlank() ? "suite-all" : lastRun.cardId();
        appendLog(runId, cardId, "info", "Allure raporu yerel test sonuçlarından hazırlanıyor…");
        ProcessBuilder builder = new ProcessBuilder(
            "cmd.exe", "/d", "/s", "/c", "mvnw.cmd", "-o",
            "-Dmaven.repo.local=" + LOCAL_MAVEN_REPOSITORY.toAbsolutePath().normalize(),
            "allure:report");
        builder.directory(Path.of(System.getProperty("user.dir")).toFile());
        builder.redirectErrorStream(true);
        Process process = builder.start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        try {
            int exitCode = process.waitFor();
            Path report = Path.of(System.getProperty("user.dir"), "target", "site", "allure-maven-plugin", "index.html");
            if (exitCode != 0 || !Files.isRegularFile(report)) {
                appendLog(runId, cardId, "error", "Allure raporu üretilemedi. Maven exit code: " + exitCode);
                sendJson(exchange, 500, jsonError("Allure raporu üretilemedi. Önce en az bir test çalıştırın."));
                return;
            }
            appendLog(runId, cardId, "success", "Allure raporu hazır: target/site/allure-maven-plugin/index.html");
            sendJson(exchange, 200, "{\"ready\":true,\"url\":\"/allure-report/index.html\",\"path\":\"target/site/allure-maven-plugin/index.html\"}");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Allure report generation interrupted", exception);
        }
    }

    private static void serveAllureReport(HttpExchange exchange, String relative) throws IOException {
        String fileName = relative.isBlank() ? "index.html" : relative;
        Path root = Path.of(System.getProperty("user.dir"), "target", "site", "allure-maven-plugin").normalize();
        Path file = root.resolve(fileName).normalize();
        if (!file.startsWith(root) || !Files.isRegularFile(file)) {
            sendJson(exchange, 404, jsonError("Allure rapor dosyası bulunamadı"));
            return;
        }
        exchange.getResponseHeaders().set("Content-Security-Policy",
            "default-src 'self' 'unsafe-inline' 'unsafe-eval' data: blob:");
        exchange.getResponseHeaders().set("Content-Type", contentType(file));
        byte[] body = Files.readAllBytes(file);
        exchange.sendResponseHeaders(200, body.length);
        try (OutputStream output = exchange.getResponseBody()) { output.write(body); }
    }

    private static String contentType(Path file) {
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".html")) return "text/html; charset=utf-8";
        if (name.endsWith(".css")) return "text/css; charset=utf-8";
        if (name.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (name.endsWith(".json")) return "application/json; charset=utf-8";
        if (name.endsWith(".svg")) return "image/svg+xml";
        if (name.endsWith(".png")) return "image/png";
        if (name.endsWith(".woff2")) return "font/woff2";
        return "application/octet-stream";
    }

    private static synchronized String statusJson() {
        RunSnapshot current = activeRun == null ? lastRun : new RunSnapshot(
            activeRun.runId(), activeRun.cardId(), activeRun.targetId(), activeRun.mode(),
            activeRun.targetName(), activeRun.stopRequested() ? "stopping" : "running", null,
            activeRun.startedAt(), 0);
        return "{\"running\":" + (activeRun != null && activeRun.process().isAlive())
            + ",\"run\":" + runJson(current) + ",\"logCount\":" + LOGS.size() + "}";
    }

    private static String runJson(RunSnapshot run) {
        return "{\"runId\":\"" + escape(run.runId()) + "\",\"cardId\":\"" + escape(run.cardId())
            + "\",\"targetId\":\"" + escape(run.targetId()) + "\",\"mode\":\"" + escape(run.mode())
            + "\",\"targetName\":\"" + escape(run.targetName()) + "\",\"state\":\"" + run.state()
            + "\",\"exitCode\":" + (run.exitCode() == null ? "null" : run.exitCode())
            + ",\"startedAt\":" + run.startedAt() + ",\"finishedAt\":" + run.finishedAt() + "}";
    }

    private static String catalogJson() {
        StringBuilder json = new StringBuilder("{\"targets\":[");
        boolean first = true;
        for (Map.Entry<String, SuiteTarget> entry : TARGETS.entrySet()) {
            if (!first) json.append(',');
            first = false;
            SuiteTarget suite = entry.getValue();
            json.append("{\"id\":\"").append(entry.getKey()).append("\",\"name\":\"")
                .append(escape(suite.name())).append("\",\"description\":\"").append(escape(suite.description()))
                .append("\",\"category\":\"").append(suite.category()).append("\",\"icon\":\"")
                .append(suite.icon()).append("\",\"modes\":{")
                .append(modeJson("happy", suite.happy())).append(',')
                .append(modeJson("edge", suite.edge())).append(',')
                .append(modeJson("all", suite.all())).append("}}");
        }
        return json.append("],\"scenarioSourceCount\":132,\"verifiedCount\":9,\"coverageNote\":\"")
            .append(escape("9 senaryo kaynak aksiyon/assertion karşılaştırması ve canlı koşum kanıtıyla verified; kalan 123 senaryo denetim bekliyor."))
            .append("\"}").toString();
    }

    private static String modeJson(String key, ModeTarget mode) {
        return "\"" + key + "\":{\"label\":\"" + escape(mode.label())
            + "\",\"description\":\"" + escape(mode.description())
            + "\",\"command\":\"" + escape(commandPreview(mode)) + "\"}";
    }

    private static String commandPreview(ModeTarget mode) {
        StringBuilder command = new StringBuilder(".\\mvnw.cmd -o \"")
            .append("-Dmaven.repo.local=").append(LOCAL_MAVEN_REPOSITORY.toAbsolutePath().normalize())
            .append("\" test -DRUN_EXTERNAL=true -Dheadless=true -Dsurefire.useFile=false ")
            .append("\"-Denv.file=C:\\Users\\ridva\\Desktop\\TestAutomation\\.env\"");
        for (String argument : mode.arguments()) command.append(" \"").append(argument).append('"');
        return command.toString();
    }

    private static Map<String, SuiteTarget> targets() {
        Map<String, SuiteTarget> map = new LinkedHashMap<>();
        map.put("auth-login", suite("Giriş E2E", "Gerçek giriş formunu, geçerli kullanıcı yönlendirmesini ve güvenli oturum başlangıcını doğrular.", "auth", "shield",
            tests("Happy Path", "Geçerli kullanıcıyla giriş ve dashboard yönlendirmesini doğrular.", "LoginUiTest"), tests("Edge Case", "Boş alan, hatalı parola, 429/500 ve ağ cevaplarını sınar.", "LoginFailureUiTest")));
        map.put("auth-register", suite("Kayıt E2E", "Dinamik kullanıcı kaydı, hesap aktivasyonu ve kayıt sonrası giriş davranışlarını doğrular.", "auth", "shield",
            tests("Happy Path", "Kayıt, aktivasyon ve yeni kullanıcıyla giriş akışını doğrular.", "RegistrationHappyPathTest,RegistrationActivationAndLoginUiTest"), tests("Edge Case", "Form validasyonu, backend hatası ve mükerrer kayıt davranışını sınar.", "RegisterValidationUiTest,RegisterFailureUiTest,DuplicateRegistrationUiTest")));
        map.put("auth-login-mocked", suite("Giriş E2E — Mocked UI", "Backend cevapları kontrollü taklit edilerek giriş arayüzünün deterministik davranışını doğrular.", "auth", "shield",
            tests("Happy Path", "Başarılı mocked giriş cevabının UI sonucunu doğrular.", "LoginMockedUiTest"), tests("Edge Case", "Mocked hata cevapları ve session güvenliğini sınar.", "LoginFailureUiTest,AuthenticatedSessionUiTest")));
        map.put("auth-api-smoke", suite("Giriş Servisi API Smoke", "Tarayıcı arayüzünden bağımsız olarak giriş servisinin temel sözleşmesini doğrular.", "auth", "pulse",
            tests("Happy Path", "Geçerli giriş API cevabı ve token sözleşmesini doğrular.", "LoginApiTest"), tests("Edge Case", "Geçersiz kimlik bilgisi ve hata durumlarını doğrular.", "LoginApiTest")));
        map.put("auth-forgot", suite("Şifremi Unuttum", "Şifre sıfırlama formu, backend isteği ve e-posta teslimi davranışlarını doğrular.", "auth", "shield",
            tests("Happy Path", "Geçerli e-posta ile sıfırlama isteği ve mail akışını doğrular.", "ForgotPasswordUiTest"), tests("Edge Case", "Boş/geçersiz e-posta ile servis hata durumlarını sınar.", "ForgotPasswordUiTest")));
        map.put("global-layout", suite("Ortak Arayüz & Navigasyon", "Sidebar, global arama, profil menüsü ve tema seçicisini kaynak global-layout kutusuyla aynı kapsamda doğrular.", "workspace", "layout",
            tests("Happy Path", "Sidebar açma-kapama, arama yazma/temizleme, profil menüsü ve tema seçeneklerini doğrular.", "GlobalLayoutUiTest"),
            tests("Edge Case", "Aynı ortak arayüzün mobil ve tablet görünümündeki kararlılığını kontrol eder.", "ResponsiveLayoutUiTest")));
        map.put("dashboard-ui", suite("Dashboard Arayüzü & Butonlar", "Lisans aksiyonu, rehber turu, görev widget'ları, View All bağlantıları ve son aktiviteleri doğrular.", "workspace", "layout",
            tests("Happy Path", "Dashboard üzerindeki lisans, tur, aktif/tamamlanan görev ve aktivite kontrollerini çalıştırır.", "DashboardWidgetsUiTest"),
            tests("Edge Case", "Dashboard navigasyonu ve temel header/sidebar görünürlüğünü sınar.", "DashboardLayoutUiTest")));
        map.put("workspace-settings", suite("Workspace & Üye Yönetimi", "Workspace menüsü, genel ayarlar, üyeler, repository üyeliği, değiştirme ve yetki kurallarını doğrular.", "workspace", "layout",
            tests("Happy Path", "Workspace ayarları ve workspace değiştirici navigasyonunu doğrular.", "WorkspaceSettingsUiTest,WorkspaceSwitcherUiTest"),
            tests("Edge Case", "Rol, izin ve geçersiz üye/repository işlemlerini sınar.", "WorkspaceRoleUiTest")));
        map.put("github-connect", suite("GitHub Bağlantısı", "GitHub hesabının GitSec'e eklenmesi ve provider bağlantı ekranının erişilebilirliğini doğrular.", "repository", "branch",
            tests("Happy Path", "GitHub provider yapılandırma ve bağlantı görünümünü kontrol eder.", "GitHubProviderUiTest#githubProviderConnectionAndOAuthFlowVerification"),
            tests("Edge Case", "OAuth popup, iptal ve hızlı tıklama dayanıklılığını sınar.", "GitHubProviderUiTest#githubProviderConnectionSpamClickVerification,GitHubProviderUiTest#githubProviderOAuthDismissVerification")));

        map.put("bitbucket-connect", suite("Bitbucket Bağlantısı", "Bitbucket/Atlassian sağlayıcısının eklenmesi ve bağlantı sonrası repository yönetimini doğrular.", "repository", "branch",
            tests("Happy Path", "Bitbucket provider yapılandırma ve bağlantı görünümünü kontrol eder.", "BitbucketProviderUiTest#bitbucketProviderConnectionAndOAuthFlowVerification"),
            tests("Edge Case", "OAuth popup, iptal ve kapatma kısıtlarını kontrol eder.", "BitbucketProviderUiTest#bitbucketModalCancelAndDismissVerification,BitbucketProviderUiTest#bitbucketOAuthDismissVerification")));


        map.put("repository-include", suite("Depo Dahil Etme", "Seçilen GitHub veya Bitbucket depolarının yedekleme kapsamına alınmasını doğrular.", "repository", "branch",
            tests("Happy Path", "Tek depo veya görünür listedeki depolar için include seçimini doğrular.", "RepositoryFilterUiTest"),
            tests("Edge Case", "Sayfalar arası seçim, limit ve hızlı provider geçişlerini sınar.", "RepositoriesEdgeCasesUiTest")));
        map.put("repository-exclude", suite("Depo Hariç Tutma", "GitHub veya Bitbucket depolarının arama ve seçim yoluyla yedekleme dışında bırakılmasını doğrular.", "repository", "branch",
            tests("Happy Path", "Repository seçim anahtarının include/exclude durumunu doğrular.", "RepositoryFilterUiTest"),
            tests("Edge Case", "Toplu seçim, provider değişimi ve geri alma davranışını sınar.", "RepositoriesEdgeCasesUiTest")));
        map.put("repository-backup", suite("Depo Yedekleme", "Seçilen provider için manuel yedekleme tetikleme ve işlem dayanıklılığını doğrular.", "repository", "database",
            tests("Happy Path", "Bağlı repository listesini ve yedekleme başlangıç yolunu doğrular.", "RepositoryListUiTest"),
            tests("Edge Case", "Tekrarlı tetikleme, API hatası ve lisans sınırı davranışını sınar.", "RepositoriesEdgeCasesUiTest")));
        map.put("repositories-ui", suite("Depo Arayüzü & Butonlar", "Liste/grid görünümü, arama, filtre, tablo aksiyonları, sayfalama ve yeni provider ekranını doğrular.", "repository", "branch",
            tests("Happy Path", "Repository sayfasındaki tüm temel kontrol ve navigasyonları doğrular.", "RepositoriesUiTest,RepositoryListUiTest"),
            tests("Edge Case", "Filtre ve repository seçim sınırlarını doğrular.", "RepositoryFilterUiTest,RepositoriesEdgeCasesUiTest")));
        map.put("storage-provider", suite("Depolama Sağlayıcı Bağlantısı", "Depolama sağlayıcısı seçimi, bağlantı formu ve bağlı storage durumunu doğrular.", "storage", "database",
            tests("Happy Path", "Provider kartı, yapılandırma ve bağlı storage görünümünü doğrular.", "StorageUiTest"), tests("Edge Case", "Boşluk, uzun veri, mükerrer provider, retry ve ağ hatalarını sınar.", "StorageValidationUiTest,StorageApiFailuresUiTest")));
        map.put("storage-ui", suite("Depolama Arayüzü & Butonlar", "Storage sidebar, provider kartları, form butonları, tablo ve filtre bileşenlerini doğrular.", "storage", "database",
            tests("Happy Path", "Storage sayfasındaki navigasyon ve görünür kontrolleri doğrular.", "io.gitsec.tests.workspace.StorageUiTest"), tests("Edge Case", "Form ve API hata durumlarında arayüz dayanıklılığını sınar.", "StorageValidationUiTest,StorageApiFailuresUiTest")));
        map.put("scheduler", suite("Zamanlayıcı Oluşturma", "Daily, weekly, monthly ve cron zamanlayıcı oluşturma/doğrulama akışları.", "scheduler", "clock",
            tests("Happy Path", "Daily, Weekly, Monthly ve Cron planlarını geçerli verilerle oluşturur; listeleme ve ekran gezinmesini doğrular.", "SchedulersUiTest,SchedulerUiTest"),
            tests("Edge Case", "Boş veya kırpılması gereken adları, mükerrer planı, eksik gün seçimini, özel karakteri ve geçersiz Cron ifadesini sınar.", "SchedulersValidationUiTest")));
        map.put("restore", suite("Geri Yükleme", "Tamamlanmış bir yedekten restore sihirbazını, adımları ve kullanıcı yönlendirmelerini doğrular.", "scheduler", "database",
            tests("Happy Path", "Yedek durumu ve geçerli geri yükleme seçeneklerini doğrular.", "BackupRestoreUiTest"),
            tests("Edge Case", "Ad validasyonu, çakışma ve sihirbaz geri/ileri sınırlarını doğrular.", "RestoreValidationUiTest")));
        map.put("scheduler-ui", suite("Zamanlayıcı Arayüzü & Butonlar", "Scheduler sayfası, ekleme modalı, sıklık kontrolleri, switchler ve tablo bileşenlerini doğrular.", "scheduler", "clock",
            tests("Happy Path", "Sayfa butonları, modal ve dinamik sıklık formlarını doğrular.", "SchedulersUiTest"),
            tests("Edge Case", "Form başlangıç durumları ve geçersiz sıklık girişlerini sınar.", "SchedulersValidationUiTest")));
        map.put("restore-ui", suite("Geri Yükleme Arayüzü & Butonlar", "Restore geçmiş tablosu ile Start a Restore modalındaki aksiyonları doğrular.", "scheduler", "database",
            tests("Happy Path", "Restore sayfası, modal, tablo, arama ve sayfalamayı doğrular.", "RestoreUiTest"),
            tests("Edge Case", "Eksik seçim ve mükerrer restore çakışmalarını sınar.", "RestoreValidationUiTest")));
        map.put("backups-ui", suite("Yedek Listesi & Butonlar", "Backup Snapshots yenileme, görünüm filtreleri, tablo, silme modalı ve sayfalamayı doğrular.", "scheduler", "database",
            tests("Happy Path", "Yedek durumunu, restore seçeneklerini ve liste bileşenlerini doğrular.", "BackupRestoreUiTest"),
            tests("Edge Case", "Boş liste, silme koruması ve API hata dayanıklılığını sınar.", "StorageApiFailuresUiTest")));
        map.put("activity-log", suite("Aktivite & Denetim Günlükleri", "Aktivite listesi, durum filtreleri, detay paneli, sayfalama ve artifact akışını doğrular.", "audit", "pulse",
            tests("Happy Path", "Audit keşfi, aktivite detayları ve artifact indirmeyi doğrular.", "AuditDiscoveryUiTest,ActivityLogsUiTest,ArtifactDownloadUiTest"), tests("Edge Case", "Boş kayıt, UTF-8 ve hızlı etkileşim durumlarını sınar.", "AuditFullFlowUiTest")));
        map.put("full-flow-auditor", suite("Toplu Entegrasyon Akışı", "Provider, repository, backup ve audit zincirinin uçtan uca izlenebilirliğini doğrular.", "audit", "pulse",
            tests("Happy Path", "Audit zincirinin temel bütünleşik yolunu doğrular.", "AuditFullFlowUiTest"), tests("Edge Case", "Eksik aktivite eşlemesi ve gecikmeli cevapları sınar.", "AuditFullFlowUiTest")));
        map.put("activity-ui", suite("Aktivite Paneli Arayüzü", "Aktivite panelindeki filtre, detay, boş durum ve kullanıcı etkileşimlerini doğrular.", "audit", "pulse",
            tests("Happy Path", "Durum filtresi ve detay görünümünü doğrular.", "ActivityLogUiTest"), tests("Edge Case", "Boş durum ve detay aç/kapat dayanıklılığını sınar.", "ActivityLogUiTest")));
        map.put("license-change", suite("Gerçek Lisans Değiştirme", "Plan görünümü ve gerçek lisans değiştirme akışını açık koruma kurallarıyla doğrular.", "billing", "card",
            tests("Happy Path", "Güvenli lisans değişikliği ve abonelik görünümünü doğrular.", "LicenseChangeUiTest,SubscriptionBillingUiTest"), tests("Edge Case", "Kota, iptal/onay ve ödeme çatışması korumalarını sınar.", "PaymentAndMockedEdgeCasesUiTest,DestructiveOperationUiTest")));
        map.put("system", suite("Sistem Edge Case", "Yetkisiz workspace, token yenileme, yarış koşulları ve genel güvenlik sınırları.", "system", "alert",
            tests("Happy Path", "Ortam sözleşmesini, uygulama erişilebilirliğini ve desteklenen tarayıcı matrisini doğrular.", "DashboardAvailabilityTest,BrowserMatrixTest"),
            tests("Edge Case", "Yetkisiz workspace, token yenileme yarışı, kesintili ağ toparlanması ve paralel framework güvenliğini sınar.", "SystemEdgeCasesUiTest,FrameworkMaturityTest,ParallelExecutionTest")));

        ModeTarget full = new ModeTarget("Tüm Testler", "Projede keşfedilen tüm TestNG testlerini çalıştırır.", List.of());
        map.put("all", new SuiteTarget("Tüm Otomasyon", "Tüm test paketlerini tek koşumda çalıştırır.", "all", "spark", full, full, full));
        return Map.copyOf(map);
    }

    private static SuiteTarget suite(String name, String description, String category, String icon,
                                     ModeTarget happy, ModeTarget edge) {
        List<String> allArgs = new ArrayList<>(happy.arguments());
        if (!edge.arguments().isEmpty()) {
            String happyTests = happy.arguments().getFirst().substring("-Dtest=".length());
            String edgeTests = edge.arguments().getFirst().substring("-Dtest=".length());
            allArgs = List.of("-Dtest=" + happyTests + "," + edgeTests);
        }
        ModeTarget all = new ModeTarget("Tümü", "Happy Path ve Edge Case testlerini birlikte çalıştırır.", allArgs);
        return new SuiteTarget(name, description, category, icon, happy, edge, all);
    }

    private static ModeTarget tests(String label, String description, String testClasses) {
        return new ModeTarget(label, description, List.of("-Dtest=" + testClasses));
    }

    private static void addSecurityHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        exchange.getResponseHeaders().set("X-Frame-Options", "DENY");
        exchange.getResponseHeaders().set("Referrer-Policy", "no-referrer");
        exchange.getResponseHeaders().set("Content-Security-Policy",
            "default-src 'self'; style-src 'self' 'unsafe-inline'; script-src 'self' 'unsafe-inline'; connect-src 'self'");
    }

    private static void broadcastStatus() { broadcast("status", statusJson()); }

    private static void broadcast(String event, String data) {
        List<HttpExchange> dead = new ArrayList<>();
        for (HttpExchange client : SSE_CLIENTS) {
            try { writeEvent(client, event, data); }
            catch (Exception exception) { dead.add(client); }
        }
        SSE_CLIENTS.removeAll(dead);
    }

    private static void writeEvent(HttpExchange exchange, String event, String data) throws IOException {
        byte[] bytes = ("event: " + event + "\ndata: " + data + "\n\n").getBytes(StandardCharsets.UTF_8);
        OutputStream output = exchange.getResponseBody();
        output.write(bytes);
        output.flush();
    }

    private static String logJson(LogEntry entry) {
        return "{\"runId\":\"" + escape(entry.runId()) + "\",\"cardId\":\"" + escape(entry.cardId())
            + "\",\"level\":\"" + entry.level() + "\",\"message\":\"" + escape(entry.message())
            + "\",\"timestamp\":" + entry.timestamp() + "}";
    }

    private static String readBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static String requiredJsonValue(String json, String key) {
        String value = jsonValue(json, key);
        if (value.isBlank()) throw new IllegalArgumentException("Zorunlu alan eksik: " + key);
        return value;
    }

    private static String jsonValue(String json, String key) {
        String source = json == null ? "" : json;
        Matcher matcher = Pattern.compile("\\\"" + Pattern.quote(key) + "\\\"\\s*:\\s*\\\"((?:\\\\.|[^\\\"])*)\\\"")
            .matcher(source);
        if (matcher.find()) return unescape(matcher.group(1));
        Matcher literal = Pattern.compile("\\\"" + Pattern.quote(key)
            + "\\\"\\s*:\\s*(true|false|null|-?\\d+(?:\\.\\d+)?)", Pattern.CASE_INSENSITIVE)
            .matcher(source);
        if (!literal.find() || "null".equalsIgnoreCase(literal.group(1))) return "";
        return literal.group(1);
    }

    private static String unescape(String value) {
        return value.replace("\\\"", "\"").replace("\\\\", "\\")
            .replace("\\n", "\n").replace("\\r", "\r").replace("\\t", "\t");
    }

    private static void serveResource(HttpExchange exchange, String path, String contentType) throws IOException {
        try (var input = AutomationDashboardServer.class.getResourceAsStream(path)) {
            if (input == null) { sendJson(exchange, 404, jsonError("Arayüz kaynağı bulunamadı")); return; }
            byte[] bytes = input.readAllBytes();
            exchange.getResponseHeaders().set("Content-Type", contentType);
            exchange.getResponseHeaders().set("Cache-Control", "no-store, no-cache, must-revalidate");
            exchange.sendResponseHeaders(200, bytes.length);
            try (OutputStream output = exchange.getResponseBody()) { output.write(bytes); }
        }
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) { output.write(bytes); }
    }

    private static String jsonError(String message) { return "{\"error\":\"" + escape(message) + "\"}"; }
    private static String safeMessage(Exception exception) {
        return exception.getMessage() == null ? exception.getClass().getSimpleName() : exception.getMessage();
    }
    private static String escape(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\").replace("\"", "\\\"")
            .replace("\r", "\\r").replace("\n", "\\n").replace("\t", "\\t");
    }
}
