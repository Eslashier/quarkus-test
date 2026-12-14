package org.acme.repository;

import org.acme.entity.Carga;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

@ApplicationScoped
public class CargaRepository implements PanacheRepository<Carga> {

    /**
     * Crea la carga en SU PROPIA transacción: al volver de este método ya está
     * confirmada (COMMIT) en la BD. Importa porque justo después se publican los
     * mensajes, y el listener (otro hilo, otra transacción) tiene que poder encontrarla.
     */
    @Transactional
    public Carga crear(String nombreArchivo) {
        Carga carga = new Carga();
        carga.nombreArchivo = nombreArchivo;
        persist(carga);
        return carga;
    }

    @Transactional
    public void registrarTotales(Long id, int totalFilas, int invalidas) {
        update("totalFilas = ?1, invalidas = ?2 where id = ?3", totalFilas, invalidas, id);
    }
}
