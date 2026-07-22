package io.gitsec.tests.authentication;

import io.gitsec.automation.auth.AuthApi;
import io.gitsec.automation.config.TestEnvironment;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.restassured.response.Response;
import org.testng.SkipException;
import org.testng.annotations.Test;

import static io.restassured.module.jsv.JsonSchemaValidator.matchesJsonSchemaInClasspath;
import static org.assertj.core.api.Assertions.assertThat;

@Epic("Authentication")
@Feature("Login API")
public final class LoginApiTest {
    private final TestEnvironment environment = TestEnvironment.current();

    @Test(groups = {"smoke", "critical", "api", "external"})
    public void validCredentialsReturnTokenAndAllowWorkspaceAccess() {
        requireExternalExecution();
        AuthApi auth = new AuthApi(environment);

        Response signIn = auth.signIn(environment.applicationEmail(), environment.applicationPassword());
        signIn.then().statusCode(200).body(matchesJsonSchemaInClasspath("schemas/sign-in-success.json"));

        String token = signIn.jsonPath().getString("data.token");
        assertThat(token).as("access token").isNotBlank();
        assertThat(signIn.jsonPath().getString("data.email")).isEqualTo(environment.applicationEmail());

        auth.workspaces(token).then().statusCode(200);
        assertThat(auth.storagePolicies(token).statusCode()).isBetween(200, 499);
    }

    private void requireExternalExecution() {
        if (!environment.runExternal()) {
            throw new SkipException("Set RUN_EXTERNAL=true to execute real API integration tests.");
        }
    }
}

