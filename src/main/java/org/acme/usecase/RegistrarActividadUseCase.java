package org.acme.usecase;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Caso de uso "lento" que se ejecuta en segundo plano.
 *
 * Es un caso de uso NORMAL: no sabe que corre en otro hilo ni que alguien
 * lo encoló. Se podría llamar igual de forma directa (síncrona).
 */
@ApplicationScoped
public class RegistrarActividadUseCase {

    public void ejecutar(String descripcion) {
        Log.infof("3. RegistrarActividadUseCase empezó ('%s') en: %s", descripcion, Thread.currentThread());
        try {
            Thread.sleep(2000); // simula trabajo lento (en un hilo virtual es barato)
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return;
        }
        Log.infof("4. RegistrarActividadUseCase terminó ('%s'), 2 segundos después", descripcion);
    }
}
