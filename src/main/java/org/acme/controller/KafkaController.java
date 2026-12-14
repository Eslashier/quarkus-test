package org.acme.controller;

import java.time.LocalDate;
import java.util.Map;

import org.acme.controller.dto.CrearSaludoRequest;
import org.acme.usecase.ConsultarCargaUseCase;
import org.acme.usecase.PublicarSaludoUseCase;
import org.acme.usecase.PublicarSaludosCsvUseCase;
import org.acme.usecase.dto.CargaResponse;
import org.acme.usecase.dto.SaludoEvento;
import org.jboss.resteasy.reactive.ResponseStatus;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

import jakarta.validation.Valid;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.MediaType;

/**
 * Endpoints que PUBLICAN en el tópico "saludos" de Kafka. Responden 202: el mensaje
 * quedó en Kafka, y SaludoListener lo recibe y lo guarda en la BD después.
 *
 *   POST /api/kafka/saludos      { "mensaje": "Hola", "usuario": "andres" }  -> un mensaje
 *   POST /api/kafka/saludos/csv  (multipart, campo "archivo")                -> un mensaje POR FILA
 *   GET  /api/kafka/cargas/{id}                                              -> cómo va una carga
 */
@Path("/kafka")
public class KafkaController {

    private final PublicarSaludoUseCase publicarSaludoUseCase;
    private final PublicarSaludosCsvUseCase publicarSaludosCsvUseCase;
    private final ConsultarCargaUseCase consultarCargaUseCase;

    public KafkaController(PublicarSaludoUseCase publicarSaludoUseCase,
            PublicarSaludosCsvUseCase publicarSaludosCsvUseCase,
            ConsultarCargaUseCase consultarCargaUseCase) {
        this.publicarSaludoUseCase = publicarSaludoUseCase;
        this.publicarSaludosCsvUseCase = publicarSaludosCsvUseCase;
        this.consultarCargaUseCase = consultarCargaUseCase;
    }

    /** Reutiliza CrearSaludoRequest: mismas validaciones (400 si falta algo). */
    @POST
    @Path("/saludos")
    @ResponseStatus(202)
    public Map<String, String> publicar(@Valid CrearSaludoRequest request) {
        publicarSaludoUseCase.ejecutar(new SaludoEvento(request.mensaje(), request.usuario(), LocalDate.now(), null));
        return Map.of("estado", "publicado", "topico", "saludos");
    }

    /**
     * Sube un CSV (usuario,mensaje,fecha) y publica un mensaje por fila:
     *   curl -F "archivo=@src/test/resources/datos/saludos-1000.csv" http://localhost:7777/api/kafka/saludos/csv
     *
     * Se publica DENTRO de la petición (leer y publicar 1000 filas tarda poco).
     * Guardarlas en la BD es trabajo del listener, en segundo plano.
     */
    @POST
    @Path("/saludos/csv")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @ResponseStatus(202)
    public PublicarSaludosCsvUseCase.Resultado publicarCsv(@RestForm("archivo") FileUpload archivo) {
        if (archivo == null) {
            throw new BadRequestException("Falta el archivo en el campo 'archivo'");
        }
        return publicarSaludosCsvUseCase.ejecutar(archivo.uploadedFile(), archivo.fileName());
    }

    /**
     * Cómo va una carga:
     *   GET /api/kafka/cargas/3 -> { "totalFilas": 1000, "guardados": 640, "pendientes": 360, "terminada": false, ... }
     * 404 si no existe (RecursoNoEncontradoException -> ManejadorDeErrores).
     */
    @GET
    @Path("/cargas/{id}")
    public CargaResponse consultarCarga(@PathParam("id") Long id) {
        return consultarCargaUseCase.ejecutar(id);
    }
}
