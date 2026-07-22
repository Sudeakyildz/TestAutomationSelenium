package io.gitsec.automation.api;

import io.gitsec.automation.config.TestEnvironment;
import io.restassured.RestAssured;
import io.restassured.response.Response;

public final class GitSecApi {
    private final TestEnvironment environment;

    public GitSecApi(TestEnvironment environment) {
        this.environment = environment;
    }

    public Response get(String path) {
        return RestAssured.given()
            .baseUri(environment.apiBaseUrl().toString())
            .redirects().follow(false)
            .when()
            .get(path);
    }
}

