package org.acme.usecase;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Caso de uso: armar el saludo.
 *
 * Aquí va la lógica de negocio. No sabe nada de HTTP (ni rutas, ni headers):
 * así se puede reutilizar desde otro controlador, un job, una cola, etc.
 *
 * @ApplicationScoped = Quarkus crea UNA sola instancia para toda la app y la
 * inyecta donde se pida con @Inject. Es como @Injectable() en NestJS.
 */
@ApplicationScoped
public class SaludarUseCase {

    public String ejecutar() {
        Log.info("SaludarUseCase: armando el saludo");
        return "Hola mundo";
    }
}
