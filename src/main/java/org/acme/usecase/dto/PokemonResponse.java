package org.acme.usecase.dto;

import java.util.Comparator;
import java.util.List;

import org.acme.client.dto.PokeApiPokemon;

/**
 * Lo que NUESTRA API devuelve de un pokémon. Distinto del formato de la PokeAPI a propósito:
 * nombres en español, unidades normales y solo lo que nos interesa.
 * Si mañana la PokeAPI cambia su formato, solo cambia "desde", no nuestra API.
 */
public record PokemonResponse(
        int id,
        String nombre,
        int alturaCm,
        double pesoKg,
        List<String> tipos,
        String imagen) {

    public static PokemonResponse desde(PokeApiPokemon pokemon) {
        return new PokemonResponse(
                pokemon.id(),
                pokemon.name(),
                pokemon.height() * 10,     // decímetros -> centímetros
                pokemon.weight() / 10.0,   // hectogramos -> kilos
                pokemon.types().stream()
                        .sorted(Comparator.comparingInt(PokeApiPokemon.TipoSlot::slot))
                        .map(tipo -> tipo.type().name())
                        .toList(),
                pokemon.sprites() != null ? pokemon.sprites().frontDefault() : null);
    }
}
