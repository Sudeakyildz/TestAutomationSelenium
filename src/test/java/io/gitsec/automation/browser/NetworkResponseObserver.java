package io.gitsec.automation.browser;

import org.openqa.selenium.devtools.DevTools;
import org.openqa.selenium.devtools.HasDevTools;
import org.openqa.selenium.devtools.v150.network.Network;
import org.openqa.selenium.devtools.v150.network.model.RequestId;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

import static com.codeborne.selenide.WebDriverRunner.getWebDriver;
import static org.awaitility.Awaitility.await;

public final class NetworkResponseObserver implements AutoCloseable {
    private final DevTools devTools;
    private final String urlFragment;
    private final Set<RequestId> matchingRequests = ConcurrentHashMap.newKeySet();
    private final AtomicReference<ResponseEvidence> response = new AtomicReference<>();
    private boolean closed;

    private NetworkResponseObserver(DevTools devTools, String urlFragment) {
        this.devTools = devTools;
        this.urlFragment = urlFragment.toLowerCase();
    }

    public static NetworkResponseObserver postContaining(String urlFragment) {
        if (!(getWebDriver() instanceof HasDevTools browser)) {
            throw new IllegalStateException("Network observation requires a Chromium DevTools-capable driver");
        }
        DevTools tools = browser.getDevTools();
        tools.createSessionIfThereIsNotOne();
        NetworkResponseObserver observer = new NetworkResponseObserver(tools, urlFragment);
        tools.send(Network.enable(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty()));
        tools.addListener(Network.requestWillBeSent(), event -> {
            if ("POST".equalsIgnoreCase(event.getRequest().getMethod())
                && event.getRequest().getUrl().toLowerCase().contains(observer.urlFragment)) {
                observer.matchingRequests.add(event.getRequestId());
            }
        });
        tools.addListener(Network.responseReceived(), event -> {
            if (observer.matchingRequests.contains(event.getRequestId())) {
                observer.response.set(new ResponseEvidence(
                    event.getResponse().getUrl(), event.getResponse().getStatus()));
            }
        });
        return observer;
    }

    public ResponseEvidence awaitResponse(Duration timeout) {
        await().atMost(timeout).until(() -> response.get() != null);
        return response.get();
    }

    @Override
    public void close() {
        if (closed) return;
        closed = true;
        try {
            devTools.send(Network.disable());
        } finally {
            devTools.clearListeners();
        }
    }

    public record ResponseEvidence(String url, int statusCode) {}
}
