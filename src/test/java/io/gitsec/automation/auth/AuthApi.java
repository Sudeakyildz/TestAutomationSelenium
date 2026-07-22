package io.gitsec.automation.auth;

import io.gitsec.automation.config.TestEnvironment;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

public final class AuthApi {
    private final TestEnvironment environment;

    public AuthApi(TestEnvironment environment) {
        this.environment = environment;
    }

    public Response signIn(String email, String password) {
        return given()
            .baseUri(environment.apiBaseUrl().toString())
            .contentType("application/json")
            .body(new SignInRequest(email, password))
        .when()
            .post("/auth/signin");
    }

    public Response workspaces(String token) {
        return authorized(token).get("/api/workspaces");
    }

    public Response storagePolicies(String token) {
        return authorized(token).get("/api/storage-policies/policies/check");
    }

    private io.restassured.specification.RequestSpecification authorized(String token) {
        return given()
            .baseUri(environment.apiBaseUrl().toString())
            .header("Authorization", "Bearer " + token)
            .accept("application/json");
    }
}

