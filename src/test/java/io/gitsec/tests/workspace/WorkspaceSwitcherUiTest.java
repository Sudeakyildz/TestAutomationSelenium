package io.gitsec.tests.workspace;

import io.gitsec.automation.auth.AuthenticatedSession;
import io.gitsec.automation.auth.BrowserSessionInjector;
import io.gitsec.automation.auth.SessionManager;
import io.gitsec.automation.config.TestEnvironment;
import io.gitsec.automation.reporting.StepLogger;
import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.DashboardPage;
import io.gitsec.automation.ui.WorkspaceSwitcherComponent;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.SkipException;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

@Epic("Workspace")
@Feature("Workspace Switcher Verification")
public final class WorkspaceSwitcherUiTest extends UiTestLifecycle {
    private final TestEnvironment environment = TestEnvironment.current();
    private WorkspaceSwitcherComponent switcherComponent;

    @BeforeMethod
    public void setupDashboardSession() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute workspace switcher UI tests.");
        }

        AuthenticatedSession session = new SessionManager(environment).getOrCreate();
        new BrowserSessionInjector(environment).apply(session);

        new DashboardPage().shouldBeLoaded(session.workspaceId());
        switcherComponent = new WorkspaceSwitcherComponent();
    }

    @Test(groups = {"smoke", "ui", "external", "workspace"}, description = "PW-132: Dashboard üzerinde workspace switcher açılmalı ve diğer workspace seçildiğinde yönlendirme yapılmalıdır")
    public void workspaceSwitcherNavigationVerification() {
        StepLogger.step("PW-132: Workspace switcher açılıyor ve yönlendirme doğrulanıyor");
        switcherComponent.verifyWorkspaceSwitcherNavigation();
        StepLogger.pass("PW-132: Workspace switcher yönlendirmesi başarıyla doğrulandı");
    }
}
