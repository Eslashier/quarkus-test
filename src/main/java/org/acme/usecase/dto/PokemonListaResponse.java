package org.acme.usecase.dto;

import java.util.List;

import org.acme.client.dto.PokeApiLista;

/**
 * Lo que NUESTRA API devuelve al listar:
 *   { "total": 1350, "nombres": ["bulbasaur", "ivysaur", ...] }
 */
public record PokemonListaResponse(
        int total,
        List<String> nombres) {

    public static PokemonListaResponse desde(PokeApiLista lista) {
        return new PokemonListaResponse(
                lista.count(),
                lista.results().stream()
                        .map(PokeApiLista.Resultado::name)
                        .toList());
    }
}
