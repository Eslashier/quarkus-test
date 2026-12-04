package org.acme.utils;

import java.util.UUID;

import org.jboss.logging.MDC;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;
import org.jboss.resteasy.reactive.server.ServerResponseFilter;

import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;

/**
 * Pone un trace id en cada petición HTTP.
 *
 * - Si el cliente manda el header X-Trace-Id, usa ese.
 * - Si no, genera uno nuevo.
 * - Lo guarda en el MDC para que aparezca en todos los logs de la petición.
 * - Lo devuelve en la respuesta, en el mismo header.
 *
 * Quarkus encuentra esta clase sola gracias a las anotaciones @ServerRequestFilter
 * y @ServerResponseFilter: no hay que registrarla en ningún lado.
 */
public class TraceIdFilter {

    private static final String HEADER = "X-Trace-Id";
    private static final String MDC_KEY = "traceId";

    // Se ejecuta ANTES del endpoint
    @ServerRequestFilter
    public void antes(ContainerRequestContext request) {
        String traceId = request.getHeaderString(HEADER);
        if (traceId == null || traceId.isBlank()) {
            traceId = UUID.randomUUID().toString();
        }
        MDC.put(MDC_KEY, traceId);
    }

    // Se ejecuta DESPUÉS del endpoint, antes de enviar la respuesta
    @ServerResponseFilter
    public void despues(ContainerResponseContext response) {
        Object traceId = MDC.get(MDC_KEY);
        if (traceId != null) {
            response.getHeaders().putSingle(HEADER, traceId.toString());
        }
        MDC.remove(MDC_KEY);
    }
}
