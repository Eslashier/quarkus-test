package org.acme.utils;

/**
 * Nombres de los CANALES de mensajería (no de los tópicos).
 *
 * Un canal es un nombre interno de Quarkus. Cuál tópico de Kafka usa cada canal
 * se configura en application.properties:
 *   mp.messaging.outgoing.<canal>.topic=...
 *   mp.messaging.incoming.<canal>.topic=...
 * Si cambias un nombre aquí, cámbialo también allá.
 *
 * Son "static final" para poder usarlos dentro de anotaciones (@Channel, @Incoming):
 * las anotaciones solo aceptan constantes que se conocen al compilar.
 */
public final class CanalesKafka {

    /** Para PUBLICAR saludos (Emitter). Tópico: "saludos". */
    public static final String SALUDOS_SALIDA = "saludos-out";

    /** Para CONSUMIR saludos (@Incoming). Tópico: "saludos". */
    public static final String SALUDOS_ENTRADA = "saludos-in";

    private CanalesKafka() {
        // solo constantes: no se instancia
    }
}
