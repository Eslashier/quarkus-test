package org.acme.listener;

import org.acme.usecase.CrearSaludoUseCase;
import org.acme.usecase.dto.SaludoEvento;
import org.acme.utils.CanalesKafka;
import org.eclipse.microprofile.reactive.messaging.Incoming;

import io.quarkus.logging.Log;
import io.smallrye.common.annotation.RunOnVirtualThread;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Escucha el tópico "saludos" de Kafka (canal SALUDOS_ENTRADA) y GUARDA cada saludo en la BD.
 *
 * Es un PUNTO DE ENTRADA, como un controlador: en vez de una petición HTTP,
 * lo dispara un mensaje de Kafka. Como @EventPattern('saludos') en NestJS.
 * Por eso llama al mismo caso de uso que el controlador (CrearSaludoUseCase).
 *
 * @RunOnVirtualThread: guardar en la BD es BLOQUEANTE, así que no puede correr en el
 * event loop (doc 07). Cada mensaje se procesa en un hilo virtual.
 *
 * Si el método termina sin error, Quarkus confirma el mensaje a Kafka (commit del offset).
 * Si lanza una excepción, por defecto el consumidor se detiene (failure-strategy=fail).
 */
@ApplicationScoped
public class SaludoListener {

    private final CrearSaludoUseCase crearSaludoUseCase;

    public SaludoListener(CrearSaludoUseCase crearSaludoUseCase) {
        this.crearSaludoUseCase = crearSaludoUseCase;
    }

    @Incoming(CanalesKafka.SALUDOS_ENTRADA)
    @RunOnVirtualThread
    public void recibir(SaludoEvento evento) {
        Log.debugf("Llegó de Kafka: %s", evento);
        crearSaludoUseCase.ejecutar(evento.mensaje(), evento.usuario(), evento.fecha(), evento.cargaId());
    }
}
