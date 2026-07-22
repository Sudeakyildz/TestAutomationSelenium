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
        var spec = RestAssured.given()
            .baseUri(environment.apiBaseUrl().toString())
            .redirects().follow(false);

        if (environment.basicAuthUser().isPresent() && environment.basicAuthPassword().isPresent()) {
            spec = spec.auth().preemptive().basic(
                environment.basicAuthUser().get(),
                environment.basicAuthPassword().get()
            );
        }

        return spec.when().get(path);
    }
}

