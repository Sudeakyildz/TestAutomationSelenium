package io.gitsec.tests.authentication;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.Test;

@Epic("Authentication")
@Feature("Reusable authenticated session")
public final class AuthenticatedSessionUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "ui", "external", "authenticated"})
    public void apiSessionCanOpenDashboardWithoutUiLogin() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute authenticated UI smoke tests.");
        }

        StepLogger.step("API üzerinden JWT kimlik doğrulama oturumu alınıyor");
        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        
        StepLogger.step("Oturum çerezleri ve Access Token tarayıcıya enjekte ediliyor");
        new BrowserSessionInjector(environment).apply(session);
        
        StepLogger.step("Korumalı Dashboard rotasına yönleniliyor & Workspace yüklemesi doğrulanıyor");
        new DashboardPage().shouldBeLoaded(session.workspaceId());
        
        StepLogger.pass("Dashboard başarıyla açıldı, API oturumu doğrulandı");
    }
}
