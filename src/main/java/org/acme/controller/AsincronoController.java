package org.acme.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;

import org.acme.usecase.CargarSaludosUseCase;
import org.acme.usecase.RegistrarActividadUseCase;
import org.acme.utils.ColaAsincrona;
import org.jboss.resteasy.reactive.ResponseStatus;
import org.jboss.resteasy.reactive.RestForm;
import org.jboss.resteasy.reactive.multipart.FileUpload;

import io.quarkus.logging.Log;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.core.MediaType;

/**
 * Ejemplos de tareas ASÍNCRONAS sin reactividad. El controlador solo ENCOLA y responde 202;
 * el caso de uso se ejecuta después, en otro hilo (ver ColaAsincrona).
 *
 *   GET  /api/asincrono          -> encola RegistrarActividadUseCase (dos logs con una pausa)
 *   POST /api/asincrono/saludos  -> sube un CSV y encola CargarSaludosUseCase (guarda en lotes)
 *
 * Ojo: aquí hay dos "Path" distintos. java.nio.file.Path (una ruta de archivo) está importado,
 * así que la anotación REST se escribe con el nombre completo: @jakarta.ws.rs.Path.
 */
@jakarta.ws.rs.Path("/asincrono")
public class AsincronoController {

    private final ColaAsincrona cola;
    private final RegistrarActividadUseCase registrarActividadUseCase;
    private final CargarSaludosUseCase cargarSaludosUseCase;

    public AsincronoController(ColaAsincrona cola, RegistrarActividadUseCase registrarActividadUseCase,
            CargarSaludosUseCase cargarSaludosUseCase) {
        this.cola = cola;
        this.registrarActividadUseCase = registrarActividadUseCase;
        this.cargarSaludosUseCase = cargarSaludosUseCase;
    }

    @GET
    @ResponseStatus(202) // 202 Accepted: "lo recibí, lo voy a hacer, pero aún no terminé"
    public Map<String, String> lanzar() {
        Log.info("1. Encolando RegistrarActividadUseCase");
        cola.encolar("registrar-actividad", () -> registrarActividadUseCase.ejecutar("demo"));   // <- NO espera
        Log.info("2. Respondiendo sin esperar al caso de uso");
        return Map.of("mensaje", "Tarea encolada, revisa el log");
    }

    /**
     * Sube un CSV (multipart, campo "archivo"):
     *   curl -F "archivo=@saludos.csv" http://localhost:7777/api/asincrono/saludos
     *
     * @RestForm = el campo del formulario (como @UploadedFile() en NestJS con multer).
     * Quarkus guarda el archivo subido en DISCO, no en memoria.
     */
    @POST
    @jakarta.ws.rs.Path("/saludos")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @ResponseStatus(202)
    public Map<String, String> cargarSaludos(@RestForm("archivo") FileUpload archivo) throws IOException {
        if (archivo == null) {
            throw new BadRequestException("Falta el archivo en el campo 'archivo'");
        }
        // Quarkus BORRA el archivo subido cuando termina la petición, pero la carga
        // corre después. Por eso se copia a un temporal propio, que borra el caso de uso al terminar.
        Path copia = Files.createTempFile("saludos-", ".csv");
        Files.copy(archivo.uploadedFile(), copia, StandardCopyOption.REPLACE_EXISTING);

        String nombre = archivo.fileName();
        cola.encolar("cargar-saludos " + nombre, () -> cargarSaludosUseCase.ejecutar(copia, nombre));
        return Map.of("mensaje", "Archivo recibido, la carga sigue en segundo plano", "archivo", nombre);
    }
}
