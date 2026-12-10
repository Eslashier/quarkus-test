package org.acme.usecase;

import io.smallrye.config.ConfigMapping;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Parámetros de la carga de saludos desde CSV (propiedades carga-saludos.* en application.properties).
 *
 * Como el resto de la configuración, se pueden sobrescribir con variables de entorno:
 *   carga-saludos.tamano-lote              <- CARGA_SALUDOS_TAMANO_LOTE
 *   carga-saludos.max-archivos-simultaneos <- CARGA_SALUDOS_MAX_ARCHIVOS_SIMULTANEOS
 */
@ConfigMapping(prefix = "carga-saludos")
public interface CargaSaludosConfig {

    /** Cuántas filas se guardan por transacción. */
    @Min(1)
    @Max(5000)
    int tamanoLote();

    /** Cuántos archivos se cargan a la vez. Los demás esperan su turno. */
    @Min(1)
    @Max(10)
    int maxArchivosSimultaneos();
}
