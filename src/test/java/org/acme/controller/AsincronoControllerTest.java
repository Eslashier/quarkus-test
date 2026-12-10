package org.acme.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.List;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

@QuarkusTest
class AsincronoControllerTest {

    @Test
    void cargaElCsvEnSegundoPlano() throws InterruptedException {
        given()
          .multiPart("archivo", new File("src/test/resources/datos/saludos.csv"))
          .when().post("/api/asincrono/saludos")
          .then()
             .statusCode(202)                              // responde de inmediato...
             .body("archivo", is("saludos.csv"));

        // ...y la carga sigue en segundo plano: se espera (máx. 10 s) a que aparezcan los saludos
        boolean cargado = false;
        for (int i = 0; i < 50 && !cargado; i++) {
            List<String> mensajes = given().when().get("/api/saludos").then().extract().path("mensaje");
            cargado = mensajes.contains("Hola desde la carga en lotes")   // la última línea válida
                    && mensajes.contains("Buenos días, equipo");            // un mensaje con coma
            if (!cargado) {
                Thread.sleep(200);
            }
        }
        assertTrue(cargado, "Los saludos del CSV no se guardaron a tiempo");
    }

    @Test
    void sinArchivoResponde400() {
        given()
          .multiPart("otroCampo", "nada")
          .when().post("/api/asincrono/saludos")
          .then()
             .statusCode(400);
    }
}
