package org.acme.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;

import org.junit.jupiter.api.Test;

import io.quarkus.test.junit.QuarkusTest;

/**
 * Prueba de punta a punta: CSV -> Kafka -> listener -> BD.
 * Usa un Kafka y un PostgreSQL TEMPORALES (Dev Services), no los tuyos.
 */
@QuarkusTest
class KafkaControllerTest {

    @Test
    void publicaElCsvYElListenerGuardaTodasLasFilasDeLaCarga() throws InterruptedException {
        // 6 filas: 5 válidas y 1 con la fecha mal escrita
        Integer cargaId = given()
          .multiPart("archivo", new File("src/test/resources/datos/saludos-kafka.csv"))
          .when().post("/api/kafka/saludos/csv")
          .then()
             .statusCode(202)
             .body("cargaId", notNullValue())
             .body("publicados", is(5))
             .body("invalidas", is(1))
             .extract().path("cargaId");

        // El listener guarda en segundo plano: se pregunta por la carga hasta que termine (máx. 20 s)
        boolean terminada = false;
        for (int i = 0; i < 100 && !terminada; i++) {
            terminada = given().when().get("/api/kafka/cargas/" + cargaId)
                    .then().statusCode(200).extract().path("terminada");
            if (!terminada) {
                Thread.sleep(200);
            }
        }
        assertTrue(terminada, "El listener no guardó todas las filas a tiempo");

        given()
          .when().get("/api/kafka/cargas/" + cargaId)
          .then()
             .body("nombreArchivo", is("saludos-kafka.csv"))
             .body("totalFilas", is(5))
             .body("guardados", is(5))
             .body("pendientes", is(0));
    }

    @Test
    void cargaQueNoExisteResponde404() {
        given()
          .when().get("/api/kafka/cargas/999999")
          .then()
             .statusCode(404)
             .body("mensaje", is("No existe la carga 999999"));
    }
}
