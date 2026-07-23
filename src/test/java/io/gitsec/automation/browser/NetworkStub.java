package io.gitsec.automation.browser;

import org.openqa.selenium.devtools.DevTools;
import org.openqa.selenium.devtools.HasDevTools;
import org.openqa.selenium.devtools.v150.fetch.Fetch;
import org.openqa.selenium.devtools.v150.fetch.model.HeaderEntry;
import org.openqa.selenium.devtools.v150.fetch.model.RequestPattern;
import org.openqa.selenium.devtools.v150.fetch.model.RequestStage;
import org.openqa.selenium.devtools.v150.network.model.ErrorReason;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

import static com.codeborne.selenide.WebDriverRunner.getWebDriver;

public final class NetworkStub implements AutoCloseable {
    private final DevTools devTools;
    private final AtomicInteger matchedPostCount;
    private boolean closed;

    private NetworkStub(DevTools devTools, AtomicInteger matchedPostCount) {
        this.devTools = devTools;
        this.matchedPostCount = matchedPostCount;
    }

    public static NetworkStub jsonPost(String urlPattern, int statusCode, String responseBody) {
        if (!(getWebDriver() instanceof HasDevTools browser)) {
            throw new IllegalStateException("Network stubbing requires a Chromium DevTools-capable driver");
        }

        DevTools devTools = browser.getDevTools();
        AtomicInteger matchedPostCount = new AtomicInteger();
        devTools.createSessionIfThereIsNotOne();
        // Match all URLs in DevTools, filter urlPattern in Java code for robust matching
        RequestPattern pattern = new RequestPattern(
            Optional.empty(), Optional.empty(), Optional.of(RequestStage.REQUEST));
        devTools.send(Fetch.enable(Optional.of(List.of(pattern)), Optional.of(false)));

        String cleanPattern = urlPattern.replace("*", "");
        String encodedBody = Base64.getEncoder()
            .encodeToString(responseBody.getBytes(StandardCharsets.UTF_8));
        devTools.addListener(Fetch.requestPaused(), paused -> {
            String url = paused.getRequest().getUrl();
            boolean isMatch = urlPattern.equals("*") || url.contains(cleanPattern);
            
            if (!isMatch || !"POST".equalsIgnoreCase(paused.getRequest().getMethod())) {
                devTools.send(Fetch.continueRequest(
                    paused.getRequestId(), Optional.empty(), Optional.empty(), Optional.empty(),
                    Optional.empty(), Optional.empty()));
                return;
            }

            matchedPostCount.incrementAndGet();
            devTools.send(Fetch.fulfillRequest(
                paused.getRequestId(),
                statusCode,
                Optional.of(List.of(new HeaderEntry("Content-Type", "application/json"))),
                Optional.empty(),
                Optional.of(encodedBody),
                Optional.empty()));
        });
        return new NetworkStub(devTools, matchedPostCount);
    }

    public static NetworkStub failPost(String urlPattern, ErrorReason reason) {
        if (!(getWebDriver() instanceof HasDevTools browser)) {
            throw new IllegalStateException("Network stubbing requires a Chromium DevTools-capable driver");
        }

        DevTools devTools = browser.getDevTools();
        AtomicInteger matchedPostCount = new AtomicInteger();
        devTools.createSessionIfThereIsNotOne();
        RequestPattern pattern = new RequestPattern(
            Optional.of(urlPattern), Optional.empty(), Optional.of(RequestStage.REQUEST));
        devTools.send(Fetch.enable(Optional.of(List.of(pattern)), Optional.of(false)));
        devTools.addListener(Fetch.requestPaused(), paused -> {
            if ("POST".equalsIgnoreCase(paused.getRequest().getMethod())) {
                matchedPostCount.incrementAndGet();
                devTools.send(Fetch.failRequest(paused.getRequestId(), reason));
            } else {
                devTools.send(Fetch.continueRequest(
                    paused.getRequestId(), Optional.empty(), Optional.empty(), Optional.empty(),
                    Optional.empty(), Optional.empty()));
            }
        });
        return new NetworkStub(devTools, matchedPostCount);
    }

    public int matchedPostCount() {
        return matchedPostCount.get();
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        try {
            devTools.send(Fetch.disable());
        } finally {
            devTools.clearListeners();
        }
    }
}
