package org.acme.usecase;

import org.acme.client.PokeApiClient;
import org.acme.usecase.dto.PokemonResponse;
import org.acme.usecase.exception.RecursoNoEncontradoException;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.WebApplicationException;

@ApplicationScoped
public class ObtenerPokemonUseCase {

    private final PokeApiClient pokeApiClient;

    public ObtenerPokemonUseCase(@RestClient PokeApiClient pokeApiClient) {
        this.pokeApiClient = pokeApiClient;
    }

    /**
     * Devuelve el pokémon, o lanza RecursoNoEncontradoException si no existe.
     * "No existe = error" es una regla de negocio, por eso se decide aquí y no en el controlador.
     */
    public PokemonResponse ejecutar(String nombre) {
        String nombreNormalizado = nombre.trim().toLowerCase(); // la PokeAPI solo acepta minúsculas
        Log.infof("ObtenerPokemonUseCase: buscando '%s' en la PokeAPI", nombreNormalizado);
        try {
            // Devuelve ya mapeado: el formato de la PokeAPI no sale del caso de uso
            return PokemonResponse.desde(pokeApiClient.obtener(nombreNormalizado));
        } catch (WebApplicationException e) {
            // Si la API responde 4xx/5xx, el REST Client lanza esta excepción
            // (como axios, que rechaza la promesa si el status no es 2xx)
            if (e.getResponse().getStatus() == 404) {
                // Traducimos el 404 de la PokeAPI a NUESTRA excepción (sin HTTP)
                throw new RecursoNoEncontradoException("No existe el pokémon " + nombreNormalizado);
            }
            throw e; // cualquier otro error: que suba
        }
    }
}
