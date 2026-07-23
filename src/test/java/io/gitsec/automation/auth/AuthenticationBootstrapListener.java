package io.gitsec.automation.auth;

import io.gitsec.automation.config.TestEnvironment;
import org.testng.ISuite;
import org.testng.ISuiteListener;
import org.testng.ITestNGMethod;

import java.util.Set;

/** Playwright setup-project dependency semantics for TestNG. */
public final class AuthenticationBootstrapListener implements ISuiteListener {
    private static final Set<String> AUTHENTICATED_PACKAGES = Set.of(
        "audit", "billing", "providers", "repository", "scheduler", "storage", "workspace");
    private static final Set<String> AUTHENTICATED_CLASSES = Set.of(
        "io.gitsec.tests.authentication.AuthenticatedSessionUiTest",
        "io.gitsec.tests.authentication.LogoutUiTest",
        "io.gitsec.tests.foundation.SystemEdgeCasesUiTest");

    @Override
    public void onStart(ISuite suite) {
        TestEnvironment environment = TestEnvironment.current();
        if (environment.skipGlobalSetup()) {
            event("SETUP_SKIP", "Global authentication hazirigi atlandi",
                "SKIP_GLOBAL_SETUP=true; secili testler kendi oturum gereksinimini yonetecek");
            return;
        }
        boolean authenticationRequired = suite.getAllMethods().stream()
            .map(ITestNGMethod::getRealClass)
            .anyMatch(AuthenticationBootstrapListener::requiresAuthentication);
        if (!authenticationRequired) {
            event("SETUP_SKIP", "Global authentication hazirligi gerekmiyor",
                "Secili pakette yalnizca oturumsuz testler bulunuyor");
            return;
        }
        event("SETUP_START", "Global authentication hazirlaniyor",
            "Oturum isteyen testler icin kullanici ve workspace bilgileri dogrulaniyor");
        new SessionManager(environment).getOrCreate();
        event("SETUP_PASS", "Global authentication hazir",
            "Oturum guvenli onbellege alindi; gizli bilgiler loglanmadi");
    }

    static boolean requiresAuthentication(Class<?> testClass) {
        String name = testClass.getName();
        if (AUTHENTICATED_CLASSES.contains(name)) return true;
        String prefix = "io.gitsec.tests.";
        if (!name.startsWith(prefix)) return false;
        String remainder = name.substring(prefix.length());
        int separator = remainder.indexOf('.');
        return separator > 0 && AUTHENTICATED_PACKAGES.contains(remainder.substring(0, separator));
    }

    private static void event(String type, String title, String detail) {
        System.out.println("GITSEC_EVENT|" + type + "|" + title + "|" + detail);
    }
}
