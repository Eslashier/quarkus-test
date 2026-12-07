package org.acme.usecase;

import org.acme.client.PokeApiClient;
import org.acme.usecase.dto.PokemonResponse;
import org.acme.usecase.exception.RecursoNoEncontradoException;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import io.quarkus.logging.Log;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.WebApplicationException;

/**
 * Ejemplo de UNI: lo mismo que ObtenerPokemonUseCase, pero reactivo.
 *
 * Uni = UN valor (o un error) que llegará después. Como Promise<T> en JavaScript
 * o Mono<T> en Spring. Comparado con la versión bloqueante:
 *
 *   Bloqueante:  PokemonResponse r = PokemonResponse.desde(cliente.obtener(nombre));
 *   Reactivo:    Uni<PokemonResponse> r = cliente.obtenerUni(nombre).map(PokemonResponse::desde);
 *
 * En la reactiva NO hay un valor todavía: hay una "receta" de qué hacer cuando llegue.
 * Y el Uni es perezoso: no sale ninguna petición hasta que alguien se suscribe
 * (Quarkus lo hace solo cuando el endpoint devuelve el Uni).
 */
@ApplicationScoped
public class ObtenerPokemonReactivoUseCase {

    private final PokeApiClient pokeApiClient;

    public ObtenerPokemonReactivoUseCase(@RestClient PokeApiClient pokeApiClient) {
        this.pokeApiClient = pokeApiClient;
    }

    public Uni<PokemonResponse> ejecutar(String nombre) {
        String nombreNormalizado = nombre.trim().toLowerCase();
        Log.infof("ObtenerPokemonReactivoUseCase: armando el Uni para '%s' en: %s",
                nombreNormalizado, Thread.currentThread().getName());

        return pokeApiClient.obtenerUni(nombreNormalizado)
                // .then(...) de una Promise: cuando llegue, conviértelo a nuestro formato
                .map(PokemonResponse::desde)
                .invoke(pokemon -> Log.infof("Llegó %s en: %s", pokemon.nombre(), Thread.currentThread().getName()))
                // .catch(...) de una Promise: si fue un 404, lo traducimos a NUESTRA excepción
                // (ManejadorDeErrores la convierte en 404, igual que en la versión bloqueante)
                .onFailure(this::esNoEncontrado)
                .transform(e -> new RecursoNoEncontradoException("No existe el pokémon " + nombreNormalizado));
    }

    private boolean esNoEncontrado(Throwable error) {
        return error instanceof WebApplicationException e && e.getResponse().getStatus() == 404;
    }
}
