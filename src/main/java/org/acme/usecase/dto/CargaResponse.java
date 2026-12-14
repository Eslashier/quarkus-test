package org.acme.usecase.dto;

import java.time.LocalDateTime;

/**
 * El estado de una carga:
 *   totalFilas  -> filas válidas publicadas en Kafka
 *   guardados   -> cuántas ya guardó el listener en la BD
 *   pendientes  -> totalFilas - guardados (las que siguen en Kafka)
 *   invalidas   -> filas que no se publicaron
 *   terminada   -> true cuando no quedan pendientes
 */
public record CargaResponse(
        Long id,
        String nombreArchivo,
        int totalFilas,
        long guardados,
        long pendientes,
        int invalidas,
        boolean terminada,
        LocalDateTime creadoEn) {
}
