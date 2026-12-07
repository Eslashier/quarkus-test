package org.acme.controller;

import org.acme.usecase.LeerCsvUseCase;
import org.acme.usecase.ObtenerPokemonReactivoUseCase;
import org.acme.usecase.dto.FilaCsv;
import org.acme.usecase.dto.PokemonResponse;
import org.jboss.resteasy.reactive.RestStreamElementType;

import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * Ejemplos REACTIVOS:
 *   GET /api/reactivo/pokemon/pikachu  -> Uni: un valor que llega después
 *   GET /api/reactivo/csv              -> Multi: las filas del CSV, enviadas una por una
 *
 * Como los métodos devuelven Uni/Multi, Quarkus los corre en el EVENT LOOP
 * (vert.x-eventloop-thread-N), no en un worker. Por eso aquí NO se puede
 * llamar nada bloqueante (ver doc 07).
 */
@Path("/reactivo")
public class ReactivoController {

    private final ObtenerPokemonReactivoUseCase obtenerPokemonReactivoUseCase;
    private final LeerCsvUseCase leerCsvUseCase;

    public ReactivoController(ObtenerPokemonReactivoUseCase obtenerPokemonReactivoUseCase,
            LeerCsvUseCase leerCsvUseCase) {
        this.obtenerPokemonReactivoUseCase = obtenerPokemonReactivoUseCase;
        this.leerCsvUseCase = leerCsvUseCase;
    }

    /** Devuelve el Uni: Quarkus se suscribe y responde cuando llegue el valor. */
    @GET
    @Path("/pokemon/{nombre}")
    public Uni<PokemonResponse> pokemon(@PathParam("nombre") String nombre) {
        return obtenerPokemonReactivoUseCase.ejecutar(nombre);
    }

    /**
     * Server-Sent Events: la respuesta queda abierta y cada fila se envía apenas está lista.
     * Pruébalo con:  curl -N http://localhost:7777/api/reactivo/csv
     * (-N = mostrar lo que llega sin esperar al final)
     */
    @GET
    @Path("/csv")
    @Produces(MediaType.SERVER_SENT_EVENTS)
    @RestStreamElementType(MediaType.APPLICATION_JSON) // cada evento es un JSON
    public Multi<FilaCsv> csv() {
        return leerCsvUseCase.ejecutar();
    }
}
