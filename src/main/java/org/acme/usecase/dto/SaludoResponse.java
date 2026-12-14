package org.acme.usecase.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.acme.entity.Saludo;

/**
 * Lo que la API devuelve. Es distinto de la entidad a propósito:
 * así un cambio en la tabla no cambia la API sin que lo decidas.
 */
public record SaludoResponse(
        Long id,
        String mensaje,
        String usuario,
        LocalDate fecha,
        Long cargaId,
        LocalDateTime creadoEn) {

    public static SaludoResponse desde(Saludo saludo) {
        // saludo.carga.id NO dispara una consulta: el id ya está en la columna carga_id
        Long cargaId = saludo.carga != null ? saludo.carga.id : null;
        return new SaludoResponse(saludo.id, saludo.mensaje, saludo.usuario, saludo.fecha, cargaId, saludo.creadoEn);
    }
}
