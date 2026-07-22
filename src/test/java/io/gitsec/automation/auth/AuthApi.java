package io.gitsec.automation.auth;

import io.gitsec.automation.config.TestEnvironment;
import io.restassured.response.Response;

import static io.restassured.RestAssured.given;

public final class AuthApi {
    private final TestEnvironment environment;

    public AuthApi(TestEnvironment environment) {
        this.environment = environment;
    }

    private io.restassured.specification.RequestSpecification baseRequest() {
        var spec = given().baseUri(environment.apiBaseUrl().toString());
        if (environment.basicAuthUser().isPresent() && environment.basicAuthPassword().isPresent()) {
            spec = spec.auth().preemptive().basic(
                environment.basicAuthUser().get(),
                environment.basicAuthPassword().get()
            );
        }
        return spec;
    }

    public Response signIn(String email, String password) {
        Response response = null;
        for (int i = 0; i < 5; i++) {
            response = baseRequest()
                .contentType("application/json")
                .body(new SignInRequest(email, password))
            .when()
                .post("/auth/signin");
                
            if (response.statusCode() != 429) {
                break;
            }
            System.out.println("Rate limited (429) on sign-in API. Retrying in " + (3 + i * 3) + " seconds...");
            try {
                Thread.sleep((3 + i * 3) * 1000L);
            } catch (InterruptedException ignored) {}
        }
        return response;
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
