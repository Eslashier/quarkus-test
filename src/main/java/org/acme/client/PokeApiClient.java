package org.acme.client;

import org.acme.client.dto.PokeApiLista;
import org.acme.client.dto.PokeApiPokemon;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;

/**
 * Cliente HTTP para https://pokeapi.co (como HttpService/axios en NestJS).
 *
 * Es solo una INTERFAZ: no hay código que haga la petición.
 * Quarkus lee las anotaciones y genera la implementación al compilar
 * (igual que con los métodos de PanacheRepository).
 *
 * configKey = "pokeapi" -> la URL base y los timeouts salen de
 *   quarkus.rest-client.pokeapi.*   en application.properties
 * que a su vez leen POKEAPI_URL y POKEAPI_TIMEOUT_MS del .env (obligatorias).
 *
 * Se inyecta con @RestClient:  public MiClase(@RestClient PokeApiClient cliente)
 *
 * Ojo: es BLOQUEANTE (devuelve objetos normales, no Uni). El hilo espera
 * a que pokeapi.co responda, igual que con la base de datos (ver doc 07).
 */
@RegisterRestClient(configKey = "pokeapi")
@Path("/pokemon")
public interface PokeApiClient {

    /** GET {url}/pokemon?limit=20&offset=0 */
    @GET
    PokeApiLista listar(@QueryParam("limit") int limit, @QueryParam("offset") int offset);

    /** GET {url}/pokemon/pikachu  (BLOQUEANTE: el hilo espera la respuesta) */
    @GET
    @Path("/{nombre}")
    PokeApiPokemon obtener(@PathParam("nombre") String nombre);

    /**
     * La MISMA petición, pero REACTIVA: devuelve un Uni (como una Promise)
     * y el hilo no espera. Solo cambia el tipo de retorno: Quarkus genera
     * la versión no bloqueante.
     */
    @GET
    @Path("/{nombre}")
    Uni<PokeApiPokemon> obtenerUni(@PathParam("nombre") String nombre);
}
