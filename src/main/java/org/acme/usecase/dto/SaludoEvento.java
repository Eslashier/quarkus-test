package org.acme.usecase.dto;

import java.time.LocalDate;

/**
 * El mensaje que viaja por Kafka (tópico "saludos"), como JSON:
 *   { "mensaje": "Hola", "usuario": "andres", "fecha": "2026-01-14", "cargaId": 3 }
 *
 * cargaId: la carga (archivo CSV) de la que viene. Null si se publicó un saludo suelto.
 *
 * Quarkus detecta que es un record y genera solo el serializador y el
 * deserializador JSON (con Jackson): no hay que configurarlos.
 */
public record SaludoEvento(
        String mensaje,
        String usuario,
        LocalDate fecha,
        Long cargaId) {
}
