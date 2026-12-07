package org.acme.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

/**
 * Mismas pruebas que SaludoControllerTest, contra el controlador de hilos virtuales.
 * El resultado debe ser idéntico: solo cambia el tipo de hilo, no la lógica.
 */
@QuarkusTest
class SaludoHilosVirtualesControllerTest {

    @Test
    void creaYListaEnHilosVirtuales() {
        given()
          .contentType(ContentType.JSON)
          .body("{\"mensaje\": \"Desde un hilo virtual\", \"usuario\": \"andres\"}")
          .when().post("/api/saludos-virtuales")
          .then()
             .statusCode(201)
             .body("id", notNullValue())
             .body("mensaje", is("Desde un hilo virtual"));

        given()
          .when().get("/api/saludos-virtuales")
          .then()
             .statusCode(200)
             .body("mensaje", hasItem("Desde un hilo virtual"));
    }

    @Test
    void laValidacionTambienFunciona() {
        given()
          .contentType(ContentType.JSON)
          .body("{\"mensaje\": \"Sin usuario\"}")
          .when().post("/api/saludos-virtuales")
          .then()
             .statusCode(400);
    }
}
