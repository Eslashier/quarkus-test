package org.acme.usecase;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Semaphore;

import org.acme.entity.Saludo;
import org.acme.repository.SaludoRepository;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Carga un CSV de saludos a la base de datos, pensado para archivos GRANDES:
 *
 * - Lee el archivo LÍNEA POR LÍNEA: nunca lo tiene entero en memoria.
 * - Guarda en LOTES de N filas (carga-saludos.tamano-lote), cada lote en su propia transacción.
 * - Las filas inválidas se cuentan y se saltan: no detienen la carga.
 * - Como mucho M archivos se cargan a la vez (carga-saludos.max-archivos-simultaneos):
 *   si suben más, esperan su turno.
 *
 * Formato del CSV (con encabezado):
 *   usuario,mensaje
 *   andres,Hola desde un CSV
 *
 * El usuario va primero para que el mensaje pueda tener comas.
 *
 * Es un caso de uso NORMAL y bloqueante: no sabe que lo ejecutan en segundo plano.
 */
@ApplicationScoped
public class CargarSaludosUseCase {

    private final SaludoRepository saludoRepository;
    private final CargaSaludosConfig config;

    /**
     * Semáforo = un contador de "turnos". Cada archivo toma un turno antes de cargarse
     * y lo devuelve al terminar. Si no hay turnos libres, espera (en un hilo virtual,
     * esperar es barato). Es un límite GLOBAL: vale para todas las peticiones a la vez.
     */
    private final Semaphore turnos;

    public CargarSaludosUseCase(SaludoRepository saludoRepository, CargaSaludosConfig config) {
        this.saludoRepository = saludoRepository;
        this.config = config;
        this.turnos = new Semaphore(config.maxArchivosSimultaneos(), true); // true = en orden de llegada
    }

    public void ejecutar(Path archivo, String nombreArchivo) {
        if (!turnos.tryAcquire()) {
            Log.infof("'%s': esperando turno (ya hay %d archivos cargándose)",
                    nombreArchivo, config.maxArchivosSimultaneos());
            turnos.acquireUninterruptibly();
        }
        long inicio = System.currentTimeMillis();
        try {
            Log.infof("'%s': empezando la carga (lotes de %d filas)", nombreArchivo, config.tamanoLote());
            Resumen resumen = cargar(archivo, nombreArchivo);
            Log.infof("'%s': TERMINÓ en %d ms -> %d guardados en %d lotes, %d filas inválidas",
                    nombreArchivo, System.currentTimeMillis() - inicio,
                    resumen.guardados, resumen.lotes, resumen.invalidas);
        } catch (IOException e) {
            Log.errorf(e, "'%s': no se pudo leer el archivo", nombreArchivo);
        } finally {
            turnos.release();
            borrar(archivo);
        }
    }

    private Resumen cargar(Path archivo, String nombreArchivo) throws IOException {
        Resumen resumen = new Resumen();
        List<Saludo> lote = new ArrayList<>(config.tamanoLote());

        try (BufferedReader lector = Files.newBufferedReader(archivo, StandardCharsets.UTF_8)) {
            lector.readLine(); // salta el encabezado
            String linea;
            int numeroLinea = 1;
            while ((linea = lector.readLine()) != null) { // UNA línea a la vez
                numeroLinea++;
                if (linea.isBlank()) {
                    continue;
                }
                Saludo saludo = aSaludo(linea);
                if (saludo == null) {
                    resumen.invalidas++;
                    Log.warnf("'%s': línea %d inválida, se salta: %s", nombreArchivo, numeroLinea, linea);
                    continue;
                }
                lote.add(saludo);
                if (lote.size() == config.tamanoLote()) {
                    guardar(lote, resumen, nombreArchivo);
                }
            }
        }
        if (!lote.isEmpty()) {
            guardar(lote, resumen, nombreArchivo); // el último lote, que puede venir incompleto
        }
        return resumen;
    }

    private void guardar(List<Saludo> lote, Resumen resumen, String nombreArchivo) {
        saludoRepository.guardarLote(lote); // una transacción por lote
        resumen.guardados += lote.size();
        resumen.lotes++;
        Log.debugf("'%s': lote %d guardado (%d filas)", nombreArchivo, resumen.lotes, lote.size());
        lote.clear(); // el lote ya está en la BD: se libera la memoria
    }

    /** "andres,Hola, ¿qué tal?" -> Saludo. Devuelve null si la línea no es válida. */
    private Saludo aSaludo(String linea) {
        String[] columnas = linea.split(",", 2); // máximo 2 partes: el mensaje puede tener comas
        if (columnas.length < 2) {
            return null;
        }
        String usuario = columnas[0].trim();
        String mensaje = columnas[1].trim();
        // Las mismas reglas que CrearSaludoRequest
        if (usuario.isEmpty() || usuario.length() > 50 || mensaje.isEmpty() || mensaje.length() > 255) {
            return null;
        }
        Saludo saludo = new Saludo();
        saludo.usuario = usuario;
        saludo.mensaje = mensaje;
        return saludo;
    }

    private void borrar(Path archivo) {
        try {
            Files.deleteIfExists(archivo);
        } catch (IOException e) {
            Log.warnf("No se pudo borrar el temporal %s", archivo);
        }
    }

    private static class Resumen {
        int guardados;
        int lotes;
        int invalidas;
    }
}
