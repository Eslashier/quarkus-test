package org.acme.client.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Lo que RESPONDE la PokeAPI en GET /pokemon/{nombre}. La respuesta real es enorme;
 * aquí solo están los campos que usamos (el resto se ignora).
 *
 * Unidades de la PokeAPI: height en DECÍMETROS y weight en HECTOGRAMOS.
 * Por eso no devolvemos esto tal cual: el caso de uso lo convierte a nuestro formato.
 */
public record PokeApiPokemon(
        int id,
        String name,
        int height,
        int weight,
        List<TipoSlot> types,
        Sprites sprites) {

    /** { "slot": 1, "type": { "name": "electric" } } */
    public record TipoSlot(
            int slot,
            Tipo type) {
    }

    public record Tipo(
            String name) {
    }

    /** { "front_default": "https://...png" } */
    public record Sprites(
            // @JsonProperty: el JSON usa snake_case y Java usa camelCase
            @JsonProperty("front_default") String frontDefault) {
    }
}
