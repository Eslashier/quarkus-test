package org.acme.utils;

import org.acme.usecase.exception.RecursoNoEncontradoException;
import org.jboss.logging.MDC;
import org.jboss.resteasy.reactive.RestResponse;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/**
 * Traduce las excepciones de los casos de uso a respuestas HTTP.
 * Es el equivalente a un exception filter global de NestJS:
 *
 *   @Catch(RecursoNoEncontradoException)
 *   export class NoEncontradoFilter implements ExceptionFilter { ... }
 *
 * Cada método con @ServerExceptionMapper atrapa el tipo de excepción que recibe
 * como parámetro, venga de donde venga (controlador, caso de uso, repositorio...).
 * Igual que TraceIdFilter, Quarkus la encuentra sola por la anotación:
 * no hay que registrarla en ningún lado.
 */
public class ManejadorDeErrores {

    /** El JSON de error que devuelve la API. Incluye el trace id para buscar en los logs. */
    public record ErrorResponse(
            int status,
            String error,
            String mensaje,
            String traceId) {
    }

    @ServerExceptionMapper
    public RestResponse<ErrorResponse> noEncontrado(RecursoNoEncontradoException e) {
        return RestResponse.status(RestResponse.Status.NOT_FOUND,
                new ErrorResponse(404, "No encontrado", e.getMessage(), traceIdActual()));
    }

    private static String traceIdActual() {
        Object traceId = MDC.get("traceId"); // lo puso TraceIdFilter al inicio de la petición
        return traceId != null ? traceId.toString() : null;
    }
}
