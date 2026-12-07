package org.acme.controller;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;

import java.util.List;

import org.acme.client.PokeApiClient;
import org.acme.client.dto.PokeApiLista;
import org.acme.client.dto.PokeApiPokemon;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.junit.jupiter.api.Test;

import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.ws.rs.WebApplicationException;

/**
 * Las pruebas NO llaman a la PokeAPI real: si estuviera caída o lenta, las pruebas fallarían
 * sin que nuestro código tenga la culpa.
 *
 * @InjectMock reemplaza el cliente por un "doble" de Mockito
 * (como overrideProvider(...).useValue(mock) en las pruebas de NestJS).
 * Con when(...).thenReturn(...) le decimos qué responder.
 */
@QuarkusTest
class PokemonControllerTest {

    @InjectMock
    @RestClient
    PokeApiClient pokeApiClient;

    @Test
    void listaLosNombres() {
        when(pokeApiClient.listar(2, 0)).thenReturn(new PokeApiLista(1350, List.of(
                new PokeApiLista.Resultado("bulbasaur", "https://x/1"),
                new PokeApiLista.Resultado("ivysaur", "https://x/2"))));

        given()
          .when().get("/api/pokemon?limite=2&desde=0")
          .then()
             .statusCode(200)
             .body("total", is(1350))
             .body("nombres", contains("bulbasaur", "ivysaur"));
    }

    @Test
    void obtieneUnPokemonYConvierteLasUnidades() {
        when(pokeApiClient.obtener("pikachu")).thenReturn(new PokeApiPokemon(
                25, "pikachu", 4, 60,
                List.of(new PokeApiPokemon.TipoSlot(1, new PokeApiPokemon.Tipo("electric"))),
                new PokeApiPokemon.Sprites("https://img/25.png")));

        given()
          .when().get("/api/pokemon/Pikachu") // con mayúscula: el caso de uso la pasa a minúscula
          .then()
             .statusCode(200)
             .body("id", is(25))
             .body("nombre", is("pikachu"))
             .body("alturaCm", is(40))      // 4 decímetros
             .body("pesoKg", is(6.0f))      // 60 hectogramos
             .body("tipos", contains("electric"));
    }

    @Test
    void siNoExisteResponde404() {
        when(pokeApiClient.obtener("noexiste")).thenThrow(new WebApplicationException(404));

        given()
          .header("X-Trace-Id", "traza-404")
          .when().get("/api/pokemon/noexiste")
          .then()
             .statusCode(404)
             .body("status", is(404))
             .body("error", is("No encontrado"))
             .body("mensaje", is("No existe el pokémon noexiste"))
             .body("traceId", is("traza-404"));
    }

    @Test
    void sinQueryParamsUsaLosValoresPorDefecto() {
        when(pokeApiClient.listar(20, 0)).thenReturn(new PokeApiLista(1350, List.of(
                new PokeApiLista.Resultado("bulbasaur", "https://x/1"))));

        given()
          .when().get("/api/pokemon")
          .then()
             .statusCode(200)
             .body("nombres", contains("bulbasaur"));
    }

    @Test
    void limiteFueraDeRangoResponde400() {
        given()
          .when().get("/api/pokemon?limite=500")
          .then()
             .statusCode(400)
             .body(containsString("El límite no puede ser mayor a 100"));
    }

    @Test
    void desdeNegativoResponde400() {
        given()
          .when().get("/api/pokemon?desde=-1")
          .then()
             .statusCode(400)
             .body(containsString("no puede ser negativo"));
    }
}
