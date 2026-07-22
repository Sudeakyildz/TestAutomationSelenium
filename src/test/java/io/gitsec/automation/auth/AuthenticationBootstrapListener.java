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
            event("SETUP_SKIP", "Global authentication hazırlığı atlandı",
                "SKIP_GLOBAL_SETUP=true; seçili testler kendi oturum gereksinimini yönetecek");
            return;
        }
        boolean authenticationRequired = suite.getAllMethods().stream()
            .map(ITestNGMethod::getRealClass)
            .anyMatch(AuthenticationBootstrapListener::requiresAuthentication);
        if (!authenticationRequired) {
            event("SETUP_SKIP", "Global authentication hazırlığı gerekmiyor",
                "Seçili pakette yalnızca oturumsuz testler bulunuyor");
            return;
        }
        event("SETUP_START", "Global authentication hazırlanıyor",
            "Oturum isteyen testler için kullanıcı ve workspace bilgileri doğrulanıyor");
        new SessionManager(environment).getOrCreate();
        event("SETUP_PASS", "Global authentication hazır",
            "Oturum güvenli önbelleğe alındı; gizli bilgiler loglanmadı");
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
