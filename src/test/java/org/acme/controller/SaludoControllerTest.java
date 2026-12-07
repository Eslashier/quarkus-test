package org.acme.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;

/**
 * Estas pruebas usan una base de datos TEMPORAL (Dev Services en Podman),
 * no la del compose. Hibernate crea las tablas desde cero (drop-and-create) al arrancar.
 */
@QuarkusTest
class SaludoControllerTest {

    @Test
    void creaUnSaludoYLoDevuelve() {
        given()
          .contentType(ContentType.JSON)
          .body("{\"mensaje\": \"Hola desde la prueba\", \"usuario\": \"andres\"}")
          .when().post("/api/saludos")
          .then()
             .statusCode(201)
             .body("id", notNullValue())
             .body("mensaje", is("Hola desde la prueba"))
             .body("usuario", is("andres"))
             .body("creadoEn", notNullValue());
    }

    @Test
    void listaLosSaludosGuardados() {
        given()
          .contentType(ContentType.JSON)
          .body("{\"mensaje\": \"Para listar\", \"usuario\": \"andres\"}")
          .when().post("/api/saludos")
          .then().statusCode(201);

        given()
          .when().get("/api/saludos")
          .then()
             .statusCode(200)
             .body("mensaje", hasItem("Para listar"));
    }

    @Test
    void sinUsuarioResponde400() {
        given()
          .contentType(ContentType.JSON)
          .body("{\"mensaje\": \"Sin usuario\"}")
          .when().post("/api/saludos")
          .then()
             .statusCode(400)
             .body(containsString("El usuario es obligatorio"));
    }

    @Test
    void usuarioDemasiadoLargoResponde400() {
        String usuarioLargo = "x".repeat(51);
        given()
          .contentType(ContentType.JSON)
          .body("{\"mensaje\": \"Hola\", \"usuario\": \"" + usuarioLargo + "\"}")
          .when().post("/api/saludos")
          .then()
             .statusCode(400)
             .body(containsString("no puede tener más de 50"));
    }
}
