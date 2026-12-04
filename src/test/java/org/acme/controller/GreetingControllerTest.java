package org.acme.controller;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.CoreMatchers.is;
import static org.hamcrest.CoreMatchers.notNullValue;

@QuarkusTest
class GreetingControllerTest {

    @Test
    void testHelloEndpoint() {
        given()
          .when().get("/api/hello")
          .then()
             .statusCode(200)
             .body(is("Hola mundo"));
    }

    @Test
    void devuelveElTraceIdQueMandaElCliente() {
        given()
          .header("X-Trace-Id", "test-123")
          .when().get("/api/hello")
          .then()
             .statusCode(200)
             .header("X-Trace-Id", is("test-123"));
    }

    @Test
    void generaUnTraceIdSiNoLoMandan() {
        given()
          .when().get("/api/hello")
          .then()
             .statusCode(200)
             .header("X-Trace-Id", notNullValue());
    }
}
