package org.acme.usecase;

import org.acme.client.PokeApiClient;
import org.acme.usecase.dto.PokemonListaResponse;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ListarPokemonUseCase {

    private final PokeApiClient pokeApiClient;

    // @RestClient: "inyecta la implementación que Quarkus generó para esta interfaz"
    public ListarPokemonUseCase(@RestClient PokeApiClient pokeApiClient) {
        this.pokeApiClient = pokeApiClient;
    }

    // Devuelve ya mapeado: el formato de la PokeAPI no sale del caso de uso
    public PokemonListaResponse ejecutar(int limite, int desde) {
        Log.infof("ListarPokemonUseCase: pidiendo %d pokémon desde el %d a la PokeAPI", limite, desde);
        return PokemonListaResponse.desde(pokeApiClient.listar(limite, desde));
    }
}
