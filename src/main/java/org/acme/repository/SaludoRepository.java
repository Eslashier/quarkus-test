package org.acme.repository;

import java.util.List;

import org.acme.entity.Saludo;

import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

/**
 * Acceso a la tabla "saludo".
 *
 * Al implementar PanacheRepository<Saludo> ya trae, sin escribir nada:
 * persist, findById, listAll, count, deleteById, find("..."), list("..."), etc.
 * Aquí solo se agregan las consultas propias del proyecto.
 */
@ApplicationScoped
public class SaludoRepository implements PanacheRepository<Saludo> {

    public List<Saludo> listarMasRecientesPrimero() {
        return listAll(Sort.descending("id"));
    }

    /** Cuántos saludos de una carga ya se guardaron. */
    public long contarPorCarga(Long cargaId) {
        return count("carga.id", cargaId);
    }

    /**
     * Guarda un lote completo en UNA transacción: o se guardan todos, o ninguno.
     * Si falla el lote 50, los lotes 1 a 49 ya quedaron guardados.
     */
    @Transactional
    public void guardarLote(List<Saludo> lote) {
        persist(lote);
    }
}
