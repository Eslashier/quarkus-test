package org.acme.client.dto;

import java.util.List;

/**
 * Lo que RESPONDE la PokeAPI en GET /pokemon (su formato, no el nuestro):
 *   { "count": 1350, "next": "...", "previous": null,
 *     "results": [ { "name": "bulbasaur", "url": "https://..." } ] }
 *
 * Solo declaramos los campos que nos interesan: Jackson ignora el resto
 * (Quarkus lo configura así por defecto).
 */
public record PokeApiLista(
        int count,
        List<Resultado> results) {

    public record Resultado(
            String name,
            String url) {
    }
}
