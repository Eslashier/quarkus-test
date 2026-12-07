package org.acme.controller.dto;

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
        LocalDateTime creadoEn) {

    public static SaludoResponse desde(Saludo saludo) {
        return new SaludoResponse(saludo.id, saludo.mensaje, saludo.usuario, saludo.creadoEn);
    }
}
