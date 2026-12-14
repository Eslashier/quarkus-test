package org.acme.utils;

import java.net.InetAddress;

import org.jboss.resteasy.reactive.server.ServerResponseFilter;

import jakarta.ws.rs.container.ContainerResponseContext;

/**
 * Agrega a TODAS las respuestas el header "X-Replica" con el nombre de la instancia
 * que atendió la petición. Sirve para ver cómo el balanceador reparte entre las réplicas.
 *
 * Dentro de un contenedor, HOSTNAME es el id corto del contenedor (distinto en cada réplica).
 * Fuera de un contenedor (quarkus dev en Windows), es el nombre del equipo.
 */
public class ReplicaFilter {

    private static final String REPLICA = nombreDeLaReplica(); // se calcula una sola vez

    @ServerResponseFilter
    public void agregarReplica(ContainerResponseContext response) {
        response.getHeaders().putSingle("X-Replica", REPLICA);
    }

    private static String nombreDeLaReplica() {
        String hostname = System.getenv("HOSTNAME");
        if (hostname != null && !hostname.isBlank()) {
            return hostname;
        }
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "desconocida";
        }
    }
}
