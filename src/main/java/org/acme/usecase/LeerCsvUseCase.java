package org.acme.usecase;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.stream.Stream;

import org.acme.usecase.dto.FilaCsv;

import io.quarkus.logging.Log;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.infrastructure.Infrastructure;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Ejemplo de MULTI: lee el CSV y emite las filas UNA POR UNA, como un flujo.
 *
 * Multi = una "cinta transportadora": un solo flujo por el que van pasando
 * muchos ítems en orden, y al final una sola señal de "terminé" (o de error).
 * En JavaScript sería un stream / Observable de RxJS. En Spring, un Flux.
 *
 * El archivo NO se carga entero en memoria: cada línea se lee, se convierte
 * y se envía antes de leer la siguiente. Con 10 líneas da igual, pero con
 * un archivo de 10 GB es la diferencia entre funcionar o quedarse sin memoria.
 */
@ApplicationScoped
public class LeerCsvUseCase {

    private static final String ARCHIVO = "datos/entrenadores.csv";

    // Pausa artificial entre filas, SOLO para poder ver el flujo llegar de a poco
    private static final Duration PAUSA = Duration.ofMillis(300);

    public Multi<FilaCsv> ejecutar() {
        return Multi.createFrom().items(this::leerLineas) // Multi<String>: una línea por ítem
                .skip().first()                           // salta el encabezado
                .map(FilaCsv::desdeLinea)                 // Multi<FilaCsv>: cada línea -> record
                .onItem().call(fila -> Uni.createFrom().voidItem().onItem().delayIt().by(PAUSA))
                .onItem().invoke(fila -> Log.infof("Enviando %s en: %s", fila.entrenador(), Thread.currentThread().getName()))
                // Leer un archivo es BLOQUEANTE: se hace en un worker, no en el event loop
                .runSubscriptionOn(Infrastructure.getDefaultWorkerPool());
        // Ojo: hasta aquí NO se leyó nada. El Multi es "perezoso":
        // recién empieza cuando alguien se suscribe (Quarkus, al responder la petición).
    }

    private Stream<String> leerLineas() {
        var entrada = Thread.currentThread().getContextClassLoader().getResourceAsStream(ARCHIVO);
        var lector = new BufferedReader(new InputStreamReader(entrada, StandardCharsets.UTF_8));
        return lector.lines().onClose(() -> {
            try {
                lector.close(); // cerrar el archivo al terminar el flujo
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }
}
