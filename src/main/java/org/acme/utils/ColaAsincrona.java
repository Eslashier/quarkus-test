package org.acme.utils;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.jboss.logging.MDC;

import io.quarkus.logging.Log;
import jakarta.annotation.PreDestroy;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Cola para ejecutar tareas en SEGUNDO PLANO: quien encola no espera.
 * Cada tarea corre en un hilo virtual nuevo.
 *
 *   cola.encolar("nombre", () -> miUseCase.ejecutar(...));
 *
 * Se encarga de lo técnico para que los casos de uso no tengan que saberlo:
 * - pasar el trace id a la tarea (el MDC es del hilo de la petición, no viaja solo);
 * - registrar los errores (el cliente ya recibió su respuesta: nadie más los va a ver);
 * - al apagar la app, esperar un poco a que terminen las tareas en curso.
 *
 * Ojo: la cola vive en MEMORIA. Si la app se reinicia, las tareas pendientes se pierden.
 * Para tareas que tienen que completarse sí o sí: estado en la BD + cron, o Kafka.
 */
@ApplicationScoped
public class ColaAsincrona {

    private static final String TRACE_ID = "traceId";

    // Executor de Java puro (no el @VirtualThreads de Quarkus): así la tarea tiene su
    // propio MDC y el TraceIdFilter no le borra el trace id al terminar la petición.
    private final ExecutorService hilos = Executors.newVirtualThreadPerTaskExecutor();

    public void encolar(String nombre, Runnable tarea) {
        String traceId = (String) MDC.get(TRACE_ID); // se lee en el hilo de la petición
        Log.infof("Encolando tarea '%s'", nombre);

        hilos.submit(() -> {
            MDC.put(TRACE_ID, traceId);
            try {
                tarea.run();
            } catch (Exception e) {
                Log.errorf(e, "La tarea '%s' falló", nombre);
            } finally {
                MDC.remove(TRACE_ID);
            }
        });
    }

    // @PreDestroy: se ejecuta al apagar la app (como onModuleDestroy en NestJS)
    @PreDestroy
    void alApagar() throws InterruptedException {
        hilos.shutdown(); // no acepta tareas nuevas
        if (!hilos.awaitTermination(10, TimeUnit.SECONDS)) {
            Log.warn("Se apagó la app con tareas todavía en curso");
        }
    }
}
