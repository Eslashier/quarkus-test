package org.acme.controller;

import org.acme.controller.dto.ListarPokemonQuery;
import org.acme.usecase.dto.PokemonListaResponse;
import org.acme.usecase.dto.PokemonResponse;
import org.acme.usecase.ListarPokemonUseCase;
import org.acme.usecase.ObtenerPokemonUseCase;

import jakarta.validation.Valid;
import jakarta.ws.rs.BeanParam;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;

/**
 * Endpoints que consultan una API EXTERNA (la PokeAPI):
 *   GET /api/pokemon?limite=20&desde=0   -> lista de nombres
 *   GET /api/pokemon/pikachu             -> detalle de uno (404 si no existe)
 *
 * El flujo es el mismo que con la base de datos:
 *   controller -> usecase -> client (en vez de repository)
 */
@Path("/pokemon")
public class PokemonController {

    private final ListarPokemonUseCase listarPokemonUseCase;
    private final ObtenerPokemonUseCase obtenerPokemonUseCase;

    public PokemonController(ListarPokemonUseCase listarPokemonUseCase,
            ObtenerPokemonUseCase obtenerPokemonUseCase) {
        this.listarPokemonUseCase = listarPokemonUseCase;
        this.obtenerPokemonUseCase = obtenerPokemonUseCase;
    }

    /**
     * @BeanParam = "arma el DTO con los query params" (como @Query() dto en NestJS).
     * @Valid = revisa sus validaciones; si fallan, 400 automático.
     */
    @GET
    public PokemonListaResponse listar(@BeanParam @Valid ListarPokemonQuery query) {
        return listarPokemonUseCase.ejecutar(query.limite(), query.desde());
    }

    /**
     * @PathParam = @Param() de NestJS.
     * Si no existe, el caso de uso lanza RecursoNoEncontradoException
     * y ManejadorDeErrores la convierte en 404. El controlador no se entera.
     */
    @GET
    @Path("/{nombre}")
    public PokemonResponse obtener(@PathParam("nombre") String nombre) {
        return obtenerPokemonUseCase.ejecutar(nombre);
    }
}
