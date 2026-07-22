package io.gitsec.tests.authentication;

import io.gitsec.automation.reporting.UiTestLifecycle;
import io.gitsec.automation.ui.RegisterPage;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import org.testng.annotations.Test;

@Epic("Authentication")
@Feature("Registration validation")
public final class RegisterValidationUiTest extends UiTestLifecycle {
    @Test(groups = {"smoke", "ui", "validation"})
    public void emptyRegistrationIsRejected() {
        new RegisterPage().openPage().shouldRejectEmptyForm();
    }

    @Test(groups = {"smoke", "ui", "validation"})
    public void invalidEmailIsRejected() {
        new RegisterPage().openPage().fill("Edge", "Tester", "invalidemail", "ValidPassword123!")
            .forceSubmit().shouldRejectInvalidEmail();
    }

    @Test(groups = {"critical", "ui", "validation"})
    public void uncheckedConsentsPreventRegistration() {
        new RegisterPage().openPage().fill("Edge", "Tester", "edge-test-auth@gitsec.io", "ValidPassword123!")
            .shouldNotAllowSubmissionWithoutConsents();
    }

    @Test(groups = {"ui", "validation"})
    public void boundaryValuesAreRejected() {
        new RegisterPage().openPage().fill("a".repeat(250), "Tester", "a".repeat(200) + "@example.com", "123")
            .forceSubmit().shouldRejectBoundaryValues();
    }
}
