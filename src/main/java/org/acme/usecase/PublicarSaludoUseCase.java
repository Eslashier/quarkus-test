package org.acme.usecase;

import org.acme.usecase.dto.SaludoEvento;
import org.acme.utils.CanalesKafka;
import org.eclipse.microprofile.reactive.messaging.Channel;
import org.eclipse.microprofile.reactive.messaging.Emitter;

import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Publica un SaludoEvento en Kafka.
 *
 * El Emitter es "la boca" del canal saludos-out, que en application.properties
 * está conectado al tópico "saludos". Como this.kafkaClient.emit(...) en NestJS.
 */
@ApplicationScoped
public class PublicarSaludoUseCase {

    private final Emitter<SaludoEvento> emitter;

    public PublicarSaludoUseCase(@Channel(CanalesKafka.SALUDOS_SALIDA) Emitter<SaludoEvento> emitter) {
        this.emitter = emitter;
    }

    public void ejecutar(SaludoEvento evento) {
        Log.infof("Publicando en Kafka: %s", evento);
        // send(...) devuelve un CompletionStage (como una Promise) que se completa
        // cuando Kafka CONFIRMA que recibió el mensaje. Con join() esperamos esa
        // confirmación: si Kafka falla, la excepción llega aquí y no se pierde en silencio.
        emitter.send(evento).toCompletableFuture().join();
        Log.info("Kafka confirmó el mensaje");
    }
}
