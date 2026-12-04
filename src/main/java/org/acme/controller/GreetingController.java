package org.acme.controller;

import org.acme.usecase.SaludarUseCase;

import io.quarkus.logging.Log;
import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

/**
 * Controlador: recibe la petición HTTP y delega en el caso de uso.
 * No tiene lógica de negocio.
 */
@Path("/hello")
public class GreetingController {

    // Quarkus crea el SaludarUseCase y lo pone aquí (inyección de dependencias)
    @Inject
    SaludarUseCase saludarUseCase;

    @GET
    @Produces(MediaType.TEXT_PLAIN)
    public String hello() {
        Log.info("GreetingController: llegó GET /hello");
        return saludarUseCase.ejecutar();
    }
}
