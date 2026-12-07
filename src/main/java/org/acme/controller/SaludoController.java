package org.acme.controller;

import java.util.List;

import org.acme.controller.dto.CrearSaludoRequest;
import org.acme.controller.dto.SaludoResponse;
import org.acme.usecase.CrearSaludoUseCase;
import org.acme.usecase.ListarSaludosUseCase;
import org.jboss.resteasy.reactive.ResponseStatus;

import io.quarkus.logging.Log;
import jakarta.validation.Valid;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;

/**
 * Endpoints de saludos:
 *   POST /api/saludos   -> crea uno   (body: { "mensaje": "...", "usuario": "..." })
 *   GET  /api/saludos   -> lista todos
 *
 * Con la extensión rest-jackson, lo que devuelven los métodos se convierte
 * a JSON solo, y el body JSON se convierte al record CrearSaludoRequest.
 *
 * Hilos: los dos endpoints devuelven objetos normales, así que Quarkus los corre
 * en hilos WORKER (executor-thread-N). Compáralo con SaludoHilosVirtualesController.
 */
@Path("/saludos")
public class SaludoController {

    private final CrearSaludoUseCase crearSaludoUseCase;
    private final ListarSaludosUseCase listarSaludosUseCase;

    public SaludoController(CrearSaludoUseCase crearSaludoUseCase, ListarSaludosUseCase listarSaludosUseCase) {
        this.crearSaludoUseCase = crearSaludoUseCase;
        this.listarSaludosUseCase = listarSaludosUseCase;
    }

    @POST
    @ResponseStatus(201) // 201 Created en vez de 200
    // @Valid = "revisa las anotaciones del DTO antes de entrar" (como ValidationPipe).
    // Si algo falla, este método NO se ejecuta y Quarkus responde 400 con los errores.
    public SaludoResponse crear(@Valid CrearSaludoRequest request) {
        Log.infof("crear corre en: %s", Thread.currentThread());
        return SaludoResponse.desde(crearSaludoUseCase.ejecutar(request.mensaje(), request.usuario()));
    }

    @GET
    public List<SaludoResponse> listar() {
        Log.infof("listar corre en: %s", Thread.currentThread());
        return listarSaludosUseCase.ejecutar().stream()
                .map(SaludoResponse::desde)
                .toList();
    }
}
