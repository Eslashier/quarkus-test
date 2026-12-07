package org.acme.controller;

import java.util.List;

import org.acme.controller.dto.CrearSaludoRequest;
import org.acme.controller.dto.SaludoResponse;
import org.acme.usecase.CrearSaludoUseCase;
import org.acme.usecase.ListarSaludosUseCase;
import org.jboss.resteasy.reactive.ResponseStatus;

import io.quarkus.logging.Log;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.validation.Valid;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;

/**
 * Lo MISMO que SaludoController, pero en HILOS VIRTUALES:
 *   POST /api/saludos-virtuales   -> crea uno
 *   GET  /api/saludos-virtuales   -> lista todos
 *
 * @RunOnVirtualThread en la CLASE = aplica a todos sus endpoints.
 * Cuando el código espera a la BD, el hilo real de abajo queda libre
 * para atender otras peticiones (como el await de Node), sin escribir async.
 *
 * Usa los mismos casos de uso que SaludoController: la lógica no cambia,
 * solo cambia en qué tipo de hilo se ejecuta.
 */
@Path("/saludos-virtuales")
@RunOnVirtualThread
public class SaludoHilosVirtualesController {

    private final CrearSaludoUseCase crearSaludoUseCase;
    private final ListarSaludosUseCase listarSaludosUseCase;

    public SaludoHilosVirtualesController(CrearSaludoUseCase crearSaludoUseCase,
            ListarSaludosUseCase listarSaludosUseCase) {
        this.crearSaludoUseCase = crearSaludoUseCase;
        this.listarSaludosUseCase = listarSaludosUseCase;
    }

    @POST
    @ResponseStatus(201)
    public SaludoResponse crear(@Valid CrearSaludoRequest request) {
        Log.infof("crear (virtual) corre en: %s", Thread.currentThread());
        return SaludoResponse.desde(crearSaludoUseCase.ejecutar(request.mensaje(), request.usuario()));
    }

    @GET
    public List<SaludoResponse> listar() {
        Log.infof("listar (virtual) corre en: %s", Thread.currentThread());
        return listarSaludosUseCase.ejecutar().stream()
                .map(SaludoResponse::desde)
                .toList();
    }
}
