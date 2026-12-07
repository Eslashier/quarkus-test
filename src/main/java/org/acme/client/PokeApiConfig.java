package org.acme.client;

import org.hibernate.validator.constraints.URL;

import io.smallrye.config.ConfigMapping;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Configuración OBLIGATORIA de la PokeAPI. Quarkus revisa estas propiedades AL ARRANCAR:
 * si falta alguna, la app no levanta y dice cuál falta.
 *
 * Hace falta porque el REST Client lee su configuración recién la primera vez que se usa,
 * así que sin esto la app arrancaría igual y fallaría recién en la primera llamada.
 *
 * Como el validationSchema del ConfigModule en NestJS:
 *   ConfigModule.forRoot({ validationSchema: Joi.object({ POKEAPI_URL: Joi.string().required(), ... }) })
 *
 * Lee las propiedades que empiezan con "pokeapi." en application.properties:
 *   pokeapi.url        -> url()
 *   pokeapi.timeout-ms -> timeoutMs()   (camelCase en Java = kebab-case en la propiedad)
 */
@ConfigMapping(prefix = "pokeapi")
public interface PokeApiConfig {

    @URL // como Joi.string().uri(): "hola" no es una URL -> no arranca
    String url();

    @Min(100)   // como Joi.number().min(100).max(60000)
    @Max(60000)
    int timeoutMs();
}
