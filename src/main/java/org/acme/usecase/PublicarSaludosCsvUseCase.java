package org.acme.usecase;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.acme.repository.CargaRepository;
import org.acme.usecase.dto.SaludoEvento;
import org.acme.utils.CanalesKafka;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Lee un CSV de saludos y publica UN MENSAJE DE KAFKA POR FILA.
 * Quien guarda en la BD es SaludoListener, al recibir cada mensaje.
 *
 * Formato del CSV (con encabezado):
 *   usuario,mensaje,fecha
 *   ana,Hola desde el CSV,2026-01-14
 *
 * El archivo se lee LÍNEA POR LÍNEA (nunca entero en memoria).
 */
@ApplicationScoped
public class PublicarSaludosCsvUseCase {

    private final Emitter<SaludoEvento> emitter;
    private final CargaRepository cargaRepository;

    public PublicarSaludosCsvUseCase(@Channel(CanalesKafka.SALUDOS_SALIDA) Emitter<SaludoEvento> emitter,
            CargaRepository cargaRepository) {
        this.emitter = emitter;
        this.cargaRepository = cargaRepository;
    }

    public Resultado ejecutar(Path archivo, String nombreArchivo) {
        // 1. La carga se crea y se CONFIRMA en la BD antes de publicar el primer mensaje:
        //    el listener (otro hilo) tiene que poder encontrarla por su id.
        Long cargaId = cargaRepository.crear(nombreArchivo).id;
        Log.infof("Carga %d creada para '%s'", cargaId, nombreArchivo);

        List<CompletableFuture<Void>> confirmaciones = new ArrayList<>();
        int invalidas = 0;

        try (BufferedReader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            lector.readLine(); // salta el encabezado
            String linea;
            while ((linea = lector.readLine()) != null) {
                if (linea.isBlank()) {
                    continue;
                }
                SaludoEvento evento = aEvento(linea, cargaId); // 2. cada mensaje lleva el id de su carga
                if (evento == null) {
                    invalidas++;
                    Log.warnf("Fila inválida, no se publica: %s", linea);
                    continue;
                }
                // send(...) NO espera a Kafka: devuelve una "promesa" de confirmación.
                // Así se mandan todas seguidas, en vez de esperar la confirmación de cada una.
                confirmaciones.add(emitter.send(evento).toCompletableFuture());
            }
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el CSV", e);
        }

        // Como await Promise.all(...): espera a que Kafka confirme TODOS los mensajes
        CompletableFuture.allOf(confirmaciones.toArray(CompletableFuture[]::new)).join();

        // 3. Los totales de la carga, para poder calcular cuántos faltan por guardar
        cargaRepository.registrarTotales(cargaId, confirmaciones.size(), invalidas);
        Log.infof("Carga %d publicada en Kafka: %d mensajes, %d filas inválidas",
                cargaId, confirmaciones.size(), invalidas);
        return new Resultado(cargaId, confirmaciones.size(), invalidas);
    }

    /** "ana,Hola,2026-01-14" -> SaludoEvento. Devuelve null si la línea no es válida. */
    private SaludoEvento aEvento(String linea, Long cargaId) {
        // El mensaje está en el medio y puede tener comas: usuario = antes de la primera coma,
        // fecha = después de la última, mensaje = todo lo del medio
        int primeraComa = linea.indexOf(',');
        int ultimaComa = linea.lastIndexOf(',');
        if (primeraComa < 0 || primeraComa == ultimaComa) {
            return null;
        }
        String usuario = linea.substring(0, primeraComa).trim();
        String mensaje = linea.substring(primeraComa + 1, ultimaComa).trim();
        String fecha = linea.substring(ultimaComa + 1).trim();
        if (usuario.isEmpty() || usuario.length() > 50 || mensaje.isEmpty() || mensaje.length() > 255) {
            return null;
        }
        try {
            return new SaludoEvento(mensaje, usuario, LocalDate.parse(fecha), cargaId); // fecha: 2026-01-14
        } catch (DateTimeParseException e) {
            return null;
        }
    }

    public record Resultado(
            Long cargaId,
            int publicados,
            int invalidas) {
    }
}
