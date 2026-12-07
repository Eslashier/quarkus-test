package org.acme.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;

import java.util.List;

import org.acme.client.PokeApiClient;
import org.acme.client.dto.PokeApiPokemon;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.WebApplicationException;

@QuarkusTest
class ReactivoControllerTest {

    @InjectMock
    @RestClient
    PokeApiClient pokeApiClient;

    @Test
    void uniDevuelveElPokemon() {
        // El mock devuelve un Uni ya resuelto (como Promise.resolve(...))
        when(pokeApiClient.obtenerUni("pikachu")).thenReturn(Uni.createFrom().item(new PokeApiPokemon(
                25, "pikachu", 4, 60,
                List.of(new PokeApiPokemon.TipoSlot(1, new PokeApiPokemon.Tipo("electric"))),
                new PokeApiPokemon.Sprites("https://img/25.png"))));

        given()
          .when().get("/api/reactivo/pokemon/pikachu")
          .then()
             .statusCode(200)
             .body("nombre", is("pikachu"))
             .body("alturaCm", is(40));
    }

    @Test
    void uniConErrorDe404Responde404() {
        // Un Uni que falla (como Promise.reject(...))
        when(pokeApiClient.obtenerUni("noexiste"))
                .thenReturn(Uni.createFrom().failure(new WebApplicationException(404)));

        given()
          .when().get("/api/reactivo/pokemon/noexiste")
          .then()
             .statusCode(404)
             .body("mensaje", is("No existe el pokémon noexiste"));
    }

    @Test
    void multiEnviaLasFilasDelCsv() {
        // RestAssured espera a que el flujo termine y revisa todo lo recibido
        given()
          .when().get("/api/reactivo/csv")
          .then()
             .statusCode(200)
             .body(containsString("\"entrenador\":\"Ash\""))
             .body(containsString("\"pokemon\":\"dragonite\""));
    }
}
