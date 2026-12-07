package org.acme.client;

import io.quarkus.logging.Log;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;

/**
 * Se ejecuta al ARRANCAR la app (como onModuleInit / onApplicationBootstrap en NestJS).
 *
 * Lee PokeApiConfig apenas arranca: si falta POKEAPI_URL o POKEAPI_TIMEOUT_MS,
 * Quarkus no puede armar la configuración y la app NO levanta.
 * Sin esto, el error aparecería recién en la primera llamada a /api/pokemon,
 * porque el REST Client lee su configuración de forma perezosa (al primer uso).
 */
@ApplicationScoped
public class PokeApiArranque {

    // @Observes StartupEvent = "llámame cuando la app termine de arrancar"
    void alArrancar(@Observes StartupEvent evento, PokeApiConfig config) {
        Log.infof("PokeAPI configurada: %s (timeout %d ms)", config.url(), config.timeoutMs());
    }
}
